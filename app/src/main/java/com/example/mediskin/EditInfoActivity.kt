package com.example.mediskin

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AbsListView
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.mediskin.databinding.ActivityEditInfoBinding
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class EditInfoActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEditInfoBinding
    // private lateinit var apiService: ApiService
    // 기존 설문 원본값
    private var orgSmoke = ""
    private var orgDrink = ""
    private var orgPesticide = ""
    private var orgSkinCancer = ""
    private var orgOtherCancer = ""
    private var orgSkinType = ""

    // 현재 선택값
    private var currentSmoke = ""
    private var currentDrink = ""
    private var currentPesticide = ""
    private var currentSkinCancer = ""
    private var currentOtherCancer = ""
    private var currentSkinType = ""

    companion object {
        const val OPT_YES = "예"
        const val OPT_NO = "아니요"
        const val OPT_UNKNOWN = "알 수 없음"
    }

    private val activeBlue = Color.parseColor("#0057B8")
    private val defaultGray = Color.parseColor("#979797")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityEditInfoBinding.inflate(layoutInflater)
        setContentView(binding.root)

        enableEdgeToEdge()

        binding.ivProfile.setColorFilter(Color.parseColor("#0057B8"))
        binding.tvProfile.setTextColor(Color.parseColor("#0057B8"))

        ViewCompat.setOnApplyWindowInsetsListener(binding.editInfo) { v, insets ->
            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )
            v.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )
            insets
        }
        // 실제 서버 연결 코드 (목데이터 사용 중 비활성화)
        // apiService = RetrofitClient.service
        binding.outlineChe.setOnClickListener {
            finish()
        }
        // 피부 유형 Spinner 설정 setupSkinTypeSpinner()
        setupSkinTypeSpinner()
        // 실제 서버 조회 대신 로컬 목데이터 불러오기
        loadMockData()
    }
    private fun loadMockData() {
        val loginPrefs = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        val userEmail = loginPrefs.getString("userEmail", "") ?: ""
        val sharedPref = getSharedPreferences("UserMetadata", Context.MODE_PRIVATE)
        // InitInfoActivity에서 저장한 값 불러오기
        val smoke = sharedPref.getInt("smoke_$userEmail", 3)
        val drink = sharedPref.getInt("drink_$userEmail", 3)
        val pesticide = sharedPref.getInt("pesticide_$userEmail", 3)
        val skinCancer = sharedPref.getInt("skin_cancer_history_$userEmail", 3)
        val otherCancer = sharedPref.getInt("cancer_history_$userEmail", 3)

        val fitspatrick = sharedPref.getFloat(
            "fitspatrick_$userEmail",
            3f
        ).toInt()

        // 숫자값을 화면에 표시할 문자열로 변환
        orgSmoke = numberToOpt(smoke)
        orgDrink = numberToOpt(drink)
        orgPesticide = numberToOpt(pesticide)
        orgSkinCancer = numberToOpt(skinCancer)
        orgOtherCancer = numberToOpt(otherCancer)

        orgSkinType = when (fitspatrick) {
            1 -> "투명한 백색"
            2 -> "밝은 백색"
            3 -> "베이지색"
            4 -> "연한 갈색"
            5 -> "짙은 갈색"
            else -> "베이지색"
        }
        // 현재 선택값에도 기존값 대입
        currentSmoke = orgSmoke
        currentDrink = orgDrink
        currentPesticide = orgPesticide
        currentSkinCancer = orgSkinCancer
        currentOtherCancer = orgOtherCancer
        currentSkinType = orgSkinType

        Log.d("EDIT_INFO_DEBUG", "목데이터 불러오기 완료")
        Log.d("EDIT_INFO_DEBUG", "userEmail = $userEmail")
        Log.d("EDIT_INFO_DEBUG", "smoke = $orgSmoke")
        Log.d("EDIT_INFO_DEBUG", "drink = $orgDrink")
        Log.d("EDIT_INFO_DEBUG", "pesticide = $orgPesticide")
        Log.d("EDIT_INFO_DEBUG", "skinCancer = $orgSkinCancer")
        Log.d("EDIT_INFO_DEBUG", "otherCancer = $orgOtherCancer")
        Log.d("EDIT_INFO_DEBUG", "skinType = $orgSkinType")

        // 기존 설문 선택 상태를 화면에 표시
        loadExistingData()
        // 버튼 클릭 이벤트 설정
        setupClickListeners()
        // 저장 버튼 활성화
        enableSaveButton()
    }
    // 숫자값을 선택 문자열로 변환
    private fun numberToOpt(value: Int): String = when (value) {
        1 -> OPT_YES
        2 -> OPT_NO
        else -> OPT_UNKNOWN
    }
    // 선택 문자열을 숫자값으로 변환
    private fun optToNumber(option: String): Int = when (option) {
        OPT_YES -> 1
        OPT_NO -> 2
        else -> 3
    }
    /*
    private fun fetchExistingDataFromServer() {

        val sharedPref = getSharedPreferences(
            "UserPrefs",
            Context.MODE_PRIVATE
        )

        val token = sharedPref.getString("accessToken", "") ?: ""

        apiService.getBasicMetadata("Bearer $token")
            .enqueue(object : Callback<GetBasicMetadataResponse> {

                override fun onResponse(
                    call: Call<GetBasicMetadataResponse>,
                    response: Response<GetBasicMetadataResponse>
                ) {

                    if (response.isSuccessful && response.body() != null) {

                        val data = response.body()!!

                        orgSmoke = boolToOpt(data.smoke)
                        orgDrink = boolToOpt(data.drink)
                        orgPesticide = boolToOpt(data.pesticide)
                        orgSkinCancer = boolToOpt(data.skinCancerHistory)
                        orgOtherCancer = boolToOpt(data.cancerHistory)

                        orgSkinType = when (data.fitspatrick.toInt()) {
                            1 -> "투명한 백색"
                            2 -> "밝은 백색"
                            3 -> "베이지색"
                            4 -> "연한 갈색"
                            5 -> "짙은 갈색"
                            else -> "베이지색"
                        }

                        currentSmoke = orgSmoke
                        currentDrink = orgDrink
                        currentPesticide = orgPesticide
                        currentSkinCancer = orgSkinCancer
                        currentOtherCancer = orgOtherCancer
                        currentSkinType = orgSkinType

                        loadExistingData()
                        setupClickListeners()
                        enableSaveButton()

                    } else {

                        Toast.makeText(
                            this@EditInfoActivity,
                            "기존 설문 정보를 가져오지 못했습니다.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                override fun onFailure(
                    call: Call<GetBasicMetadataResponse>,
                    t: Throwable
                ) {

                    Toast.makeText(
                        this@EditInfoActivity,
                        "네트워크 오류",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            })
    }
    */
    // 서버 응답 Boolean을 선택 문자열로 변환하는 함수
    // 실제 서버 코드 보존용
    private fun boolToOpt(value: Boolean?): String = when (value) {
        true -> OPT_YES
        false -> OPT_NO
        null -> OPT_UNKNOWN
    }
    private fun loadExistingData() {
        applyRowState(
            binding.choiceYes,
            binding.choiceNo,
            binding.choiceUnknown,
            currentSmoke,
            isInitial = true
        )
        applyRowState(
            binding.choiceYes2,
            binding.choiceNo2,
            binding.choiceUnknown2,
            currentDrink,
            isInitial = true
        )
        applyRowState(
            binding.choiceYes3,
            binding.choiceNo3,
            binding.choiceUnknown3,
            currentPesticide,
            isInitial = true
        )
        applyRowState(
            binding.choiceYes4,
            binding.choiceNo4,
            binding.choiceUnknown4,
            currentSkinCancer,
            isInitial = true
        )
        applyRowState(
            binding.choiceYes5,
            binding.choiceNo5,
            binding.choiceUnknown5,
            currentOtherCancer,
            isInitial = true
        )
        // 저장되어 있던 피부 유형 선택
        val adapter = binding.category.adapter as? ArrayAdapter<String>
        if (adapter != null) {
            val position = adapter.getPosition(currentSkinType)
            if (position >= 0) {
                binding.category.setSelection(position)
            }
        }
    }
    private fun setupClickListeners() {

        binding.choiceYes.setOnClickListener {
            onRowSelected(
                1, OPT_YES,
                binding.choiceYes,
                binding.choiceNo,
                binding.choiceUnknown
            )
        }
        binding.choiceNo.setOnClickListener {
            onRowSelected(
                1, OPT_NO,
                binding.choiceYes,
                binding.choiceNo,
                binding.choiceUnknown
            )
        }
        binding.choiceUnknown.setOnClickListener {
            onRowSelected(
                1, OPT_UNKNOWN,
                binding.choiceYes,
                binding.choiceNo,
                binding.choiceUnknown
            )
        }
        binding.choiceYes2.setOnClickListener {
            onRowSelected(
                2, OPT_YES,
                binding.choiceYes2,
                binding.choiceNo2,
                binding.choiceUnknown2
            )
        }
        binding.choiceNo2.setOnClickListener {
            onRowSelected(
                2, OPT_NO,
                binding.choiceYes2,
                binding.choiceNo2,
                binding.choiceUnknown2
            )
        }
        binding.choiceUnknown2.setOnClickListener {
            onRowSelected(
                2, OPT_UNKNOWN,
                binding.choiceYes2,
                binding.choiceNo2,
                binding.choiceUnknown2
            )
        }
        binding.choiceYes3.setOnClickListener {
            onRowSelected(
                3, OPT_YES,
                binding.choiceYes3,
                binding.choiceNo3,
                binding.choiceUnknown3
            )
        }
        binding.choiceNo3.setOnClickListener {
            onRowSelected(
                3, OPT_NO,
                binding.choiceYes3,
                binding.choiceNo3,
                binding.choiceUnknown3
            )
        }
        binding.choiceUnknown3.setOnClickListener {
            onRowSelected(
                3, OPT_UNKNOWN,
                binding.choiceYes3,
                binding.choiceNo3,
                binding.choiceUnknown3
            )
        }
        binding.choiceYes4.setOnClickListener {
            onRowSelected(
                4, OPT_YES,
                binding.choiceYes4,
                binding.choiceNo4,
                binding.choiceUnknown4
            )
        }
        binding.choiceNo4.setOnClickListener {
            onRowSelected(
                4, OPT_NO,
                binding.choiceYes4,
                binding.choiceNo4,
                binding.choiceUnknown4
            )
        }
        binding.choiceUnknown4.setOnClickListener {
            onRowSelected(
                4, OPT_UNKNOWN,
                binding.choiceYes4,
                binding.choiceNo4,
                binding.choiceUnknown4
            )
        }
        binding.choiceYes5.setOnClickListener {
            onRowSelected(
                5, OPT_YES,
                binding.choiceYes5,
                binding.choiceNo5,
                binding.choiceUnknown5
            )
        }
        binding.choiceNo5.setOnClickListener {
            onRowSelected(
                5, OPT_NO,
                binding.choiceYes5,
                binding.choiceNo5,
                binding.choiceUnknown5
            )
        }
        binding.choiceUnknown5.setOnClickListener {
            onRowSelected(
                5, OPT_UNKNOWN,
                binding.choiceYes5,
                binding.choiceNo5,
                binding.choiceUnknown5
            )
        }
        // 실제 서버 저장 대신 목데이터 저장
        binding.btnStart.setOnClickListener {
            // 실제 서버 저장 코드
            // sendUpdatedDataToServer()
            saveMockData()
        }
    }
    // 선택한 항목에 따라 현재값 변경
    private fun onRowSelected(
        group: Int,
        option: String,
        yes: TextView,
        no: TextView,
        unknown: TextView
    ) {
        when (group) {
            1 -> currentSmoke = option
            2 -> currentDrink = option
            3 -> currentPesticide = option
            4 -> currentSkinCancer = option
            5 -> currentOtherCancer = option
        }
        applyRowState(
            yes,
            no,
            unknown,
            option,
            isInitial = false
        )
    }
    // 선택 상태에 따른 글자 색상 및 굵기 변경
    private fun applyRowState(
        yes: TextView,
        no: TextView,
        unknown: TextView,
        selectedOption: String,
        isInitial: Boolean
    ) {
        val selectedColor = if (isInitial) Color.BLACK else activeBlue

        if (selectedOption == OPT_YES) {
            yes.setTypeface(null, Typeface.BOLD)
            yes.setTextColor(selectedColor)
        } else {
            yes.setTypeface(null, Typeface.NORMAL)
            yes.setTextColor(defaultGray)
        }
        if (selectedOption == OPT_NO) {
            no.setTypeface(null, Typeface.BOLD)
            no.setTextColor(selectedColor)
        } else {
            no.setTypeface(null, Typeface.NORMAL)
            no.setTextColor(defaultGray)
        }
        if (selectedOption == OPT_UNKNOWN) {
            unknown.setTypeface(null, Typeface.BOLD)
            unknown.setTextColor(selectedColor)
        } else {
            unknown.setTypeface(null, Typeface.NORMAL)
            unknown.setTextColor(defaultGray)
        }
    }
    private fun setupSkinTypeSpinner() {
        val skinTypes = listOf(
            "투명한 백색",
            "밝은 백색",
            "베이지색",
            "연한 갈색",
            "짙은 갈색"
        )
        val itemHeightPx = (52 * resources.displayMetrics.density).toInt()
        val horizontalPaddingPx = (16 * resources.displayMetrics.density).toInt()
        val adapter = object : ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, skinTypes
        ) {
            override fun getDropDownView(
                position: Int,
                convertView: View?,
                parent: ViewGroup
            ): View {
                val inflater = LayoutInflater.from(parent.context)
                val v = inflater.inflate(
                    android.R.layout.simple_spinner_dropdown_item,
                    parent,
                    false
                )
                val tv = v.findViewById<TextView>(android.R.id.text1)

                tv.text = skinTypes[position]
                tv.height = itemHeightPx
                tv.minHeight = itemHeightPx
                tv.setPadding(
                    horizontalPaddingPx,
                    0,
                    horizontalPaddingPx,
                    0
                )
                tv.gravity = android.view.Gravity.CENTER_VERTICAL
                tv.setTextColor(Color.BLACK)
                tv.textSize = 16f
                v.layoutParams = AbsListView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    itemHeightPx
                )
                return v
            }
        }
        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )
        binding.category.adapter = adapter
        binding.category.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    currentSkinType = skinTypes[position]
                    val selectedTv = parent?.getChildAt(0) as? TextView
                    selectedTv?.setTypeface(null, Typeface.BOLD)
                    selectedTv?.setTextColor(
                        if (currentSkinType == orgSkinType) {
                            Color.BLACK
                        } else {
                            activeBlue
                        }
                    )
                }
                override fun onNothingSelected(parent: AdapterView<*>?) {}
            }
    }
    private fun enableSaveButton() {
        binding.btnStart.isEnabled = true
        binding.btnStart.backgroundTintList =
            ColorStateList.valueOf(activeBlue)
        binding.btnStart.setTextColor(Color.WHITE)
    }
    private fun optToQueryValue(option: String): String = when (option) {
        OPT_YES -> "true"
        OPT_NO -> "false"
        else -> "null"
    }
    private fun saveMockData() {
        val loginPrefs = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        val userEmail = loginPrefs.getString("userEmail", "") ?: ""
        val sharedPref = getSharedPreferences("UserMetadata", Context.MODE_PRIVATE)
        val fitspatrick = when (currentSkinType) {
            "투명한 백색" -> 1
            "밝은 백색" -> 2
            "베이지색" -> 3
            "연한 갈색" -> 4
            "짙은 갈색" -> 5
            else -> 3
        }
        // InitInfoActivity와 동일한 키에 수정값 덮어쓰기
        sharedPref.edit().apply {
            putInt("smoke_$userEmail", optToNumber(currentSmoke))
            putInt("drink_$userEmail", optToNumber(currentDrink))
            putInt("pesticide_$userEmail", optToNumber(currentPesticide))
            putInt("skin_cancer_history_$userEmail", optToNumber(currentSkinCancer))
            putInt("cancer_history_$userEmail", optToNumber(currentOtherCancer))
            putFloat("fitspatrick_$userEmail", fitspatrick.toFloat())
            apply()
        }
        Log.d("EDIT_INFO_DEBUG", "목데이터 수정 저장 완료")
        Log.d("EDIT_INFO_DEBUG", "userEmail = $userEmail")
        Log.d("EDIT_INFO_DEBUG", "smoke = $currentSmoke")
        Log.d("EDIT_INFO_DEBUG", "drink = $currentDrink")
        Log.d("EDIT_INFO_DEBUG", "pesticide = $currentPesticide")
        Log.d("EDIT_INFO_DEBUG", "skinCancer = $currentSkinCancer")
        Log.d("EDIT_INFO_DEBUG", "otherCancer = $currentOtherCancer")
        Log.d("EDIT_INFO_DEBUG", "skinType = $currentSkinType")

        Toast.makeText(this, "설문 정보가 수정되었습니다.", Toast.LENGTH_SHORT).show()
        finish()
    }
    /*
    private fun sendUpdatedDataToServer() {

        val apiFitzpatrick: String = when (currentSkinType) {
            "투명한 백색" -> "1"
            "밝은 백색" -> "2"
            "베이지색" -> "3"
            "연한 갈색" -> "4"
            "짙은 갈색" -> "5"
            else -> "3"
        }
        val token = "Bearer " + (
            getSharedPreferences(
                "UserPrefs",
                Context.MODE_PRIVATE
            ).getString("accessToken", "") ?: ""
        )
        val smokeQ = optToQueryValue(currentSmoke)
        val drinkQ = optToQueryValue(currentDrink)
        val pesticideQ = optToQueryValue(currentPesticide)
        val skinCancerQ = optToQueryValue(currentSkinCancer)
        val cancerQ = optToQueryValue(currentOtherCancer)
        android.util.Log.d(
            "EDIT_INFO_DEBUG",
            "currentSmoke = $currentSmoke → $smokeQ"
        )
        android.util.Log.d(
            "EDIT_INFO_DEBUG",
            "currentDrink = $currentDrink → $drinkQ"
        )
        android.util.Log.d(
            "EDIT_INFO_DEBUG",
            "currentPesticide = $currentPesticide → $pesticideQ"
        )
        android.util.Log.d(
            "EDIT_INFO_DEBUG",
            "currentSkinCancer = $currentSkinCancer → $skinCancerQ"
        )
        android.util.Log.d(
            "EDIT_INFO_DEBUG",
            "currentOtherCancer = $currentOtherCancer → $cancerQ"
        )
        android.util.Log.d(
            "EDIT_INFO_DEBUG",
            "fitspatrick = $apiFitzpatrick"
        )
        val queryMap = mutableMapOf(
            "fitspatrick" to apiFitzpatrick
        ).apply {
            put("smoke", optToQueryValue(currentSmoke))
            put("drink", optToQueryValue(currentDrink))
            put("pesticide", optToQueryValue(currentPesticide))
            put("skin_cancer_history", optToQueryValue(currentSkinCancer))
            put("cancer_history", optToQueryValue(currentOtherCancer))
        }
        android.util.Log.d(
            "EDIT_INFO_DEBUG",
            "Final queryMap = $queryMap"
        )
        apiService.updateBasicMetadata(
            token = token,
            options = queryMap
        ).enqueue(object : Callback<UpdateBasicMetadataResponse> {
            override fun onResponse(
                call: Call<UpdateBasicMetadataResponse>,
                response: Response<UpdateBasicMetadataResponse>
            ) {
                if (response.isSuccessful) {
                    Toast.makeText(
                        this@EditInfoActivity,
                        "수정 완료",
                        Toast.LENGTH_SHORT
                    ).show()
                    finish()
                } else {
                    Toast.makeText(
                        this@EditInfoActivity,
                        "수정 실패. 다시 시도해 주세요.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            override fun onFailure(
                call: Call<UpdateBasicMetadataResponse>,
                t: Throwable
            ) {
                Toast.makeText(
                    this@EditInfoActivity,
                    "서버 연결에 실패했습니다.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        })
    }
    */
}
