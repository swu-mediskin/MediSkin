package com.example.mediskin

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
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

class RegisterActivity : AppCompatActivity() {

    private var selectedGender: String? = null
    private var isGenderSelected = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_register)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.register)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )
            insets
        }

        val btnBack = findViewById<ImageView>(R.id.btnBack)
        val etName = findViewById<EditText>(R.id.etName)
        val etBirthYear = findViewById<EditText>(R.id.etBirthYear)
        val spinnerGender = findViewById<Spinner>(R.id.spinnerGender)
        val arrowDown = findViewById<ImageView>(R.id.arrow_down_2)
        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val etPasswordConfirm = findViewById<EditText>(R.id.etPasswordConfirm)
        val btnRegister = findViewById<Button>(R.id.btnRegister)

        btnBack.setOnClickListener {
            finish()
        }

        etBirthYear.inputType = InputType.TYPE_CLASS_NUMBER

        // 성별 Spinner 항목
        val genderItems = listOf(
            "성별",
            "남성",
            "여성"
        )
        val genderValues = listOf(
            "",
            "M",
            "F"
        )

        val adapter = object : ArrayAdapter<String>(
            this,
            android.R.layout.simple_spinner_item,
            genderItems
        ) {
            override fun getView(
                position: Int,
                convertView: View?,
                parent: ViewGroup
            ): View {
                val tv = TextView(context)
                val displayText = if (!isGenderSelected && spinnerGender.selectedItemPosition == 0) {
                    "성별"
                } else {
                    val selPos = spinnerGender.selectedItemPosition
                    if (selPos in 1 until genderItems.size) {
                        genderItems[selPos]
                    } else {
                        genderItems[position]
                    }
                }
                tv.text = displayText
                tv.textSize = 16f
                tv.gravity = Gravity.CENTER_VERTICAL
                val padding = (15 * resources.displayMetrics.density).toInt()
                tv.setPadding(padding, 0, padding, 0)
                tv.setTextColor(
                    if (!isGenderSelected && spinnerGender.selectedItemPosition == 0) {
                        Color.parseColor("#ADADAD")
                    } else {
                        Color.parseColor("#333333")
                    }
                )
                return tv
            }

            override fun getDropDownView(
                position: Int,
                convertView: View?,
                parent: ViewGroup
            ): View {
                // 드롭다운에서 첫 번째 placeholder 숨기기
                if (position == 0) {
                    val hidden = TextView(context)
                    hidden.layoutParams = AbsListView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        0
                    )
                    hidden.visibility = View.GONE
                    return hidden
                }
                val tv = TextView(context)
                tv.text = genderItems[position]
                tv.textSize = 16f
                tv.gravity = Gravity.CENTER_VERTICAL

                val padding = (15 * resources.displayMetrics.density).toInt()
                tv.setPadding(padding, 30, padding, 30)

                tv.setTextColor(Color.parseColor("#333333"))
                tv.setBackgroundColor(Color.WHITE)
                return tv
            }
        }

        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )
        spinnerGender.adapter = adapter
        spinnerGender.setSelection(0, false)
        spinnerGender.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    if (position == 0) {
                        isGenderSelected = false
                        selectedGender = null
                        adapter.notifyDataSetChanged()
                        checkFormValid(
                            etName,
                            etBirthYear,
                            etEmail,
                            etPassword,
                            etPasswordConfirm,
                            btnRegister
                        )
                        return
                    }
                    isGenderSelected = true
                    selectedGender = genderValues[position]
                    Log.d("REGISTER_DEBUG", "선택된 성별 = $selectedGender")
                    adapter.notifyDataSetChanged()
                    checkFormValid(
                        etName,
                        etBirthYear,
                        etEmail,
                        etPassword,
                        etPasswordConfirm,
                        btnRegister
                    )
                }

                override fun onNothingSelected(parent: AdapterView<*>?) {
                    // 별도 처리 없음
                }
            }

        arrowDown.setOnClickListener {
            spinnerGender.performClick()
        }

        // 입력값 변경 감지
        val watcher = object : TextWatcher {
            override fun beforeTextChanged(
                s: CharSequence?,
                start: Int,
                count: Int,
                after: Int
            ) {
            }

            override fun onTextChanged(
                s: CharSequence?,
                start: Int,
                before: Int,
                count: Int
            ) {
                checkFormValid(
                    etName,
                    etBirthYear,
                    etEmail,
                    etPassword,
                    etPasswordConfirm,
                    btnRegister
                )
            }

            override fun afterTextChanged(s: Editable?) {
            }
        }

        listOf(
            etName,
            etBirthYear,
            etEmail,
            etPassword,
            etPasswordConfirm
        ).forEach {
            it.addTextChangedListener(watcher)
        }

        // 회원가입 버튼 (실제 백엔드 API 연동)
        btnRegister.setOnClickListener {
            val name = etName.text.toString().trim()
            val birthYear = etBirthYear.text.toString().trim().toIntOrNull()
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString().trim()
            val passwordConfirm = etPasswordConfirm.text.toString().trim()
            val gender = selectedGender ?: ""

            if (birthYear == null) {
                etBirthYear.error = "출생 연도를 숫자로 입력해 주세요."
                return@setOnClickListener
            }
            if (gender !in listOf("M", "F")) {
                Toast.makeText(this, "성별을 선택해 주세요.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (password != passwordConfirm) {
                etPasswordConfirm.error = "비밀번호가 일치하지 않습니다."
                return@setOnClickListener
            }
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                etEmail.error = "올바른 이메일 형식이 아닙니다."
                return@setOnClickListener
            }

            val request = RegisterRequest(
                name = name,
                birth_year = birthYear,
                gender = gender,
                email = email,
                password = password
            )

            btnRegister.isEnabled = false
            RetrofitClient.service.registerUser(request)
                .enqueue(object : Callback<RegisterResponse> {
                    override fun onResponse(
                        call: Call<RegisterResponse>,
                        response: Response<RegisterResponse>
                    ) {
                        btnRegister.isEnabled = true
                        if (response.isSuccessful) {
                            val userPrefs = getSharedPreferences(
                                "UserPrefs",
                                Context.MODE_PRIVATE
                            )
                            userPrefs.edit().apply {
                                putString("userEmail", email)
                                putString("userName", name)
                                putBoolean("isFirstConfigDone_$email", false)
                                apply()
                            }

                            Toast.makeText(
                                this@RegisterActivity,
                                "회원가입이 완료되었습니다!",
                                Toast.LENGTH_SHORT
                            ).show()
                            finish()
                        } else if (response.code() == 400) {
                            Toast.makeText(
                                this@RegisterActivity,
                                "이미 가입된 이메일이거나 입력 정보가 올바르지 않습니다.",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            Toast.makeText(
                                this@RegisterActivity,
                                "가입 실패: ${response.code()}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }

                    override fun onFailure(
                        call: Call<RegisterResponse>,
                        t: Throwable
                    ) {
                        btnRegister.isEnabled = true
                        Toast.makeText(
                            this@RegisterActivity,
                            "서버 연결 실패: ${t.localizedMessage}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                })
        }

        // 최초 버튼 상태 설정
        checkFormValid(
            etName,
            etBirthYear,
            etEmail,
            etPassword,
            etPasswordConfirm,
            btnRegister
        )
    }

    // 회원가입 입력값 유효성 검사
    private fun checkFormValid(
        etName: EditText,
        etBirthYear: EditText,
        etEmail: EditText,
        etPassword: EditText,
        etPasswordConfirm: EditText,
        btnRegister: Button
    ) {
        val isValid =
            etName.text.isNotEmpty() &&
                    etBirthYear.text.isNotEmpty() &&
                    etEmail.text.isNotEmpty() &&
                    etPassword.text.isNotEmpty() &&
                    etPasswordConfirm.text.isNotEmpty() &&
                    selectedGender != null

        btnRegister.isEnabled = isValid
        btnRegister.backgroundTintList =
            ColorStateList.valueOf(
                Color.parseColor(
                    if (isValid) "#0057B8" else "#F5F5F5"
                )
            )
        btnRegister.setTextColor(
            Color.parseColor(
                if (isValid) "#FFFFFF" else "#ADADAD"
            )
        )
    }
}