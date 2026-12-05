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
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DiagnosisActivity : AppCompatActivity() {

    // 전체 대화 기록
    private val chatHistory = mutableListOf<ChatMessage>()

    // 서버 요청 중복 방지
    private var isSending = false

    // 문진 완료 시 추출된 데이터
    private var completeMedicalData: ExtractedMedicalData? = null
    private lateinit var binding: ActivityDiagnosisBinding

    // 전송하기 전 선택한 사진
    private var pendingBitmap: Bitmap? = null

    // 분석에 사용할 원본 사진 경로
    private var photoPath: String? = null

    // 백엔드에서 사진 업로드 후 반환받은 이미지 ID
    private var imageId: Int? = null

    // 이미지 진단 중복 호출 방지
    private var isAnalysisStarted = false

    // 문진 진행 단계
    private var mockConversationStep = 0

    // 문진 완료 여부
    private var questionnaireComplete = false

    // 진단 기록 중복 저장 방지
    private var isRecordSaved = false

    // 과거 진단 기록 상세 화면 여부
    private var isHistoryMode = false

    // 최종 진단 결과 저장 갱신용 값
    private var lastPrediction: String = ""
    private var lastConfidence: Double = 0.0
    private var lastResultTitle: String = ""
    private var lastResultDescription: String = ""
    private var savedRecordTimestamp: String? = null
    private var isDiagnosisCompleted = false

    // 카메라 실행 결과 받기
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

    // 갤러리에서 사진 선택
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

        // 채팅창 배경 투명 처리
        binding.chatScroll.setBackgroundColor(Color.TRANSPARENT)

        // 뒤로가기
        binding.backBtn.setOnClickListener {
            finish()
        }

        // + 버튼으로 첨부 메뉴 열기 / 닫기
        binding.PlusBtn.setOnClickListener {
            binding.Menu.visibility =
                if (binding.Menu.visibility == View.VISIBLE) {
                    View.GONE
                } else {
                    View.VISIBLE
                }
        }

        // 카메라 버튼
        binding.cameraBtn.setOnClickListener {
            binding.Menu.visibility = View.GONE
            val intent = Intent(this, CameraActivity::class.java)
            cameraLauncher.launch(intent)
        }

        // 갤러리 버튼
        binding.galleryBtn.setOnClickListener {
            binding.Menu.visibility = View.GONE
            galleryLauncher.launch("image/*")
        }

        // 메시지 전송 버튼
        binding.arrowUp.setOnClickListener {
            sendMessage()
        }

        // 키보드 전송 버튼
        binding.inputBox.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendMessage()
                true
            } else {
                false
            }
        }

        // 과거 진단 기록 또는 사진 경로 전달 확인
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

    // 새 진단 세션 상태 초기화
    private fun resetSessionState() {
        isHistoryMode = false
        isRecordSaved = false
        isAnalysisStarted = false
        questionnaireComplete = false
        isDiagnosisCompleted = false
        mockConversationStep = 0
        savedRecordTimestamp = null
        lastPrediction = ""
        lastConfidence = 0.0
        lastResultTitle = ""
        lastResultDescription = ""
        chatHistory.clear()
    }

    // 채팅 화면 표시
    private fun showChatScreen() {
        binding.ShImg.visibility = View.GONE
        binding.MainTitle.visibility = View.GONE
        binding.chatScroll.visibility = View.VISIBLE
    }

    // 뷰 모서리 둥글게 자르기
    private fun applyRoundedCorners(view: View, radiusDp: Int = 16) {
        val radiusPx = dp(radiusDp).toFloat()
        view.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(v: View, outline: Outline) {
                outline.setRoundRect(0, 0, v.width, v.height, radiusPx)
            }
        }
        view.clipToOutline = true
    }

    // 저장된 진단 기록의 채팅 내역 복원 (진단 결과 및 권고 사항 아래에 추가 질문/답변 배치)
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
                if (
                    message.role == "model" &&
                    message.text.contains("의 확률로")
                ) {
                    val resultParts = message.text.split("\n", limit = 2)
                    val resultTitle = resultParts.getOrNull(0) ?: message.text
                    val resultDescription = resultParts.getOrNull(1) ?: ""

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
                    val diseaseName = when (record.prediction?.uppercase(Locale.ROOT)) {
                        "MEL" -> "악성흑색종"
                        else -> "미확인 병변"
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
                        "MEL"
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

    // 사진 경로로 사진 불러오기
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

    // 선택한 사진 미리보기
    private fun setPendingImage(bitmap: Bitmap) {
        pendingBitmap = bitmap
        imageId = null
        binding.pendingImg.setImageBitmap(bitmap)
        applyRoundedCorners(binding.pendingImg, 16)
        binding.pendingImg.visibility = View.VISIBLE
        showChatScreen()
    }

    // 사진 또는 글 전송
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
            if (questionnaireComplete && !isAnalysisStarted) {
                startMockImageDiagnosis()
            } else {
                Toast.makeText(this, "사진이 첨부되었습니다. 문진 내용을 입력해 주세요.", Toast.LENGTH_SHORT).show()
            }
            return
        }

        chatHistory.add(
            ChatMessage(
                role = "user",
                text = message
            )
        )

        if (isDiagnosisCompleted) {
            val answer = getCustomFollowUpAnswer(message)
            chatHistory.add(ChatMessage(role = "model", text = answer))
            updateDiagnosisRecordWithFollowUp()
            addBotMessageWithTyping(answer)
        } else {
            sendMockDiagnosis()
        }
    }

    // 시연용 목데이터 문진 함수
    private fun sendMockDiagnosis() {
        val responses = listOf(
            "귀 뒤에 있던 점이 최근 몇 달 사이에 커지고 색도 진해졌군요. 혹시 그 부위의 크기나 모양은 어떻게 되나요?",
            "점의 크기가 8mm 정도로 커졌고 가장자리가 울퉁불퉁하면서 검은색과 갈색이 섞여 튀어나온 모양이군요. 자세히 설명해 주셔서 감사합니다. 혹시 해당 부위에 가려움이나 통증 같은 다른 불편한 증상은 전혀 없으신가요?",
            "가끔 가려우시고 얼마 전에 피도 조금 났었군요. 말씀해 주신 내용을 종합해 보면, 귀 뒤에 있던 점이 최근 8mm 크기로 커지고 색과 모양이 불규칙해졌으며 가려움과 출혈이 동반된 상태입니다. 이러한 변화가 있으신 만큼, 가급적 빠른 시일 내에 피부과 전문의를 찾아 정밀 검사를 받아보시길 권유드립니다. 이제 사진과 함께 분석해 볼게요."
        )
        val currentStep = mockConversationStep
        if (currentStep >= responses.size) return

        val botReply = responses[currentStep]
        chatHistory.add(
            ChatMessage(
                role = "model",
                text = botReply
            )
        )
        addBotMessageWithTyping(botReply) {
            mockConversationStep++
            if (mockConversationStep >= responses.size) {
                questionnaireComplete = true
                Handler(Looper.getMainLooper()).postDelayed({
                    if (isFinishing || isDestroyed) return@postDelayed
                    if (photoPath != null) {
                        startMockImageDiagnosis()
                    } else {
                        val notice = "사진을 첨부해 주시면 분석을 시작할게요."
                        chatHistory.add(ChatMessage(role = "model", text = notice))
                        addBotMessageWithTyping(notice)
                    }
                }, 1000)
            }
        }
    }

    // 문진 답변에 따른 목데이터 진단 결과 결정 (MEL 고정)
    private fun getMockDiagnosisResult(): Pair<String, Double> {
        return Pair("MEL", 0.712)
    }

    // 시연용 목데이터 이미지 진단 함수
    private fun startMockImageDiagnosis() {
        if (isAnalysisStarted || isHistoryMode) return
        val currentPhotoPath = photoPath
        if (currentPhotoPath.isNullOrEmpty()) {
            addBotMessage("피부 사진을 첨부해 주시면 분석 결과를 안내해 드릴게요.")
            scrollToBottom()
            return
        }
        val file = File(currentPhotoPath)
        if (!file.exists()) {
            addBotMessage("첨부한 사진을 찾을 수 없습니다. 사진을 다시 첨부해 주세요.")
            scrollToBottom()
            return
        }
        isAnalysisStarted = true
        Toast.makeText(this, "데이터 분석 결과입니다.", Toast.LENGTH_SHORT).show()
        val (mockPrediction, mockConfidence) = getMockDiagnosisResult()
        showFinalDiagnosis(
            mockPrediction,
            mockConfidence
        )
    }

    // 사용자 메시지 추가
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

    // XML의 diagnosis_result 뷰에 MEL 데이터 바인딩 후 chatContainer에 말풍선 없이 배치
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

    // 로컬 진단 기록 저장 (진단 결과 뒤에 추가 질문·답변이 이어지도록 저장)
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
            val sharedPref = getSharedPreferences(
                "UserPrefs",
                MODE_PRIVATE
            )
            val email = sharedPref.getString("userEmail", "") ?: ""

            if (email.isEmpty()) {
                Toast.makeText(this, "로그인 정보를 확인할 수 없어 진단 기록을 저장하지 못했습니다.", Toast.LENGTH_SHORT)
                    .show()
                return
            }
            val currentPhotoPath = photoPath
            if (currentPhotoPath.isNullOrEmpty() ||
                !File(currentPhotoPath).exists()
            ) {
                Toast.makeText(this, "사진 파일을 확인할 수 없어 진단 기록을 저장하지 못했습니다.", Toast.LENGTH_SHORT)
                    .show()
                return
            }
            val key = "recent_records_list_$email"
            val gson = Gson()
            val type = object :
                TypeToken<ArrayList<MyPageActivity.ActualRecordData>>() {}.type
            val records: ArrayList<MyPageActivity.ActualRecordData> =
                sharedPref.getString(key, null)?.let { json ->
                    gson.fromJson<ArrayList<MyPageActivity.ActualRecordData>>(
                        json,
                        type
                    ) ?: arrayListOf()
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

            // 문진 완료 마지막 안내 이후 추가된 대화만 분리해 진단 결과 아래로 배치
            val baseMessages = mutableListOf<ChatMessage>()
            val followUpMessages = mutableListOf<ChatMessage>()
            var reachedSummary = false

            for (msg in chatHistory) {
                if (!reachedSummary) {
                    baseMessages.add(msg)
                    if (msg.role == "model" && msg.text.contains("이제 사진과 함께 분석해 볼게요.")) {
                        reachedSummary = true
                    }
                } else {
                    followUpMessages.add(msg)
                }
            }

            val savedMessages = mutableListOf<ChatMessage>().apply {
                addAll(baseMessages)
                add(diagnosisMessage)
                addAll(followUpMessages)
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

    // 추가 질문 및 답변까지 진단 기록에 반영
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

    // 채팅창을 맨 아래로 이동
    private fun scrollToBottom() {
        binding.chatScroll.post {
            binding.chatScroll.fullScroll(View.FOCUS_DOWN)
        }
    }

    // dp 변환
    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    // 최종 진단 결과를 XML 리포트 뷰로 표시 (MEL 단일 처리)
    private fun showFinalDiagnosis(
        rawPrediction: String,
        rawProbability: Double
    ) {
        if (isRecordSaved || isHistoryMode) return

        val percentageRaw = if (rawProbability <= 1.0) {
            rawProbability * 100.0
        } else {
            rawProbability
        }
        val percentage = percentageRaw.coerceIn(0.0, 100.0)
        val diseaseClass = "MEL"
        val diseaseName = "악성흑색종"
        val nameText = "악성흑색종일 가능성이 있습니다."

        val resultTitle = String.format(
            Locale.getDefault(),
            "%.1f%%의 확률로 %s",
            percentage,
            nameText
        )
        val resultDescription = String.format(
            Locale.getDefault(),
            "사진과 말씀해 주신 내용을 함께 분석한 결과, 가장 가능성이 높은 유형은 %s(%s)이며 확률은 %.1f%%입니다. 악성흑색종의 경우 초기엔 가려움이나 통증 같은 자각 증상이 없으며 평범한 검은 반점으로 보입니다. 점의 모양·크기·색 변화나 통증, 출혈 등 이상 징후가 나타나면 악성화를 의심해야 합니다.",
            diseaseName,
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
        val diseaseStart = resultTitle.indexOf(diseaseName)
        if (diseaseStart >= 0) {
            spannable.setSpan(
                ForegroundColorSpan(Color.parseColor("#0057B8")),
                diseaseStart,
                diseaseStart + diseaseName.length,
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

        // 추가 질문 영역 표시 및 선택지 연결
        binding.tvFollowUp1.text = "흑색종의 치료 방법에 대해 알려줘"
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
                "가려움이나 크기 변화가 확인되었으므로 피부과 전문의에게 한 번 확인해 보시는 것을 권장합니다. 특히 통증, 진물, 출혈이 생기면 빠르게 방문해 주세요."
            binding.followUpContainer.visibility = View.GONE
            addUserMessage(null, question)
            chatHistory.add(ChatMessage(role = "user", text = question))
            chatHistory.add(ChatMessage(role = "model", text = answer))
            updateDiagnosisRecordWithFollowUp()
            addBotMessageWithTyping(answer)
        }
        scrollToBottom()
    }

    // Gemini 답변 메시지 추가(말풍선 배경 없이 텍스트만 표시)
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

    // 타이핑 중(...) 말풍선을 만들고 반환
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

    // 점 3개 표시 후 타이핑하며 챗봇 답변 출력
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
    // 진단 결과 이후 직접 입력한 질문에 대한 미리 준비된 답변 반환
    private fun getCustomFollowUpAnswer(userQuestion: String): String {
        val normalized = userQuestion.trim()
        if (normalized == "방금 나온 질환에 대해 설명해줘") {
            return "악성흑색종은 멜라닌 색소를 만들어 내는 멜라닌 세포의 악성화로 인해 발생하는 피부암으로, 자외선 노출이나 유전적 요인 등이 주된 발생 원인입니다. 다른 피부암에 비해 전이가 빠르고 치명률이 높아 조기 발견과 신속한 치료가 매우 중요합니다. 기존에 있던 점의 모양이 비대칭적으로 변하거나 경계가 불규칙해지고, 색조가 다양해지거나 지름이 6mm 이상으로 커지는 등의 변화(ABCDE 징후)가 나타나면 즉시 정밀 검진을 받아야 합니다. 사용자님의 병변에 대한 정확한 판단과 안내는 피부과 전문의의 진료를 통해 받으시기를 권장합니다."
        }
        return "추가로 궁금하신 점은 피부과 전문의 진료를 통해 확인해 보시길 권해 드려요."
    }
}