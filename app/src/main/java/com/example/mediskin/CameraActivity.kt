package com.example.mediskin

import android.content.Intent
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.animation.LinearInterpolator
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class CameraActivity : AppCompatActivity() {

    private var imageCapture: ImageCapture? = null
    private lateinit var cameraExecutor: ExecutorService

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_camera)

        // 1. 카메라 실행을 위한 쓰레드 풀 준비
        cameraExecutor = Executors.newSingleThreadExecutor()

        // 2. 카메라 시작
        startCamera()

        // 3. 스캔 애니메이션 시작
        startScanningAnimation()

        // 4. 뒤로가기 버튼 (outline_che)
        findViewById<ImageView>(R.id.outline_che).setOnClickListener {
            finish()
        }

        // 5. 카메라 버튼 클릭 이벤트
        findViewById<ImageView>(R.id.caemra_button).setOnClickListener {
            takePhotoAndUpload()
        }
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            val cameraProvider: ProcessCameraProvider = cameraProviderFuture.get()

            // 미리보기(Preview) 설정
            val preview = Preview.Builder()
                .build()
                .also {
                    it.setSurfaceProvider(findViewById<PreviewView>(R.id.viewFinder).surfaceProvider)
                }

            // 사진 촬영(ImageCapture) 설정
            imageCapture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build()

            // 후면 카메라 선택
            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

            try {
                // 기존 바인딩 해제 후 다시 바인딩
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    this, cameraSelector, preview, imageCapture
                )
            } catch (exc: Exception) {
                Log.e("CameraActivity", "카메라 바인딩 실패", exc)
            }

        }, ContextCompat.getMainExecutor(this))
    }

    private fun takePhotoAndUpload() {
        val imageCapture = imageCapture ?: return

        // 1. 사진 저장할 임시 파일 생성
        val photoFile = File(
            externalCacheDir,
            "diagnosis_${System.currentTimeMillis()}.jpg"
        )

        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

        // 2. 사진 촬영 실행
        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageSavedCallback {
                override fun onError(exc: ImageCaptureException) {
                    Log.e("CameraActivity", "촬영 실패: ${exc.message}", exc)
                }

                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    // 촬영 성공 시 서버 업로드 함수 호출
                    uploadImageToServer(photoFile)
                }
            }
        )
    }

    private fun uploadImageToServer(file: File) {
        // 3. 사진 파일을 서버 전송용 MultipartBody로 변환
        val requestFile = file.asRequestBody("image/jpeg".toMediaTypeOrNull())
        val body = MultipartBody.Part.createFormData("file", file.name, requestFile)

        // 4. FastAPI 서버 통신 (Retrofit)
        // DiagnosisResponse는 본인의 서버 응답 모델에 맞게 수정 필요
        RetrofitClient.service.uploadDiagnosisImage(body).enqueue(object : Callback<Void> {
            override fun onResponse(call: Call<Void>, response: Response<Void>) {
                if (response.isSuccessful) {
                    Toast.makeText(this@CameraActivity, "진단 요청 성공!", Toast.LENGTH_SHORT).show()
                    // 진단 기록이 생겼음을 로컬에 저장(메인 화면 문구 변경용)
                    val sharedPref = getSharedPreferences("UserPrefs", MODE_PRIVATE)
                    val editor = sharedPref.edit()
                    editor.putBoolean("hasRecord", true)
                    editor.apply()

                    // MetaDataActivity로 이동
                    val intent = Intent(this@CameraActivity, MetaDataActivity::class.java)
                    startActivity(intent)
                    // 성공 시 결과 화면으로 이동하거나 마이페이지로 복귀
                    finish()
                } else {
                    Toast.makeText(this@CameraActivity, "서버 응답 오류", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<Void>, t: Throwable) {
                Log.e("CameraActivity", "서버 전송 실패: ${t.message}")
                Toast.makeText(this@CameraActivity, "네트워크 연결 실패", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun startScanningAnimation() {
        val gradationBar = findViewById<View>(R.id.gradation_bar)
        val rectangleBar = findViewById<ImageView>(R.id.rectangle_bar)
        val upLeft = findViewById<View>(R.id.vector_up_left)
        val downLeft = findViewById<View>(R.id.vector_down_left)

        // 뷰가 완전히 그려진 후 좌표를 계산하기 위해 post 사용
        gradationBar.post {
            val startY = upLeft.y
            val endY = downLeft.y + downLeft.height - rectangleBar.height

            // 1. 직사각형 바 이동 애니메이션
            val rectAnim = ObjectAnimator.ofFloat(rectangleBar, "translationY", startY, endY).apply {
                duration = 2000 // 애니메이션이 한 번 실행되는 데 걸리는 시간(밀리초 단위)
                repeatCount = ObjectAnimator.INFINITE // 애니메이션 무한 반복
                repeatMode = ObjectAnimator.REVERSE // 애니메이션 역방향으로 되돌아가며 반복
                interpolator = LinearInterpolator()
            }

            // 2. 그라데이션 바 이동 애니메이션
            val gradAnim = ObjectAnimator.ofFloat(gradationBar, "translationY", startY, endY).apply {
                duration = 2000
                repeatCount = ObjectAnimator.INFINITE
                repeatMode = ObjectAnimator.REVERSE
                interpolator = LinearInterpolator()
            }

            // 3. 그라데이션 바 깜빡임 효과 (더 실감나게)
            val alphaAnim = ObjectAnimator.ofFloat(gradationBar, "alpha", 0.3f, 0.8f).apply {
                duration = 1000
                repeatCount = ObjectAnimator.INFINITE
                repeatMode = ObjectAnimator.REVERSE
            }

            // 전체 애니메이션 통합 실행
            AnimatorSet().apply {
                playTogether(rectAnim, gradAnim, alphaAnim)
                start()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
    }
}