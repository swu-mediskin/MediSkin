package com.example.mediskin

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.imageview.ShapeableImageView
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.io.File
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var ivHome: ImageView
    private lateinit var tvHome: TextView
    private lateinit var ivPaper: ImageView
    private lateinit var tvPaper: TextView
    private lateinit var ivProfile: ImageView
    private lateinit var tvProfile: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        ivHome = findViewById(R.id.iv_home)
        tvHome = findViewById(R.id.tv_home)
        ivPaper = findViewById(R.id.iv_paper)
        tvPaper = findViewById(R.id.tv_paper)
        ivProfile = findViewById(R.id.iv_profile)
        tvProfile = findViewById(R.id.tv_profile)

        setNavActive(ivHome, tvHome)
        setNavInactive(ivPaper, tvPaper)
        setNavInactive(ivProfile, tvProfile)

        findViewById<LinearLayout>(R.id.nav_paper)?.setOnClickListener {
            startActivity(Intent(this, CameraActivity::class.java))
        }
        findViewById<LinearLayout>(R.id.nav_profile)?.setOnClickListener {
            setNavActive(ivProfile, tvProfile)
            setNavInactive(ivHome, tvHome)
            startActivity(
                Intent(this, MyPageActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                }
            )
        }
        findViewById<FrameLayout>(R.id.cancer_left)?.setOnClickListener {
            startActivity(Intent(this, CancerActivity::class.java))
        }
        findViewById<FrameLayout>(R.id.diagnosis_right)?.setOnClickListener {
            startActivity(Intent(this, DiagnosisActivity::class.java))
        }

        updateUI()
        syncUserProfileFromServer()
    }

    override fun onResume() {
        super.onResume()
        setNavActive(ivHome, tvHome)
        setNavInactive(ivProfile, tvProfile)
        updateUI()
        syncUserProfileFromServer()
    }

    private fun syncUserProfileFromServer() {
        val sharedPrefs = getSharedPreferences("UserPrefs", MODE_PRIVATE)
        val rawToken = sharedPrefs.getString("accessToken", null)
        if (rawToken.isNullOrBlank()) return

        val authHeader = if (rawToken.startsWith("Bearer ", ignoreCase = true)) {
            rawToken
        } else {
            "Bearer $rawToken"
        }

        RetrofitClient.service.getUserProfile(authHeader)
            .enqueue(object : Callback<UserProfileResponse> {
                override fun onResponse(
                    call: Call<UserProfileResponse>,
                    response: Response<UserProfileResponse>
                ) {
                    if (response.isSuccessful && response.body() != null) {
                        val profile = response.body()!!
                        sharedPrefs.edit().apply {
                            putString("userName", profile.name)
                            putString("userEmail", profile.email)
                            apply()
                        }
                        val tvName = findViewById<TextView>(R.id.text3)
                        val savedEmail = sharedPrefs.getString("userEmail", "") ?: ""
                        val hasRecord = !sharedPrefs.getString("recent_records_list_$savedEmail", null)
                            .isNullOrEmpty()
                        setupWelcomeText(tvName, profile.name, hasRecord)
                    }
                }

                override fun onFailure(call: Call<UserProfileResponse>, t: Throwable) {
                    // 오프라인/일시 오류 시 로컬 캐시 값 유지
                }
            })
    }

    private fun updateUI() {
        val sharedPrefs = getSharedPreferences("UserPrefs", MODE_PRIVATE)
        val userName = sharedPrefs.getString("userName", "사용자") ?: "사용자"
        val savedEmail = sharedPrefs.getString("userEmail", "") ?: ""

        val recentRecordsJson = sharedPrefs.getString("recent_records_list_$savedEmail", null)
        val hasRecord = !recentRecordsJson.isNullOrEmpty()

        val textView = findViewById<TextView>(R.id.text3)
        val warningMessage = findViewById<TextView>(R.id.warning_message)
        val warningExpl = findViewById<TextView>(R.id.warning_explanation)
        val reportImageView = findViewById<ShapeableImageView>(R.id.report_image)

        setupWelcomeText(textView, userName, hasRecord)

        var latestRecord: MyPageActivity.ActualRecordData? = null
        if (hasRecord) {
            try {
                val gson = Gson()
                val type = object : TypeToken<ArrayList<MyPageActivity.ActualRecordData>>() {}.type
                val records: ArrayList<MyPageActivity.ActualRecordData> =
                    gson.fromJson(recentRecordsJson, type)
                if (records.isNotEmpty()) {
                    records.sortByDescending { it.date }
                    latestRecord = records[0]
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        updateDashboardText(warningMessage, warningExpl, hasRecord, latestRecord?.prediction)

        // 이미지 처리: 저장된 최근 진단 사진이 있으면 표시, 없으면 기본 report 리소스 표시
        reportImageView.scaleType = ImageView.ScaleType.CENTER_CROP
        val candidatePhotoPath = sharedPrefs.getString("latest_diagnosis_photo", null)
            ?: latestRecord?.photoPath
        if (hasRecord && !candidatePhotoPath.isNullOrEmpty()) {
            val file = File(candidatePhotoPath)
            if (file.exists()) {
                reportImageView.setImageURI(Uri.fromFile(file))
            } else {
                reportImageView.setImageResource(R.drawable.report)
            }
        } else {
            reportImageView.setImageResource(R.drawable.report)
        }
    }

    private fun setupWelcomeText(textView: TextView, userName: String, hasRecord: Boolean) {
        val fullText = if (hasRecord)
            "${userName}님, 어서오세요! \n가장 최근에 진단하신 내용입니다."
        else
            "${userName}님, 어서오세요! \n첫 진단을 시작해볼까요?"
        val targetWord = if (hasRecord) "최근에 진단하신 내용" else "첫 진단"
        val spannable = SpannableStringBuilder(fullText)
        val start = fullText.indexOf(targetWord)
        if (start != -1) {
            val end = start + targetWord.length
            spannable.setSpan(
                ForegroundColorSpan(Color.parseColor("#0057B8")),
                start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            spannable.setSpan(
                StyleSpan(Typeface.BOLD),
                start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
        textView.text = spannable
    }

    private fun setNavActive(img: ImageView?, txt: TextView?) {
        img?.imageTintList = ColorStateList.valueOf(Color.parseColor("#0057B8"))
        txt?.setTextColor(Color.parseColor("#0057B8"))
    }

    private fun setNavInactive(img: ImageView?, txt: TextView?) {
        img?.imageTintList = ColorStateList.valueOf(Color.parseColor("#B7BBCB"))
        txt?.setTextColor(Color.parseColor("#B7BBCB"))
    }

    private fun updateDashboardText(
        tvMessage: TextView,
        tvExplanation: TextView,
        hasRecord: Boolean,
        diseaseClass: String?
    ) {
        if (hasRecord && diseaseClass != null) {
            val normalizedCode = diseaseClass.uppercase(Locale.ROOT)
            val highlightWord = when (normalizedCode) {
                "MEL" -> "악성흑색종"
                "BCC" -> "기저세포암"
                "SCC" -> "편평세포암"
                "NEV" -> "일반적인 점"
                else -> diseaseClass
            }
            val diseaseDescription = when (normalizedCode) {
                "MEL", "BCC", "SCC" ->
                    "주의가 필요한 증상이 발견되었습니다. 정확한 \n진단을 위해 피부과 전문의 방문을 권장합니다."
                else ->
                    "질환 가능성이 낮은 일반적인 점으로 보입니다. \n변화가 있는지 꾸준히 관찰해 주세요."
            }

            val fullText = "${highlightWord}일 가능성이 있습니다."
            val spannable = SpannableStringBuilder(fullText)
            val startPos = fullText.indexOf(highlightWord)
            if (startPos != -1) {
                val endPos = startPos + highlightWord.length
                spannable.setSpan(
                    ForegroundColorSpan(Color.parseColor("#0057B8")),
                    startPos, endPos, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                spannable.setSpan(
                    StyleSpan(Typeface.BOLD),
                    startPos, endPos, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
            tvMessage.text = spannable
            tvExplanation.text = diseaseDescription
        } else {
            tvMessage.text = "아직 진단 내용이 없습니다."
            tvExplanation.text = "지금 바로 진단을 시작해 보세요!"
        }
    }
}