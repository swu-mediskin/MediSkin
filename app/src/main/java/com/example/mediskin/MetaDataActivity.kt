package com.example.mediskin

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import android.widget.ProgressBar
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import kotlinx.coroutines.selects.SelectClause2

class MetaDataActivity : AppCompatActivity() {
    //선택 상태 저장 (0: 미선택, 1:예, 2: 아니요)
    private var selectedOption = 0
    //디자인 가이드에 맞춘 색상값들을 미리 선언
    private val activeBlue = Color.parseColor("#0057B8") // 클릭 시 버튼 배경색
    private val activeWhite = Color.parseColor("#FFFFFF") // 클릭 시 글자색
    private val defaultGray = Color.parseColor("#979797") // 평소 글자색
    private val defaultBg = Color.parseColor("#F5F5F5") // 평소 배경색

    // 질문 리스트
    private val questions = listOf(
        "최근에 이 점의 크기가 \n눈에 띄게 커졌나요?",
        "환부 주변에 통증이나 \n욱식거림이 느껴지나요?",
        "최근 들어 \n모양이 변했나요?",
        "환부에서 피가 나거나 \n 진물이 나나요?",
        "해당 부위가 자꾸 가렵거나 \n따끔거릴 때가 있나요?",
        "지름이 6mm 이상인가요?"
    )
    private var currentIdx = 0 // 현재 질문 번호 (0부터 시작)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_metadata) //XML 레이아웃을 화면에 연결

        // XML의 뷰들을 코틀린 변수로 가져옴.
        val chYes = findViewById<FrameLayout>(R.id.ch_yes) // '예' 버튼 틀
        val chNo = findViewById<FrameLayout>(R.id.ch_no) // '아니요' 버튼 틀
        val chUnknown = findViewById<FrameLayout>(R.id.ch_unknown) // '알 수 없음' 버튼 틀
        val btnNext = findViewById<AppCompatButton>(R.id.btnNext) //'다음 단계' 버튼 틀

        // 각 버튼 내부의 텍스트뷰를 가져온다(글자색 변경용)
        // getChildAt(0)은 첫 번째 자식인 ImageView, (1)은 두 번째인 TextView
        val imgYes = chYes.getChildAt(0) as ImageView
        val tvYes = chYes.getChildAt(1) as TextView
        val imgNo = chNo.getChildAt(0) as ImageView
        val tvNo = chNo.getChildAt(1) as TextView
        val imgUnknown = chUnknown.getChildAt(0) as ImageView
        val tvUnknown = chUnknown.getChildAt(1) as TextView

        // '예' 버튼 클릭 시 실행될 로직
        chYes.setOnClickListener {
            selectedOption = 1
            // '예'를 파란배경/흰글씨로 만들고, '아니요'는 원래대로 되돌린다.
            updateSelectionUI(imgYes, tvYes, imgNo, tvNo, imgUnknown, tvUnknown,btnNext)
        }
        // '아니요' 버튼 클릭 시 로직
        chNo.setOnClickListener {
            selectedOption = 2
            // '아니요'를 파란배경/흰글씨로 만들고, '예'는 원래대로 되돌린다.
            updateSelectionUI(imgNo, tvNo, imgYes, tvYes, imgUnknown, tvUnknown,btnNext)
        }
        // '알 수 없음' 버튼 클릭 시 로직
        chUnknown.setOnClickListener {
            selectedOption = 3
            // '알 수 없음'을 파란배경/흰글씨로 만들고, '예, 아니요'는 원래대로 되돌린다.
            updateSelectionUI(imgUnknown, tvUnknown, imgYes, tvYes, imgNo, tvNo, btnNext)
        }
        // '다음 단계' 버튼 클릭 시
        btnNext.setOnClickListener {
            if (selectedOption != 0) {
                // 1. 다음 질문으로 인덱스 증가
                currentIdx++
                // 2. 질문 텍스트 교체
                val tvQuestion = findViewById<TextView>(R.id.ask_text)
                tvQuestion.text = questions[currentIdx]
                // 3. Progress Bar 업데이트
                val progressBar = findViewById<ProgressBar>(R.id.progressBar)
                progressBar.progress = currentIdx + 1 // 1번 질문일 때 1번 칸...
                // 4. UI 초기화 (다음 질문을 위해 버튼 선택 해제)
                resetSelectionUI(imgYes, tvYes, imgNo, tvNo, imgUnknown, tvUnknown, btnNext)
                selectedOption = 0
            } else {
                // 7번째 질문까지 다 끝났을 때 ReportActivity 화면으로 이동
                val intent = Intent(this, ReportActivity::class.java)
                startActivity(intent)
            }
        }
    }

    private fun resetSelectionUI(
        img1: ImageView,
        tv1: TextView,
        img2: ImageView,
        tv2: TextView,
        img3: ImageView,
        tv3: TextView,
        nextBtn: AppCompatButton
    ) {
        // 모든 선택 버튼을 회색으로 초기화
        val defaultBg = Color.parseColor("#F5F5F5")
        val defaultGray = Color.parseColor("#979797")

        val imgs = listOf(img1, img2, img3)
        val tvs = listOf(tv1, tv2, tv3)

        for (i in 0..2) {
            imgs[i].backgroundTintList = ColorStateList.valueOf(defaultBg)
            tvs[i].setTextColor(defaultGray)
        }
        // 다음 단계 버튼도 다시 비활성화 (새 질문에 답하기 전까지)
        nextBtn.isEnabled = false
        nextBtn.backgroundTintList = ColorStateList.valueOf(Color.parseColor("E0E0E0"))
        nextBtn.setTextColor(defaultGray)
    }
    private fun updateSelectionUI (
        selectedImg: ImageView,
        selectedTv: TextView,
        unselectedImg1: ImageView, // 나머지 1번 이미지
        unselectedTv1: TextView, // 나머지 1번 텍스트
        unselectedImg2: ImageView, // 나머지 2번 이미지
        unselectedTv2: TextView, // 나머지 2번 텍스트
        nextBtn: AppCompatButton)
    {
        // [선택된 버튼 처리]
        // 배경을 파란색으로, 글자를 흰색으로 바꿉니다.
        selectedImg.backgroundTintList = ColorStateList.valueOf(activeBlue)
        selectedTv.setTextColor(activeWhite)
        // [선택되지 않은 버튼 처리]
        // 나머지 버튼 1번 초기화
        unselectedImg1.backgroundTintList = ColorStateList.valueOf(defaultBg)
        unselectedTv1.setTextColor(defaultGray)
        // 나머지 버튼 2번 초기화
        unselectedImg2.backgroundTintList = ColorStateList.valueOf(defaultBg)
        unselectedTv2.setTextColor(defaultGray)
        // 다음 단계 버튼 활성화(activeBlue 변수는 클래스 상단에 선언된 것을 사용)
        val activeBlue = 0
        nextBtn.backgroundTintList = ColorStateList.valueOf(activeBlue)
        nextBtn.setTextColor(activeWhite)
    }

}