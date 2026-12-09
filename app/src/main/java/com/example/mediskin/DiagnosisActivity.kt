package com.example.mediskin

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.inputmethod.EditorInfo
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.mediskin.databinding.ActivityDiagnosisBinding
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DiagnosisActivity : AppCompatActivity() {

    private val chatHistory = mutableListOf<ChatMessage>()
    private var isSending = false
    private var completeMedicalData: ExtractedMedicalData? = null
    private lateinit var binding: ActivityDiagnosisBinding

    private var pendingBitmap: Bitmap? = null
    private var photoPath: String? = null
    private var imageId: Int? = null
    private var isAnalysisStarted = false
    private var questionnaireComplete = false
    private var isRecordSaved = false
    private var isHistoryMode = false

    private var lastPrediction: String = ""
    private var lastConfidence: Double = 0.0
    private var lastResultTitle: String = ""
    private var lastResultDescription: String = ""
    private var savedRecordTimestamp: String? = null
    private var isDiagnosisCompleted = false

    private val cameraLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val selectedPath = result.data?.getStringExtra("photo_path")
            if (!selectedPath.isNullOrEmpty()) {
                loadPhoto(selectedPath)
            }
        }
    }

    private val galleryLauncher = registerForActivityResult(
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
                        "selected_skin_${System.currentTimeMillis()}.jpg"
                    )
                    contentResolver.openInputStream(uri)?.use { input ->
                        savedFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                    photoPath = savedFile.absolutePath
                    setPendingImage(bitmap)
                } else {
                    Toast.makeText(this, "이미지를 불러올 수 없습니다.", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this, "이미지를 불러올 수 없습니다.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDiagnosisBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.chatScroll.setBackgroundColor(Color.TRANSPARENT)

        binding.backBtn.setOnClickListener {
            finish()
        }

        binding.PlusBtn.setOnClickListener {
            binding.Menu.visibility =
                if (binding.Menu.visibility == View.VISIBLE) {
                    View.GONE
                } else {
                    View.VISIBLE
                }
        }

        binding.cameraBtn.setOnClickListener {
            binding.Menu.visibility = View.GONE
            val intent = Intent(this, CameraActivity::class.java)
            cameraLauncher.launch(intent)
        }

        binding.galleryBtn.setOnClickListener {
            binding.Menu.visibility = View.GONE
            galleryLauncher.launch("image/*")
        }

        binding.arrowUp.setOnClickListener {
            sendMessage()
        }

        binding.inputBox.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendMessage()
                true
            } else {
                false
            }
        }

        val recordJson = intent.getStringExtra("record_json")
        if (!recordJson.isNullOrEmpty()) {
            restoreDiagnosisRecord(recordJson)
        } else {
            resetSessionState()
            val receivedPhotoPath = intent.getStringExtra("photo_path")
            if (!receivedPhotoPath.isNullOrEmpty()) {
                loadPhoto(receivedPhotoPath)
            }
        }
    }

    private fun resetSessionState() {
        isHistoryMode = false
        isRecordSaved = false
        isAnalysisStarted = false
        questionnaireComplete = false
        isDiagnosisCompleted = false
        imageId = null
        savedRecordTimestamp = null
        lastPrediction = ""
        lastConfidence = 0.0
        lastResultTitle = ""
        lastResultDescription = ""
        completeMedicalData = null
        chatHistory.clear()
    }

    private fun getBearerToken(): String? {
        val sharedPref = getSharedPreferences("UserPrefs", MODE_PRIVATE)
        val rawToken = sharedPref.getString("access_token", null) ?: return null
        return if (rawToken.startsWith("Bearer ", ignoreCase = true)) rawToken else "Bearer $rawToken"
    }

    private fun showChatScreen() {
        binding.ShImg.visibility = View.GONE
        binding.MainTitle.visibility = View.GONE
        binding.chatScroll.visibility = View.VISIBLE
    }

    private fun applyRoundedCorners(view: View, radiusDp: Int = 16) {
        val radiusPx = dp(radiusDp).toFloat()
        view.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(v: View, outline: Outline) {
                outline.setRoundRect(0, 0, v.width, v.height, radiusPx)
            }
        }
        view.clipToOutline = true
    }

    private fun mapDiseaseName(code: String?, fallbackName: String? = null): String {
        if (!fallbackName.isNullOrBlank()) return fallbackName
        return when (code?.uppercase(Locale.ROOT)) {
            "MEL" -> "악성흑색종"
            "BCC" -> "기저세포암"
            "SCC" -> "편평세포암"
            "NEV" -> "멜라닌세포 모반"
            else -> "피부 병변"
        }
    }

    private fun restoreDiagnosisRecord(recordJson: String) {
        try {
            val record = Gson().fromJson(
                recordJson,
                MyPageActivity.ActualRecordData::class.java
            )
            isHistoryMode = true
            isRecordSaved = true
            isAnalysisStarted = true
            questionnaireComplete = true
            isDiagnosisCompleted = true

            binding.inputBox.visibility = View.GONE
            binding.arrowUp.visibility = View.GONE
            binding.PlusBtn.visibility = View.GONE
            binding.Menu.visibility = View.GONE
            binding.pendingImg.visibility = View.GONE
            binding.diagnosisResult.visibility = View.GONE
            binding.followUpContainer.visibility = View.GONE

            showChatScreen()
            binding.chatContainer.removeAllViews()
            chatHistory.clear()

            val savedPhotoPath = record.photoPath
            if (!savedPhotoPath.isNullOrEmpty()) {
                val file = File(savedPhotoPath)
                if (file.exists()) {
                    val bitmap = BitmapFactory.decodeFile(savedPhotoPath)
                    if (bitmap != null) {
                        photoPath = savedPhotoPath
                        addUserMessage(bitmap, "")
                    }
                }
            }

            val savedMessages = record.messages ?: emptyList()
            chatHistory.addAll(savedMessages)
            var needsTopMarginAfterResult = false

            savedMessages.forEach { message ->
                if (message.role == "model" && message.text.contains("의 확률로")) {
                    val resultParts = message.text.split("\n", limit = 2)
                    val resultTitle = resultParts.getOrNull(0) ?: message.text
                    val resultDescription = resultParts.getOrNull(1) ?: ""
                    val diseaseClass = record.prediction?.uppercase(Locale.ROOT) ?: ""
                    val diseaseName = mapDiseaseName(diseaseClass)

                    val spannable = SpannableString(resultTitle).apply {
                        setSpan(
                            StyleSpan(Typeface.BOLD),
                            0,
                            length,
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                        )
                    }
                    val percentageEnd = resultTitle.indexOf("%")
                    if (percentageEnd >= 0) {
                        spannable.setSpan(
                            ForegroundColorSpan(Color.parseColor("#0057B8")),
                            0,
                            percentageEnd + 1,
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                        )
                    }
                    val diseaseStart = resultTitle.indexOf(diseaseName)
                    if (diseaseStart >= 0) {
                        spannable.setSpan(
                            ForegroundColorSpan(Color.parseColor("#0057B8")),
                            diseaseStart,
                            diseaseStart + diseaseName.length,
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                        )
                    }

                    bindDiagnosisResultXml(
                        spannable,
                        resultDescription,
                        diseaseClass
                    )
                    needsTopMarginAfterResult = true
                } else {
                    when (message.role) {
                        "user" -> {
                            addUserMessage(null, message.text)
                            if (needsTopMarginAfterResult) {
                                val lastChild = binding.chatContainer.getChildAt(binding.chatContainer.childCount - 1)
                                (lastChild?.layoutParams as? LinearLayout.LayoutParams)?.apply {
                                    topMargin = dp(24)
                                    lastChild.layoutParams = this
                                }
                                needsTopMarginAfterResult = false
                            }
                        }
                        "model" -> {
                            addBotMessage(message.text)
                            if (needsTopMarginAfterResult) {
                                val lastChild = binding.chatContainer.getChildAt(binding.chatContainer.childCount - 1)
                                (lastChild?.layoutParams as? LinearLayout.LayoutParams)?.apply {
                                    topMargin = dp(24)
                                    lastChild.layoutParams = this
                                }
                                needsTopMarginAfterResult = false
                            }
                        }
                    }
                }
            }
            scrollToBottom()
        } catch (e: Exception) {
            Toast.makeText(this, "진단 기록을 불러오는 중 오류가 발생했습니다.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadPhoto(photoPath: String) {
        val file = File(photoPath)
        if (file.exists()) {
            val bitmap = BitmapFactory.decodeFile(photoPath)
            if (bitmap != null) {
                this.photoPath = photoPath
                setPendingImage(bitmap)
            } else {
                Toast.makeText(this, "이미지를 불러올 수 없습니다.", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(this, "이미지를 불러올 수 없습니다.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setPendingImage(bitmap: Bitmap) {
        pendingBitmap = bitmap
        imageId = null
        binding.pendingImg.setImageBitmap(bitmap)
        applyRoundedCorners(binding.pendingImg, 16)
        binding.pendingImg.visibility = View.VISIBLE
        showChatScreen()
    }

    private fun sendMessage() {
        if (isSending || isHistoryMode) return
        val message = binding.inputBox.text.toString().trim()
        val image = pendingBitmap
        if (message.isEmpty() && image == null) return

        showChatScreen()
        addUserMessage(image, message)
        binding.inputBox.text.clear()
        pendingBitmap = null
        binding.pendingImg.setImageDrawable(null)
        binding.pendingImg.visibility = View.GONE
        scrollToBottom()

        if (message.isEmpty()) {
            val currentPath = photoPath
            if (!currentPath.isNullOrEmpty() && imageId == null) {
                uploadImageFirst(currentPath, pendingText = null)
            } else {
                Toast.makeText(this, "문진 내용을 함께 입력해 주세요.", Toast.LENGTH_SHORT).show()
            }
            return
        }

        if (isDiagnosisCompleted) {
            chatHistory.add(ChatMessage(role = "user", text = message))
            val answer = getCustomFollowUpAnswer(message)
            chatHistory.add(ChatMessage(role = "model", text = answer))
            updateDiagnosisRecordWithFollowUp()
            addBotMessageWithTyping(answer)
            return
        }

        val currentPath = photoPath
        if (currentPath.isNullOrEmpty()) {
            Toast.makeText(this, "진단을 위해 피부 사진을 먼저 첨부해 주세요.", Toast.LENGTH_SHORT).show()
            return
        }

        if (imageId == null) {
            uploadImageFirst(currentPath, pendingText = message)
        } else {
            requestDiagnosisTurn(message, imageId!!)
        }
    }

    // 1단계: /upload-skin-image 호출하여 image_id 발급
    private fun uploadImageFirst(filePath: String, pendingText: String?) {
        val token = getBearerToken()
        if (token == null) {
            Toast.makeText(this, "로그인이 필요합니다.", Toast.LENGTH_SHORT).show()
            return
        }

        val file = File(filePath)
        if (!file.exists()) {
            Toast.makeText(this, "이미지 파일을 찾을 수 없습니다.", Toast.LENGTH_SHORT).show()
            return
        }

        isSending = true
        val mimeType = when (file.extension.lowercase(Locale.ROOT)) {
            "png" -> "image/png"
            else -> "image/jpeg"
        }
        val requestBody = file.asRequestBody(mimeType.toMediaTypeOrNull())
        val multipartPart = MultipartBody.Part.createFormData("file", file.name, requestBody)

        RetrofitClient.service.uploadSkinImage(token, multipartPart)
            .enqueue(object : Callback<UploadSkinResponse> {
                override fun onResponse(
                    call: Call<UploadSkinResponse>,
                    response: Response<UploadSkinResponse>
                ) {
                    isSending = false
                    if (response.isSuccessful && response.body() != null) {
                        val uploadedId = response.body()!!.imageId
                        imageId = uploadedId
                        if (!pendingText.isNullOrBlank()) {
                            requestDiagnosisTurn(pendingText, uploadedId)
                        } else {
                            Toast.makeText(this@DiagnosisActivity, "사진이 업로드되었습니다. 증상을 입력해 주세요.", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        Toast.makeText(
                            this@DiagnosisActivity,
                            "이미지 업로드 실패 (${response.code()})",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                override fun onFailure(call: Call<UploadSkinResponse>, t: Throwable) {
                    isSending = false
                    Toast.makeText(
                        this@DiagnosisActivity,
                        "네트워크 오류: ${t.localizedMessage}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            })
    }

    // 2단계: /api/diagnose 호출하여 문진 진행 및 완료 시 예측 결과 수신
    private fun requestDiagnosisTurn(userMessage: String, targetImageId: Int) {
        val updatedHistory = chatHistory.toMutableList().apply {
            add(ChatMessage(role = "user", text = userMessage))
        }

        val requestBody = DiagnosisRequest(
            messages = updatedHistory,
            imageId = targetImageId
        )

        isSending = true
        RetrofitClient.service.sendDiagnosisMessage(requestBody)
            .enqueue(object : Callback<DiagnosisResponse> {
                override fun onResponse(
                    call: Call<DiagnosisResponse>,
                    response: Response<DiagnosisResponse>
                ) {
                    isSending = false
                    if (!response.isSuccessful || response.body() == null) {
                        Toast.makeText(
                            this@DiagnosisActivity,
                            "문진 요청 실패 (${response.code()})",
                            Toast.LENGTH_SHORT
                        ).show()
                        return
                    }

                    val body = response.body()!!
                    chatHistory.clear()
                    chatHistory.addAll(updatedHistory)
                    chatHistory.add(ChatMessage(role = "model", text = body.reply))
                    completeMedicalData = body.extractedData

                    addBotMessageWithTyping(body.reply) {
                        if (body.isComplete) {
                            questionnaireComplete = true
                            val pred = body.prediction
                            if (pred != null) {
                                isAnalysisStarted = true
                                showFinalDiagnosis(
                                    rawPrediction = pred.prediction,
                                    diseaseLabel = mapDiseaseName(pred.prediction, pred.predictionName),
                                    rawProbability = pred.confidence
                                )
                            } else {
                                Toast.makeText(
                                    this@DiagnosisActivity,
                                    "예측 결과를 받지 못했습니다.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                }

                override fun onFailure(call: Call<DiagnosisResponse>, t: Throwable) {
                    isSending = false
                    Toast.makeText(
                        this@DiagnosisActivity,
                        "서버 연결 실패: ${t.localizedMessage}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            })
    }

    private fun addUserMessage(bitmap: Bitmap?, message: String) {
        val messageLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#D9D9D9"))
                cornerRadius = dp(18).toFloat()
            }
        }
        if (bitmap != null) {
            val imageView = ImageView(this).apply {
                setImageBitmap(bitmap)
                scaleType = ImageView.ScaleType.CENTER_CROP
                adjustViewBounds = true
                applyRoundedCorners(this, 16)
            }
            messageLayout.addView(
                imageView,
                LinearLayout.LayoutParams(dp(220), dp(180))
            )
        }
        if (message.isNotEmpty()) {
            val textView = TextView(this).apply {
                text = message
                textSize = 16f
                setTextColor(Color.BLACK)
                maxWidth = dp(260)
            }
            val textParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            if (bitmap != null) {
                textParams.topMargin = dp(8)
            }
            messageLayout.addView(textView, textParams)
        }
        val layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = Gravity.END
            topMargin = dp(12)
            bottomMargin = dp(12)
        }
        binding.chatContainer.addView(messageLayout, layoutParams)
    }

    private fun bindDiagnosisResultXml(
        resultTitle: SpannableString,
        resultDescription: String,
        diseaseClass: String
    ) {
        val imageResource = if (diseaseClass.contains("MEL", ignoreCase = true)) {
            R.drawable.mel_gradcam
        } else {
            null
        }
        if (imageResource != null && BitmapFactory.decodeResource(resources, imageResource) != null) {
            binding.gradcam.setImageResource(imageResource)
            applyRoundedCorners(binding.gradcam, 16)
            binding.gradcam.visibility = View.VISIBLE
            binding.gradcamDescription.visibility = View.VISIBLE
        } else {
            binding.gradcam.visibility = View.GONE
            binding.gradcamDescription.visibility = View.GONE
        }
        binding.tvDiagnosisResult.text = resultTitle
        binding.tvDiagnosisDescription.text = resultDescription
        (binding.diagnosisResult.parent as? ViewGroup)?.removeView(binding.diagnosisResult)
        binding.chatContainer.addView(binding.diagnosisResult, binding.chatContainer.childCount)
        binding.diagnosisResult.visibility = View.VISIBLE
        scrollToBottom()
    }

    private fun saveDiagnosisRecord(
        prediction: String,
        confidence: Double,
        resultTitle: String,
        resultDescription: String,
        forceUpdate: Boolean = false
    ) {
        if (isHistoryMode) return
        if (isRecordSaved && !forceUpdate) return
        try {
            val sharedPref = getSharedPreferences("UserPrefs", MODE_PRIVATE)
            val email = sharedPref.getString("userEmail", "") ?: ""
            if (email.isEmpty()) {
                Toast.makeText(this, "로그인 정보를 확인할 수 없어 진단 기록을 저장하지 못했습니다.", Toast.LENGTH_SHORT).show()
                return
            }
            val currentPhotoPath = photoPath
            if (currentPhotoPath.isNullOrEmpty() || !File(currentPhotoPath).exists()) {
                Toast.makeText(this, "사진 파일을 확인할 수 없어 진단 기록을 저장하지 못했습니다.", Toast.LENGTH_SHORT).show()
                return
            }

            val key = "recent_records_list_$email"
            val gson = Gson()
            val type = object : TypeToken<ArrayList<MyPageActivity.ActualRecordData>>() {}.type
            val records: ArrayList<MyPageActivity.ActualRecordData> =
                sharedPref.getString(key, null)?.let { json ->
                    gson.fromJson<ArrayList<MyPageActivity.ActualRecordData>>(json, type) ?: arrayListOf()
                } ?: arrayListOf()

            val date = savedRecordTimestamp ?: SimpleDateFormat(
                "yyyy.MM.dd HH:mm",
                Locale.KOREA
            ).format(Date()).also {
                savedRecordTimestamp = it
            }

            val diagnosisMessage = ChatMessage(
                role = "model",
                text = "$resultTitle\n$resultDescription"
            )

            val savedMessages = mutableListOf<ChatMessage>().apply {
                addAll(chatHistory)
                add(diagnosisMessage)
            }

            val updatedRecord = MyPageActivity.ActualRecordData(
                date = date,
                prediction = prediction,
                photoPath = currentPhotoPath,
                confidence = confidence,
                messages = savedMessages
            )

            val existingIndex = records.indexOfFirst {
                it.date == date && it.photoPath == currentPhotoPath
            }
            if (existingIndex >= 0) {
                records[existingIndex] = updatedRecord
            } else {
                records.add(updatedRecord)
            }

            sharedPref.edit()
                .putString(key, gson.toJson(records))
                .apply()
            isRecordSaved = true

            if (!forceUpdate) {
                Toast.makeText(this, "진단 기록이 저장되었습니다.", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "진단 기록 저장 중 오류가 발생했습니다.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateDiagnosisRecordWithFollowUp() {
        if (lastResultTitle.isEmpty()) return
        saveDiagnosisRecord(
            prediction = lastPrediction,
            confidence = lastConfidence,
            resultTitle = lastResultTitle,
            resultDescription = lastResultDescription,
            forceUpdate = true
        )
    }

    private fun scrollToBottom() {
        binding.chatScroll.post {
            binding.chatScroll.fullScroll(View.FOCUS_DOWN)
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun showFinalDiagnosis(
        rawPrediction: String,
        diseaseLabel: String,
        rawProbability: Double
    ) {
        if (isRecordSaved || isHistoryMode) return

        val percentageRaw = if (rawProbability <= 1.0) {
            rawProbability * 100.0
        } else {
            rawProbability
        }
        val percentage = percentageRaw.coerceIn(0.0, 100.0)
        val diseaseClass = rawPrediction.uppercase(Locale.ROOT)
        val nameText = "${diseaseLabel}일 가능성이 있습니다."

        val resultTitle = String.format(
            Locale.getDefault(),
            "%.1f%%의 확률로 %s",
            percentage,
            nameText
        )
        val resultDescription = String.format(
            Locale.getDefault(),
            "사진과 문진 내용을 함께 분석한 결과, 가장 가능성이 높은 유형은 %s(%s)이며 확률은 %.1f%%입니다. 병변의 크기·모양·색상 변화나 통증, 출혈 등 이상 징후가 나타나면 피부과 전문의의 진료를 받아보시기 바랍니다.",
            diseaseLabel,
            diseaseClass,
            percentage
        )

        val spannable = SpannableString(resultTitle).apply {
            setSpan(
                StyleSpan(Typeface.BOLD),
                0,
                length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
        val percentageEnd = resultTitle.indexOf("%")
        if (percentageEnd >= 0) {
            spannable.setSpan(
                ForegroundColorSpan(Color.parseColor("#0057B8")),
                0,
                percentageEnd + 1,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
        val diseaseStart = resultTitle.indexOf(diseaseLabel)
        if (diseaseStart >= 0) {
            spannable.setSpan(
                ForegroundColorSpan(Color.parseColor("#0057B8")),
                diseaseStart,
                diseaseStart + diseaseLabel.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }

        isDiagnosisCompleted = true
        bindDiagnosisResultXml(
            spannable,
            resultDescription,
            diseaseClass
        )

        lastPrediction = diseaseClass
        lastConfidence = percentage
        lastResultTitle = resultTitle
        lastResultDescription = resultDescription

        saveDiagnosisRecord(
            prediction = diseaseClass,
            confidence = percentage,
            resultTitle = resultTitle,
            resultDescription = resultDescription
        )

        binding.tvFollowUp1.text = "해당 질환의 치료 방법에 대해 알려줘"
        binding.tvFollowUp2.text = "다른 부위에도 의심되는 병변이 있어"

        (binding.followUpContainer.parent as? ViewGroup)?.removeView(binding.followUpContainer)
        binding.chatContainer.addView(binding.followUpContainer, binding.chatContainer.childCount)
        binding.followUpContainer.visibility = View.VISIBLE

        binding.followUpCard1.setOnClickListener {
            val question = binding.tvFollowUp1.text.toString()
            val answer =
                "분석 결과는 참고용이며, 정확한 진단은 피부과 전문의 진료가 필요합니다. 크기나 색, 모양 변화가 계속된다면 진료를 받아보시는 것이 좋아요."
            binding.followUpContainer.visibility = View.GONE
            addUserMessage(null, question)
            chatHistory.add(ChatMessage(role = "user", text = question))
            chatHistory.add(ChatMessage(role = "model", text = answer))
            updateDiagnosisRecordWithFollowUp()
            addBotMessageWithTyping(answer)
        }

        binding.followUpCard2.setOnClickListener {
            val question = binding.tvFollowUp2.text.toString()
            val answer =
                "변화나 증상이 확인된 병변이 있다면 피부과 전문의에게 함께 확인해 보시는 것을 권장합니다. 특히 통증, 진물, 출혈이 생기면 빠르게 방문해 주세요."
            binding.followUpContainer.visibility = View.GONE
            addUserMessage(null, question)
            chatHistory.add(ChatMessage(role = "user", text = question))
            chatHistory.add(ChatMessage(role = "model", text = answer))
            updateDiagnosisRecordWithFollowUp()
            addBotMessageWithTyping(answer)
        }
        scrollToBottom()
    }

    private fun addBotMessage(message: String) {
        val messageText = TextView(this).apply {
            text = message
            textSize = 16f
            setTextColor(Color.BLACK)
            setPadding(dp(4), dp(8), dp(12), dp(8))
            setLineSpacing(dp(4).toFloat(), 1f)
            maxWidth = dp(310)
        }
        val layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = Gravity.START
            bottomMargin = dp(14)
        }
        binding.chatContainer.addView(messageText, layoutParams)
    }

    private fun addTypingIndicator(): TextView {
        val typingView = TextView(this).apply {
            text = "• • •"
            textSize = 16f
            setTextColor(Color.DKGRAY)
            setPadding(dp(14), dp(10), dp(14), dp(10))
            maxWidth = dp(280)
        }
        val layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = Gravity.START
            bottomMargin = dp(14)
        }
        binding.chatContainer.addView(typingView, layoutParams)
        scrollToBottom()
        return typingView
    }

    private fun addBotMessageWithTyping(
        fullMessage: String,
        typingDelayMs: Long = 22L,
        preTypingPauseMs: Long = 400L,
        step: Int = 1,
        onComplete: (() -> Unit)? = null
    ) {
        val handler = Handler(Looper.getMainLooper())
        val messageText = TextView(this).apply {
            text = ""
            textSize = 16f
            setTextColor(Color.BLACK)
            setPadding(dp(4), dp(8), dp(12), dp(8))
            setLineSpacing(dp(4).toFloat(), 1f)
            maxWidth = dp(310)
        }
        val layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = Gravity.START
            bottomMargin = dp(14)
        }
        val indicatorView = addTypingIndicator()
        handler.postDelayed({
            if (isFinishing || isDestroyed) return@postDelayed

            binding.chatContainer.removeView(indicatorView)
            binding.chatContainer.addView(messageText, layoutParams)

            var currentIndex = 0
            val typeRunnable = object : Runnable {
                override fun run() {
                    if (isFinishing || isDestroyed) return
                    if (currentIndex < fullMessage.length) {
                        currentIndex = (currentIndex + step).coerceAtMost(fullMessage.length)
                        messageText.text = fullMessage.substring(0, currentIndex)
                        scrollToBottom()
                        handler.postDelayed(this, typingDelayMs)
                    } else {
                        onComplete?.invoke()
                    }
                }
            }
            handler.post(typeRunnable)
        }, preTypingPauseMs)
    }

    private fun getCustomFollowUpAnswer(userQuestion: String): String {
        val normalized = userQuestion.trim()
        if (normalized == "방금 나온 질환에 대해 설명해줘") {
            return "악성흑색종은 멜라닌 색소를 만들어 내는 멜라닌 세포의 악성화로 인해 발생하는 피부암으로, 자외선 노출이나 유전적 요인 등이 주된 발생 원인입니다. 다른 피부암에 비해 전이가 빠르고 치명률이 높아 조기 발견과 신속한 치료가 매우 중요합니다. 기존에 있던 점의 모양이 비대칭적으로 변하거나 경계가 불규칙해지고, 색조가 다양해지거나 지름이 6mm 이상으로 커지는 등의 변화(ABCDE 징후)가 나타나면 즉시 정밀 검진을 받아야 합니다. 사용자님의 병변에 대한 정확한 판단과 안내는 피부과 전문의의 진료를 통해 받으시기를 권장합니다."
        }
        return "추가로 궁금하신 점은 피부과 전문의 진료를 통해 확인해 보시길 권해 드려요."
    }
}