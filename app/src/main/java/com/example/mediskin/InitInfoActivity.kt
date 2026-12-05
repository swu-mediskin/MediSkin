package com.example.mediskin

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class InitInfoActivity : AppCompatActivity() {
    private var selections = IntArray(5) { 0 }
    private var selectedSkinType: String? = null
    private val activeBlue = Color.parseColor("#0057B8")
    private val defaultGray = Color.parseColor("#979797")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContentView(R.layout.activity_info)
        val mainView = findViewById<View>(R.id.info)
        ViewCompat.setOnApplyWindowInsetsListener(mainView) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )
            insets
        }
        val btnStart = findViewById<Button>(R.id.btnStart)
        val rows = listOf(
            listOf(
                findViewById<TextView>(R.id.choice_yes),
                findViewById<TextView>(R.id.choice_no),
                findViewById<TextView>(R.id.choice_unknown)
            ),
            listOf(
                findViewById<TextView>(R.id.choice_yes_2),
                findViewById<TextView>(R.id.choice_no_2),
                findViewById<TextView>(R.id.choice_unknown_2)
            ),
            listOf(
                findViewById<TextView>(R.id.choice_yes_3),
                findViewById<TextView>(R.id.choice_no_3),
                findViewById<TextView>(R.id.choice_unknown_3)
            ),
            listOf(
                findViewById<TextView>(R.id.choice_yes_4),
                findViewById<TextView>(R.id.choice_no_4),
                findViewById<TextView>(R.id.choice_unknown_4)
            ),
            listOf(
                findViewById<TextView>(R.id.choice_yes_5),
                findViewById<TextView>(R.id.choice_no_5),
                findViewById<TextView>(R.id.choice_unknown_5)
            )
        )
        // 선택 버튼 이벤트
        rows.forEachIndexed { rowIndex, rowViews ->
            rowViews.forEachIndexed { viewIndex, textView ->
                textView.setOnClickListener {
                    selections[rowIndex] = viewIndex + 1
                    updateRowUI(selected = textView, row = rowViews)
                    Log.d("INIT_INFO_DEBUG", "question ${rowIndex + 1} = ${selections[rowIndex]}")
                    checkAllAnswered(btnStart)
                }
            }
        }
        setupSkinTypeSpinner(btnStart)
        findViewById<ImageView>(R.id.arrow_down_2).setOnClickListener {
            findViewById<Spinner>(R.id.category).performClick()
        }
        // 설문 완료 버튼
        btnStart.setOnClickListener {
            if (!isAllQuestionsAnswered()) {
                Toast.makeText(this, "모든 항목을 선택해주세요.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            // 목데이터 로컬 저장
            saveToLocal()
            // 실제 서버 전송 대신 목데이터 완료 처리
            completeMockSetup()
        }
    }
    // 피부 유형 Spinner 설정
    private fun setupSkinTypeSpinner(btnStart: Button) {

        val spinner = findViewById<Spinner>(R.id.category)
        val skinTypes = listOf(
            "피부 유형",
            "투명한 백색",
            "밝은 백색",
            "베이지색",
            "연한 갈색",
            "짙은 갈색"
        )
        val itemHeight = (52 * resources.displayMetrics.density).toInt()

        val adapter = object : ArrayAdapter<String>(
            this,
            android.R.layout.simple_spinner_item,
            skinTypes
        ) {
            override fun isEnabled(position: Int): Boolean = position != 0

            override fun getView(
                position: Int,
                convertView: View?,
                parent: ViewGroup
            ): View {
                val view = super.getView(position, convertView, parent)
                val textView = view.findViewById<TextView>(android.R.id.text1)
                textView.textSize = 16f
                textView.gravity = Gravity.CENTER_VERTICAL
                textView.setPadding(24, 0, 24, 0)
                if (position == 0) {
                    textView.text = "피부 유형"
                    textView.setTextColor(defaultGray)
                } else {
                    textView.setTextColor(Color.BLACK)
                }
                return view
            }
            override fun getDropDownView(
                position: Int,
                convertView: View?,
                parent: ViewGroup
            ): View {
                val textView = TextView(this@InitInfoActivity)
                if (position == 0) {
                    textView.visibility = View.GONE
                    textView.layoutParams = AbsListView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        0
                    )
                    return textView
                }
                textView.layoutParams = AbsListView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    itemHeight
                )
                textView.minHeight = itemHeight
                textView.height = itemHeight
                textView.text = skinTypes[position]
                textView.textSize = 16f
                textView.gravity = Gravity.CENTER_VERTICAL
                textView.setPadding(40, 0, 40, 0)
                textView.setTextColor(Color.BLACK)

                return textView
            }
        }
        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )
        spinner.adapter = adapter
        spinner.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    selectedSkinType = if (position == 0) null else skinTypes[position]
                    Log.d("INIT_INFO_DEBUG", "selectedSkinType = $selectedSkinType")
                    checkAllAnswered(btnStart)
                }
                override fun onNothingSelected(parent: AdapterView<*>?) {
                    selectedSkinType = null
                    checkAllAnswered(btnStart)
                }
            }
    }
    // 선택된 버튼 UI 변경
    private fun updateRowUI(
        selected: TextView,
        row: List<TextView>
    ) {
        row.forEach { view ->
            if (view == selected) {
                view.setTextColor(activeBlue)
                view.setTypeface(null, Typeface.BOLD)
            } else {
                view.setTextColor(defaultGray)
                view.setTypeface(null, Typeface.NORMAL)
            }
        }
    }
    // 모든 항목 선택 여부 확인
    private fun isAllQuestionsAnswered(): Boolean =
        selections.all { it != 0 } && selectedSkinType != null
    // 설문 완료 버튼 활성화
    private fun checkAllAnswered(btn: Button) {
        val isAllSelected = isAllQuestionsAnswered()
        btn.isEnabled = isAllSelected
        btn.backgroundTintList = ColorStateList.valueOf(
            if (isAllSelected) activeBlue
            else Color.parseColor("#D3D3D3")
        )
        btn.setTextColor(
            if (isAllSelected) Color.WHITE else defaultGray
        )
    }
    // 목데이터 설문 정보 로컬 저장
    private fun saveToLocal() {
        val loginPrefs = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        val userEmail = loginPrefs.getString("userEmail", "") ?: ""
        val sharedPref = getSharedPreferences("UserMetadata", Context.MODE_PRIVATE)
        val types = listOf(
            "투명한 백색",
            "밝은 백색",
            "베이지색",
            "연한 갈색",
            "짙은 갈색"
        )
        val fitzpatrick = types.indexOf(selectedSkinType) + 1
        sharedPref.edit().apply {
            // 사용자별 설문 정보 저장
            putInt("smoke_$userEmail", selections[0])
            putInt("drink_$userEmail", selections[1])
            putInt("pesticide_$userEmail", selections[2])
            putInt("skin_cancer_history_$userEmail", selections[3])
            putInt("cancer_history_$userEmail", selections[4])
            putFloat(
                "fitspatrick_$userEmail",
                fitzpatrick.toFloat()
            )
            apply()
        }
        Log.d("INIT_INFO_DEBUG", "목데이터 설문 정보 저장 완료")
        Log.d("INIT_INFO_DEBUG", "userEmail = $userEmail")
    }
    // 실제 서버 전송에 사용하던 값 변환 함수
    // 실제 서버 코드를 보존하기 위해 유지
    private fun selectionToQueryValue(index: Int): String =
        when (selections[index]) {
            1 -> "true"
            2 -> "false"
            else -> "null"
        }
    /*
    =====================================================
    실제 서버 설문 정보 등록 코드
    나중에 실제 서버 연결 시 사용하기 위해 보존
    =====================================================

    private fun sendInfoToServer() {

        val loginPrefs = getSharedPreferences(
            "UserPrefs",
            Context.MODE_PRIVATE
        )

        val realToken =
            "Bearer ${loginPrefs.getString("accessToken", "") ?: ""}"

        val types = listOf(
            "투명한 백색",
            "밝은 백색",
            "베이지색",
            "연한 갈색",
            "짙은 갈색"
        )

        val fitzIndex =
            (types.indexOf(selectedSkinType) + 1).toString()

        val smokeVal = selectionToQueryValue(0)
        val drinkVal = selectionToQueryValue(1)
        val pesticideVal = selectionToQueryValue(2)
        val skinCancerVal = selectionToQueryValue(3)
        val cancerVal = selectionToQueryValue(4)

        Log.d("INIT_INFO_DEBUG", "===================")
        Log.d("INIT_INFO_DEBUG", "smoke = $smokeVal")
        Log.d("INIT_INFO_DEBUG", "drink = $drinkVal")
        Log.d("INIT_INFO_DEBUG", "pesticide = $pesticideVal")
        Log.d("INIT_INFO_DEBUG", "skinCancer = $skinCancerVal")
        Log.d("INIT_INFO_DEBUG", "cancer = $cancerVal")
        Log.d("INIT_INFO_DEBUG", "fitzpatrick = $fitzIndex")
        Log.d("INIT_INFO_DEBUG", "===================")

        Toast.makeText(
            this,
            "설문 정보를 서버에 등록 중입니다...",
            Toast.LENGTH_SHORT
        ).show()

        val queryMap = mutableMapOf(
            "fitspatrick" to fitzIndex
        ).apply {

            if (smokeVal != "null") put("smoke", smokeVal)
            if (drinkVal != "null") put("drink", drinkVal)
            if (pesticideVal != "null") put("pesticide", pesticideVal)
            if (skinCancerVal != "null") put("skin_cancer_history", skinCancerVal)
            if (cancerVal != "null") put("cancer_history", cancerVal)
        }

        RetrofitClient.service.saveBasicMetadata(
            token = realToken,
            options = queryMap
        ).enqueue(object : Callback<SaveBasicMetadataResponse> {

            override fun onResponse(
                call: Call<SaveBasicMetadataResponse>,
                response: Response<SaveBasicMetadataResponse>
            ) {

                Log.d(
                    "INIT_INFO_DEBUG",
                    "response code = ${response.code()}"
                )

                if (response.isSuccessful) {

                    val userEmail =
                        loginPrefs.getString("userEmail", "") ?: ""

                    loginPrefs.edit()
                        .putBoolean("isFirstConfigDone_$userEmail", true)
                        .apply()

                    Toast.makeText(
                        this@InitInfoActivity,
                        "초기 설정이 완료되었습니다.",
                        Toast.LENGTH_SHORT
                    ).show()

                    startActivity(
                        Intent(
                            this@InitInfoActivity,
                            MainActivity::class.java
                        ).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                                    Intent.FLAG_ACTIVITY_CLEAR_TASK
                        }
                    )

                    finish()

                } else {

                    Log.e(
                        "INIT_INFO_DEBUG",
                        "server error = ${response.errorBody()?.string()}"
                    )

                    Toast.makeText(
                        this@InitInfoActivity,
                        "오류: ${response.code()}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            override fun onFailure(
                call: Call<SaveBasicMetadataResponse>,
                t: Throwable
            ) {

                Log.e(
                    "INIT_INFO_DEBUG",
                    "network fail = ${t.message}"
                )

                Toast.makeText(
                    this@InitInfoActivity,
                    "서버 연결 실패",
                    Toast.LENGTH_SHORT
                ).show()
            }
        })
    }
    */
    // 목데이터 초기 설문 완료 처리
    private fun completeMockSetup() {
        val loginPrefs = getSharedPreferences(
            "UserPrefs",
            Context.MODE_PRIVATE
        )
        val userEmail = loginPrefs.getString("userEmail", "") ?: ""
        // 초기 설문 완료 상태 저장
        loginPrefs.edit().apply {
            putBoolean("isFirstConfigDone_$userEmail", true)
            apply()
        }
        Toast.makeText(this, "초기 설정이 완료되었습니다.", Toast.LENGTH_SHORT).show()
        // 메인 화면으로 이동
        startActivity(
            Intent(this@InitInfoActivity, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
        )
        finish()
    }
}
