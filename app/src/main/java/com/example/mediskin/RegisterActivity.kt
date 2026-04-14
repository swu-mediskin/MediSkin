package com.example.mediskin

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class RegisterActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_register)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.register)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // 뷰 연결
        val etName = findViewById<EditText>(R.id.etName)
        val etBirthYear = findViewById<EditText>(R.id.etBirthYear)
        val spinnerGender = findViewById<Spinner>(R.id.spinnerGender)
        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val etPasswordConfirm = findViewById<EditText>(R.id.etPasswordConfirm)
        val btnRegister = findViewById<Button>(R.id.btnRegister)

        // 성별 선택지 설정
        val genderItems = arrayOf("여성", "남성")
        val genderAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, genderItems)
        spinnerGender.adapter = genderAdapter

        var selectedGender: String? = null
        spinnerGender.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                selectedGender = genderItems[position]
            }
            override fun onNothingSelected(parent: AdapterView<*>) { }
        }

        // --- Retrofit 설정(나중에 Singleton으로 분리) ---
        val retrofit = Retrofit.Builder()
            .baseUrl("http://10.0.2.2:8000/") // 에뮬레이터에서 내 컴퓨터(FastAPI) 접속 주소
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        val apiService = retrofit.create(ApiService::class.java)

        btnRegister.setOnClickListener {
            val name = etName.text.toString()
            val birthYear = etBirthYear.text.toString()
            val email = etEmail.text.toString()
            val password = etPassword.text.toString()
            val passwordConfirm = etPasswordConfirm.text.toString()

            etEmail.error = null
            etPassword.error = null
            etPasswordConfirm.error = null

            // 유효성 검사 (생략 - 이전과 동일)
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                etEmail.error = "올바른 이메일 형식이 아닙니다."; return@setOnClickListener
            }
            val passwordPattern = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@\$!%*?&])[A-Za-z\\d@\$!%*?&]{8,12}$"
            if (!password.matches(passwordPattern.toRegex())) {
                etPassword.error = "8~12자 이내의 대소문자 및 특수문자를 포함해야 합니다."; return@setOnClickListener
            }
            if (password != passwordConfirm) {
                etPasswordConfirm.error = "비밀번호가 일치하지 않습니다."; return@setOnClickListener
            }

            // --- 서버로 데이터 전송 시작 ---
            val request = SignUpRequest(
                name = name,
                birthYear = birthYear.toIntOrNull() ?: 0, // EditText는 String이므로 Int로 변환 필요
                email = email,
                gender = selectedGender ?: "",
                password = password,
                passwordConfirm = passwordConfirm )

            apiService.registerUser(request).enqueue(object : Callback<RegisterResponse> {
                override fun onResponse(call: Call<RegisterResponse>, response: Response<RegisterResponse>) {
                    if (response.isSuccessful) {
                        Log.d("Retrofit", "Response code: ${response.code()}, body: ${response.body()}")
                        Toast.makeText(this@RegisterActivity, "회원가입 성공!", Toast.LENGTH_SHORT).show()
                        val intent = Intent(this@RegisterActivity, MainActivity::class.java)
                        startActivity(intent)
                        finish()
                    } else {
                        Log.e("Retrofit", "Response failed: code=${response.code()}, errorBody=${response.errorBody()?.string()}")
                        Toast.makeText(this@RegisterActivity, "회원가입 실패: ${response.code()}", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onFailure(call: Call<RegisterResponse>, t: Throwable) {
                    Log.e("Retrofit", "Network error: ${t.message}", t)
                    Toast.makeText(this@RegisterActivity, "서버 연결 실패!", Toast.LENGTH_SHORT).show()
                }
            })
        }
    }
}