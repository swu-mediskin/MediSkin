package com.example.mediskin

import android.content.Intent
import android.graphics.Color
import android.content.res.ColorStateList
import android.media.Image
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import android.widget.LinearLayout
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.style.ForegroundColorSpan
import org.w3c.dom.Text

class MainActivity : AppCompatActivity() {

    //선택 상태 저장
    private var selectedOption = 0
    //디자인 가이드에 맞춘 색상값들을 미리 선언
    private val activeBlue = Color.parseColor("#0057B8") // 클릭 시 배경색
    private val defaultBg = Color.parseColor("#B7BBCB") // 평소 배경색


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // 로그인 성공 후에는 메인화면을 띄워야 하므로 activity_main.xml 사용
        setContentView(R.layout.activity_main)

        // 상단 상태바 겹침 방지
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // 저장된 사용자 이름 불러오기
        val sharedPrefs = getSharedPreferences("UserPrefs", MODE_PRIVATE)
        val userName = sharedPrefs.getString("userName", "사용자") ?: "사용자"

        // 환영 문구 및 Spannable 적용 (기록 유무에 따라 문구 변경)
        val textView = findViewById<TextView>(R.id.text3)

        // TODO: 실제 진단 기록 리스트가 있다면 list.isNotEmpty() 등으로 판단
        val hasRecord = false // 임시 기록 없음(false) 처리

        setupWelcomeText(textView, userName, hasRecord)

        val ivHome = findViewById<ImageView>(R.id.iv_home)
        val tvHome = findViewById<TextView>(R.id.tv_home)
        val ivPaper = findViewById<ImageView>(R.id.iv_paper)
        val tvPaper = findViewById<TextView>(R.id.tv_paper)
        val ivProfile = findViewById<ImageView>(R.id.iv_profile)
        val tvProfile = findViewById<TextView>(R.id.tv_profile)

        // 로그인 후 진입 시 '홈' 버튼 초기 활성화 상태로 만들기
        setNavActive(ivHome, tvHome) // 홈은 파란색
        setNavInactive(ivPaper, tvPaper) // 진단은 회색
        setNavInactive(ivProfile, tvProfile) // 정보는 회색

        val navPaper = findViewById<LinearLayout>(R.id.nav_paper)
        val navProfile= findViewById<LinearLayout>(R.id.nav_profile)

        navPaper.setOnClickListener {
            val intent = Intent(this, MetaDataActivity::class.java)
            startActivity(intent)
        }
        // '정보' 버튼 클릭 시 MyPage 화면으로 이동
        navProfile.setOnClickListener {
            val intent = Intent(this, MyPageActivity::class.java)
            startActivity(intent)
        }

        val LearnCancer = findViewById<LinearLayout>(R.id.cancer_left)
        val StartDiagnosis = findViewById<LinearLayout>(R.id.diagnosis_right)

        // 추후에 피부암 알아보기 페이지 구현 후 class 수정 예정
        LearnCancer.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
        }

        // '진단하러 가기' 버튼 클릭 시 카메라 화면으로 이동
        StartDiagnosis.setOnClickListener {
            val intent = Intent(this, CameraActivity::class.java)
            startActivity(intent)
        }
    }


    private fun setupWelcomeText(textView: TextView, name: String, hasRecord:Boolean) {
        val fullText = if (hasRecord) {
            "${name}님, 어서오세요! \n가장 최근에 진단하신 내용입니다."
        }  else {
            "${name}님, 어서오세요! \n첫 진단을 시작해볼까요?"
        }
        val spannable = SpannableStringBuilder(fullText)

        // 기록이 있으면 "최근에 진단하신 내용"을, 기록이 없으면 "첫 진단"을 타겟으로 잡음.
        val targetWord = if (hasRecord) "최근에 진단하신 내용" else "첫 진단"
        // 문장에서 해당 단어의 시작 위치(Index)를 찾음
        val start = fullText.indexOf(targetWord)

        if (start != -1) {
            val end = start + targetWord.length
            // 찾은 위치에 파란색 적용
            spannable.setSpan(
                android.text.style.ForegroundColorSpan(Color.parseColor("#0057B8")),
                start, end, android.text.Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            // 굵게 만들기
            spannable.setSpan(
                android.text.style.StyleSpan(android.graphics.Typeface.BOLD),
                start, end, android.text.Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
        // 최종 결과물을 TextView에 반영
        textView.text = spannable
    }
        // 활성화 스타일 적용 함수
        private fun setNavActive(img: ImageView, txt: TextView) {
            img.imageTintList = ColorStateList.valueOf(Color.parseColor("#0057B8"))
            txt.setTextColor(Color.parseColor("#0057B8"))
        }
        // 비활성화 스타일 적용 함수
        private fun setNavInactive(img: ImageView, txt: TextView) {
            img.imageTintList = ColorStateList.valueOf(Color.parseColor("#B7BBCB"))
            txt.setTextColor(Color.parseColor("#B7BBCB"))
        }
}
