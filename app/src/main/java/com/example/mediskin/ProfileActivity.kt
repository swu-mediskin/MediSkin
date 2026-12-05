package com.example.mediskin

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
// import retrofit2.Call
// import retrofit2.Callback
// import retrofit2.Response

class ProfileActivity : AppCompatActivity() {
    // 원본 데이터 저장용 변수
    private var orgName = ""
    private var orgBirth = ""
    private var orgGender = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_edit_profile)
        val profileIcon = findViewById<ImageView>(R.id.profile)
        profileIcon.setColorFilter(Color.parseColor("#0057B8"))
        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.edit_profile)
        ) { v, insets ->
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
        val nameEdit = findViewById<EditText>(R.id.NameEdit)
        val birthEdit = findViewById<EditText>(R.id.BirthEdit)
        val genderEdit = findViewById<EditText>(R.id.GenderEdit)
        val btnUpdate = findViewById<AppCompatButton>(R.id.BtnUpdate)
        val btnBack = findViewById<View>(R.id.BtnBack)
        // 로그인 정보 불러오기
        val userPrefs = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        val savedToken = userPrefs.getString("accessToken", "") ?: ""
        val authHeader = "Bearer $savedToken"
        // 수정 버튼 초기 상태
        btnUpdate.isEnabled = false
        btnUpdate.backgroundTintList =
            ColorStateList.valueOf(Color.parseColor("#D3D3D3"))
        btnUpdate.setTextColor(Color.parseColor("#ADADAD"))
        loadMockUserProfile(
            nameEdit,
            birthEdit,
            genderEdit
        )
        /*
        fetchUserProfile(
            authHeader,
            nameEdit,
            birthEdit,
            genderEdit
        )
        */
        // 입력창에 포커스가 생기면 글자색 변경
        val onFocusChange =
            { v: View, hasFocus: Boolean ->
                if (hasFocus) {
                    (v as EditText).setTextColor(
                        Color.BLACK
                    )
                }
            }
        nameEdit.setOnFocusChangeListener(onFocusChange)
        birthEdit.setOnFocusChangeListener(onFocusChange)
        genderEdit.setOnFocusChangeListener(onFocusChange)
        // 입력값 변경 감지
        val watcher = object : TextWatcher {
            override fun beforeTextChanged(
                s: CharSequence?,
                start: Int,
                count: Int,
                after: Int
            ) {}
            override fun onTextChanged(
                s: CharSequence?,
                start: Int,
                before: Int,
                count: Int
            ) {
                updateFieldColor(nameEdit, orgName)
                updateFieldColor(birthEdit, orgBirth)
                updateFieldColor(genderEdit, orgGender)
                checkChanges(
                    nameEdit,
                    birthEdit,
                    genderEdit,
                    btnUpdate
                )
            }
            override fun afterTextChanged(
                s: Editable?
            ) {}
        }
        nameEdit.addTextChangedListener(watcher)
        birthEdit.addTextChangedListener(watcher)
        genderEdit.addTextChangedListener(watcher)
        // 뒤로 가기
        btnBack.setOnClickListener {
            finish()
        }
        btnUpdate.setOnClickListener {

            val updatedName = nameEdit.text.toString()
            val updatedBirth = birthEdit.text.toString()
            val updatedGender = genderEdit.text.toString()
            if (updatedName.isBlank()) {
                Toast.makeText(this, "이름을 입력해주세요.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (updatedBirth.toIntOrNull() == null) {
                Toast.makeText(
                    this,
                    "생년월일을 숫자로 입력해주세요.",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }
            if (updatedGender != "남성" && updatedGender != "여성") {
                Toast.makeText(this, "성별을 남성 또는 여성으로 입력해주세요.", Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }
            // 목데이터에 수정 정보 저장
            saveMockUserProfile(
                updatedName,
                updatedBirth,
                updatedGender
            )
            /*
            val updatedGenderCode =
                if (updatedGender == "남성") "M" else "F"

            val request = UpdateProfileRequest(
                updatedName,
                updatedBirth.toInt(),
                updatedGenderCode
            )

            RetrofitClient.service.updateUserProfile(
                authHeader,
                request
            ).enqueue(
                object : Callback<UpdateProfileResponse> {

                    override fun onResponse(
                        call: Call<UpdateProfileResponse>,
                        response: Response<UpdateProfileResponse>
                    ) {
                        if (response.isSuccessful) {
                            Toast.makeText(
                                this@ProfileActivity,
                                "정보가 수정되었습니다.",
                                Toast.LENGTH_SHORT
                            ).show()
                            finish()
                        } else {
                            Toast.makeText(
                                this@ProfileActivity,
                                "수정 실패: 서버 오류",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }

                    override fun onFailure(
                        call: Call<UpdateProfileResponse>,
                        t: Throwable
                    ) {
                        Toast.makeText(
                            this@ProfileActivity,
                            "네트워크 오류",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            )
            */
        }
    }
    private fun loadMockUserProfile(
        nameEdit: EditText,
        birthEdit: EditText,
        genderEdit: EditText
    ) {
        val userPrefs = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        val email = userPrefs.getString("userEmail", "") ?: ""
        val mockPrefs = getSharedPreferences("MockUsers", Context.MODE_PRIVATE)
        // 회원가입 시 저장한 데이터 불러오기
        orgName = mockPrefs.getString(
            "name_$email",
            ""
        ) ?: ""
        orgBirth = mockPrefs.getInt(
            "birthYear_$email",
            0
        ).let {
            if (it == 0) "" else it.toString()
        }
        val genderValue = mockPrefs.getString("gender_$email", "") ?: ""
        orgGender = when (genderValue) {
            "M", "남성" -> "남성"
            "F", "여성" -> "여성"
            else -> ""
        }
        // 화면에 데이터 표시
        nameEdit.setText(orgName)
        birthEdit.setText(orgBirth)
        genderEdit.setText(orgGender)
        // 입력창 활성화
        enableEditFields(
            nameEdit,
            birthEdit,
            genderEdit
        )
        // 기본 글자색 설정
        setDefaultGrayText(
            nameEdit,
            birthEdit,
            genderEdit
        )
    }
    private fun saveMockUserProfile(
        updatedName: String,
        updatedBirth: String,
        updatedGender: String
    ) {
        val userPrefs = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        val email = userPrefs.getString("userEmail", "") ?: ""
        val mockPrefs = getSharedPreferences("MockUsers", Context.MODE_PRIVATE)
        val genderValue = if (updatedGender == "남성") "M" else "F"
        // 회원가입 데이터에 수정된 정보 저장
        mockPrefs.edit().apply {
            putString("name_$email", updatedName)
            putInt("birthYear_$email", updatedBirth.toInt())
            putString("gender_$email", genderValue)
            apply()
        }
        // 로그인 정보의 이름도 갱신
        userPrefs.edit().apply {
            putString("userName", updatedName)
            apply()
        }
        Toast.makeText(this, "정보가 수정되었습니다.", Toast.LENGTH_SHORT).show()
        finish()
    }
    private fun enableEditFields(
        vararg edits: EditText
    ) {
        for (edit in edits) {
            edit.isEnabled = true
        }
    }
    private fun setDefaultGrayText(
        vararg edits: EditText
    ) {
        for (edit in edits) {
            edit.setTextColor(
                Color.parseColor("#ADADAD")
            )
        }
    }
    private fun updateFieldColor(
        editText: EditText,
        original: String
    ) {
        if (editText.text.toString() == original) {
            editText.setTextColor(
                Color.parseColor("#ADADAD")
            )
        } else {
            editText.setTextColor(Color.BLACK)
        }
    }
    /*
    private fun fetchUserProfile(
        authHeader: String,
        nameEdit: EditText,
        birthEdit: EditText,
        genderEdit: EditText
    ) {
        RetrofitClient.service.getUserProfile(
            authHeader
        ).enqueue(
            object : Callback<UserProfileResponse> {

                override fun onResponse(
                    call: Call<UserProfileResponse>,
                    response: Response<UserProfileResponse>
                ) {
                    if (response.isSuccessful) {
                        response.body()?.let {
                            orgName = it.name
                            orgBirth = it.birth_year.toString()
                            orgGender =
                                if (it.gender == "M") "남성" else "여성"

                            nameEdit.setText(orgName)
                            birthEdit.setText(orgBirth)
                            genderEdit.setText(orgGender)

                            enableEditFields(
                                nameEdit,
                                birthEdit,
                                genderEdit
                            )

                            setDefaultGrayText(
                                nameEdit,
                                birthEdit,
                                genderEdit
                            )
                        }
                    }
                }

                override fun onFailure(
                    call: Call<UserProfileResponse>,
                    t: Throwable
                ) {
                    Toast.makeText(
                        this@ProfileActivity,
                        "프로필 정보를 불러오지 못했습니다.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }
    */
    private fun checkChanges(
        n: EditText,
        b: EditText,
        g: EditText,
        btn: AppCompatButton
    ) {
        val isChanged = n.text.toString() != orgName || b.text.toString() != orgBirth ||
                    g.text.toString() != orgGender
        btn.isEnabled = isChanged
        val color = if (isChanged) "#007AFF" else "#D3D3D3"
        btn.backgroundTintList = ColorStateList.valueOf(Color.parseColor(color))
        btn.setTextColor(
            if (isChanged) {
                Color.WHITE
            } else {
                Color.parseColor("#ADADAD")
            }
        )
    }
}
