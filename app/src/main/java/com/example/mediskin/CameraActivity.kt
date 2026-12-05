package com.example.mediskin

import android.Manifest
import android.animation.ObjectAnimator
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.os.Bundle
import android.util.Log
import android.view.ViewTreeObserver
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.Animation
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.exifinterface.media.ExifInterface
import com.example.mediskin.databinding.ActivityCameraBinding
import java.io.File
import java.io.FileOutputStream

class CameraActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCameraBinding
    private var imageCapture: ImageCapture? = null
    private var gradationAnimator: ObjectAnimator? = null
    private var rectangleAnimator: ObjectAnimator? = null

    // 카메라 권한 요청
    private val cameraPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { isGranted ->
            if (isGranted) {
                startCamera()
            } else {
                Toast.makeText(this, "카메라 권한을 허용해야 촬영할 수 있습니다.", Toast.LENGTH_LONG).show()
                finish()
            }
        }

    // 갤러리에서 사진 선택 후 DiagnosisActivity로 경로 전달
    private val galleryLauncher =
        registerForActivityResult(
            ActivityResultContracts.GetContent()
        ) { uri ->
            if (uri != null) {
                try {
                    val bitmap = contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it)
                    }
                    if (bitmap != null) {
                        val savedFile = File(
                            cacheDir,
                            "gallery_skin_${System.currentTimeMillis()}.jpg"
                        )
                        contentResolver.openInputStream(uri)?.use { input ->
                            savedFile.outputStream().use { output ->
                                input.copyTo(output)
                            }
                        }
                        if (savedFile.exists() && savedFile.length() > 0) {
                            val resultIntent = Intent().apply {
                                putExtra("photo_path", savedFile.absolutePath)
                            }
                            setResult(RESULT_OK, resultIntent)
                            finish()
                        } else {
                            Toast.makeText(this, "이미지를 불러올 수 없습니다.", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        Toast.makeText(this, "이미지를 불러올 수 없습니다.", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    Log.e("CameraActivity", "갤러리 이미지 로드 실패", e)
                    Toast.makeText(this, "이미지를 불러올 수 없습니다.", Toast.LENGTH_SHORT).show()
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCameraBinding.inflate(layoutInflater)
        setContentView(binding.root)
        enableEdgeToEdge()

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.camera)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )
            insets
        }

        // 카메라 권한 확인
        checkCameraPermission()

        // 레이아웃 측정이 끝난 뒤 애니메이션 시작
        binding.scanContainer.viewTreeObserver.addOnGlobalLayoutListener(
            object : ViewTreeObserver.OnGlobalLayoutListener {
                override fun onGlobalLayout() {
                    if (binding.scanContainer.height > 0 && binding.gradationBar.height > 0) {
                        binding.scanContainer.viewTreeObserver.removeOnGlobalLayoutListener(this)
                        startGradationAnimation()
                    }
                }
            }
        )

        binding.cameraButton.setOnClickListener {
            takePhoto()
        }

        binding.galleryButton.setOnClickListener {
            galleryLauncher.launch("image/*")
        }

        binding.outlineChe.setOnClickListener {
            finish()
        }
    }

    override fun onDestroy() {
        gradationAnimator?.cancel()
        rectangleAnimator?.cancel()
        super.onDestroy()
    }

    // 카메라 권한 확인 및 요청
    private fun checkCameraPermission() {
        when {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED -> {
                startCamera()
            }
            else -> {
                cameraPermissionLauncher.launch(
                    Manifest.permission.CAMERA
                )
            }
        }
    }

    private fun startGradationAnimation() {
        gradationAnimator?.cancel()
        rectangleAnimator?.cancel()

        val containerHeight = binding.scanContainer.height.toFloat()
        val gradationHeight = binding.gradationBar.height.toFloat()
        val rectangleHeight = binding.rectangleBar.height.toFloat()

        val gradationMoveDistance = (containerHeight - gradationHeight).coerceAtLeast(0f)
        val rectangleMoveDistance = (containerHeight - rectangleHeight).coerceAtLeast(0f)

        gradationAnimator = ObjectAnimator.ofFloat(
            binding.gradationBar,
            "translationY",
            0f,
            gradationMoveDistance
        ).apply {
            duration = 2200L
            repeatCount = Animation.INFINITE
            repeatMode = ObjectAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
            start()
        }

        rectangleAnimator = ObjectAnimator.ofFloat(
            binding.rectangleBar,
            "translationY",
            0f,
            rectangleMoveDistance
        ).apply {
            duration = 2200L
            repeatCount = Animation.INFINITE
            repeatMode = ObjectAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
            start()
        }
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder()
                    .build()
                    .also {
                        it.setSurfaceProvider(
                            binding.viewFinder.surfaceProvider
                        )
                    }
                val capture = ImageCapture.Builder()
                    .build()
                imageCapture = capture
                val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    this,
                    cameraSelector,
                    preview,
                    capture
                )
                Log.d("CameraActivity", "카메라 연결 성공")
            } catch (e: Exception) {
                Log.e("CameraActivity", "카메라 시작 실패", e)
                Toast.makeText(this, "카메라를 실행할 수 없습니다.", Toast.LENGTH_SHORT).show()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun takePhoto() {
        val imageCapture = imageCapture
        if (imageCapture == null) {
            Toast.makeText(this, "카메라가 아직 준비되지 않았습니다.", Toast.LENGTH_SHORT).show()
            return
        }
        val photoFile = File(
            filesDir,
            "mock_diagnosis_${System.currentTimeMillis()}.jpg"
        )
        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()
        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(
                    output: ImageCapture.OutputFileResults
                ) {
                    fixImageOrientation(photoFile)
                    if (photoFile.exists() && photoFile.length() > 0) {
                        val resultIntent = Intent().apply {
                            putExtra(
                                "photo_path",
                                photoFile.absolutePath
                            )
                        }
                        setResult(
                            RESULT_OK,
                            resultIntent
                        )
                        finish()
                    } else {
                        Toast.makeText(this@CameraActivity, "이미지 저장 실패", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onError(
                    exception: ImageCaptureException
                ) {
                    Log.e("CameraActivity", "사진 촬영 실패", exception)
                    Toast.makeText(
                        this@CameraActivity,
                        "촬영 실패",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    private fun fixImageOrientation(file: File) {
        try {
            val exif = ExifInterface(file.absolutePath)
            val orientation = exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
            val matrix = Matrix()
            var rotated = false
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> {
                    matrix.postRotate(90f)
                    rotated = true
                }
                ExifInterface.ORIENTATION_ROTATE_180 -> {
                    matrix.postRotate(180f)
                    rotated = true
                }
                ExifInterface.ORIENTATION_ROTATE_270 -> {
                    matrix.postRotate(270f)
                    rotated = true
                }
            }
            if (rotated) {
                val bitmap = BitmapFactory.decodeFile(file.absolutePath) ?: return
                val rotatedBitmap = Bitmap.createBitmap(
                    bitmap,
                    0,
                    0,
                    bitmap.width,
                    bitmap.height,
                    matrix,
                    true
                )
                FileOutputStream(file).use { out ->
                    rotatedBitmap.compress(
                        Bitmap.CompressFormat.JPEG,
                        100,
                        out
                    )
                }
                bitmap.recycle()
                if (rotatedBitmap != bitmap) {
                    rotatedBitmap.recycle()
                }
                val newExif = ExifInterface(file.absolutePath)
                newExif.setAttribute(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL.toString()
                )
                newExif.saveAttributes()
            }
        } catch (e: Exception) {
            Log.e("CameraActivity", "회전 보정 오류", e)
        }
    }
}