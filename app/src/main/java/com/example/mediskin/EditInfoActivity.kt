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
    private lateinit var apiService: ApiService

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

        apiService = RetrofitClient.service

        binding.outlineChe.setOnClickListener {
            finish()
        }

        setupSkinTypeSpinner()
        setupClickListeners()
        fetchExistingDataFromServer()
    }

    private fun getBearerToken(): String? {
        val sharedPref = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        val rawToken = sharedPref.getString("accessToken", "") ?: ""
        if (rawToken.isBlank()) return null
        return if (rawToken.startsWith("Bearer ", ignoreCase = true)) {
            rawToken
        } else {
            "Bearer $rawToken"
        }
    }

    // 실제 서버에서 기존 설문 정보 조회 (GET /user/metadata/basic)
    private fun fetchExistingDataFromServer() {
        val authHeader = getBearerToken()
        if (authHeader == null) {
            Toast.makeText(this, "로그인 정보가 없습니다. 다시 로그인해 주세요.", Toast.LENGTH_SHORT).show()
            return
        }

        apiService.getBasicMetadata(authHeader)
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

                        val fitzValue = data.fitspatrick?.toDoubleOrNull()?.toInt() ?: 3
                        orgSkinType = when (fitzValue) {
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
                        enableSaveButton()
                    } else {
                        Toast.makeText(
                            this@EditInfoActivity,
                            "기존 설문 정보를 가져오지 못했습니다. (코드: ${response.code()})",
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
                        "네트워크 오류: ${t.localizedMessage}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            })
    }

    // 서버 응답 Boolean을 선택 문자열로 변환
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

        binding.btnStart.setOnClickListener {
            sendUpdatedDataToServer()
        }
    }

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
        val adapter = object : ArrayAdapter<String>(
            this,
            android.R.layout.simple_spinner_item,
            skinTypes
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

    // 실제 서버에 수정된 설문 정보 전송 (PATCH /user/metadata/basic)
    private fun sendUpdatedDataToServer() {
        val authHeader = getBearerToken()
        if (authHeader == null) {
            Toast.makeText(this, "로그인 정보가 없습니다. 다시 로그인해 주세요.", Toast.LENGTH_SHORT).show()
            return
        }

        val apiFitzpatrick: String = when (currentSkinType) {
            "투명한 백색" -> "1"
            "밝은 백색" -> "2"
            "베이지색" -> "3"
            "연한 갈색" -> "4"
            "짙은 갈색" -> "5"
            else -> "3"
        }

        val smokeQ = optToQueryValue(currentSmoke)
        val drinkQ = optToQueryValue(currentDrink)
        val pesticideQ = optToQueryValue(currentPesticide)
        val skinCancerQ = optToQueryValue(currentSkinCancer)
        val cancerQ = optToQueryValue(currentOtherCancer)

        val queryMap = mutableMapOf(
            "fitspatrick" to apiFitzpatrick
        ).apply {
            if (smokeQ != "null") put("smoke", smokeQ)
            if (drinkQ != "null") put("drink", drinkQ)
            if (pesticideQ != "null") put("pesticide", pesticideQ)
            if (skinCancerQ != "null") put("skin_cancer_history", skinCancerQ)
            if (cancerQ != "null") put("cancer_history", cancerQ)
        }

        Log.d("EDIT_INFO_DEBUG", "Final queryMap = $queryMap")
        binding.btnStart.isEnabled = false

        apiService.updateBasicMetadata(
            token = authHeader,
            options = queryMap
        ).enqueue(object : Callback<UpdateBasicMetadataResponse> {
            override fun onResponse(
                call: Call<UpdateBasicMetadataResponse>,
                response: Response<UpdateBasicMetadataResponse>
            ) {
                binding.btnStart.isEnabled = true
                if (response.isSuccessful) {
                    Toast.makeText(
                        this@EditInfoActivity,
                        "설문 정보가 수정되었습니다.",
                        Toast.LENGTH_SHORT
                    ).show()
                    finish()
                } else {
                    Log.e("EDIT_INFO_DEBUG", "update failed: ${response.errorBody()?.string()}")
                    Toast.makeText(
                        this@EditInfoActivity,
                        "수정 실패 (코드: ${response.code()}). 다시 시도해 주세요.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            override fun onFailure(
                call: Call<UpdateBasicMetadataResponse>,
                t: Throwable
            ) {
                binding.btnStart.isEnabled = true
                Toast.makeText(
                    this@EditInfoActivity,
                    "서버 연결에 실패했습니다: ${t.localizedMessage}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        })
    }
}