package com.example.mediskin

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.util.Calendar

class LoginActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_login)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.login)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )
            insets
        }

        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val textSignUp = findViewById<TextView>(R.id.text)

        // 최초 로그인 버튼 비활성화
        btnLogin.isEnabled = false
        btnLogin.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#D3D3D3"))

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
                updateLoginButtonState(
                    etEmail,
                    etPassword,
                    btnLogin
                )
            }

            override fun afterTextChanged(s: Editable?) {
            }
        }
        etEmail.addTextChangedListener(watcher)
        etPassword.addTextChangedListener(watcher)

        // 로그인 버튼 (실제 백엔드 API 연동)
        btnLogin.setOnClickListener {
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString().trim()

            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                Toast.makeText(this, "올바른 이메일 형식이 아닙니다.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btnLogin.isEnabled = false
            val request = LoginRequest(email, password)
            RetrofitClient.service.loginUser(request)
                .enqueue(object : Callback<LoginResponse> {
                    override fun onResponse(
                        call: Call<LoginResponse>,
                        response: Response<LoginResponse>
                    ) {
                        btnLogin.isEnabled = true
                        if (response.isSuccessful) {
                            val loginResponse = response.body()
                            val realToken = loginResponse?.accessToken ?: ""
                            val serverUserName = loginResponse?.name ?: "사용자"

                            val userPrefs = getSharedPreferences(
                                "UserPrefs",
                                Context.MODE_PRIVATE
                            )
                            userPrefs.edit().apply {
                                putString("accessToken", realToken)
                                putString("userEmail", email)
                                putString("userName", serverUserName)
                                commit()
                            }

                            Toast.makeText(
                                this@LoginActivity,
                                "로그인 성공!",
                                Toast.LENGTH_SHORT
                            ).show()
                            fetchUserProfileAndNavigate(realToken, email)
                        } else if (response.code() == 403 || response.code() == 401) {
                            Toast.makeText(
                                this@LoginActivity,
                                "이메일 또는 비밀번호가 일치하지 않습니다.",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            Toast.makeText(
                                this@LoginActivity,
                                "로그인 실패 (코드: ${response.code()})",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }

                    override fun onFailure(
                        call: Call<LoginResponse>,
                        t: Throwable
                    ) {
                        btnLogin.isEnabled = true
                        Toast.makeText(
                            this@LoginActivity,
                            "서버 연결 실패: ${t.localizedMessage}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                })
        }

        // 회원가입 화면 이동
        textSignUp.setOnClickListener {
            startActivity(
                Intent(this, RegisterActivity::class.java)
            )
        }
    }

    // 실제 서버 사용자 프로필 조회 후 화면 이동
    private fun fetchUserProfileAndNavigate(token: String, email: String) {
        val authHeader = if (token.startsWith("Bearer ", ignoreCase = true)) token else "Bearer $token"

        RetrofitClient.service.getUserProfile(authHeader)
            .enqueue(object : Callback<UserProfileResponse> {
                override fun onResponse(
                    call: Call<UserProfileResponse>,
                    response: Response<UserProfileResponse>
                ) {
                    val userPrefs = getSharedPreferences(
                        "UserPrefs",
                        Context.MODE_PRIVATE
                    )
                    val authPref = getSharedPreferences(
                        "UserAuth",
                        Context.MODE_PRIVATE
                    )

                    if (response.isSuccessful) {
                        val profile = response.body()
                        Log.d("MY_TOKEN_CHECK", "사용 중인 토큰: $token")
                        val birthYear = profile?.birth_year ?: 2000
                        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
                        val age = currentYear - birthYear
                        val gender = profile?.gender ?: "M"

                        authPref.edit().apply {
                            putInt("user_age", age)
                            putString("user_gender", gender)
                            commit()
                        }
                    } else {
                        authPref.edit().putInt("user_age", 0).commit()
                    }

                    val isFirstConfigDone = userPrefs.getBoolean(
                        "isFirstConfigDone_$email",
                        false
                    )
                    if (isFirstConfigDone) {
                        startActivity(
                            Intent(this@LoginActivity, MainActivity::class.java)
                        )
                    } else {
                        startActivity(
                            Intent(this@LoginActivity, InitInfoActivity::class.java)
                        )
                    }
                    finish()
                }

                override fun onFailure(
                    call: Call<UserProfileResponse>,
                    t: Throwable
                ) {
                    val userPrefs = getSharedPreferences(
                        "UserPrefs",
                        Context.MODE_PRIVATE
                    )
                    val isFirstConfigDone = userPrefs.getBoolean(
                        "isFirstConfigDone_$email",
                        false
                    )
                    if (isFirstConfigDone) {
                        startActivity(
                            Intent(this@LoginActivity, MainActivity::class.java)
                        )
                    } else {
                        startActivity(
                            Intent(this@LoginActivity, InitInfoActivity::class.java)
                        )
                    }
                    finish()
                }
            })
    }

    // 로그인 버튼 활성화 상태 변경
    private fun updateLoginButtonState(
        etEmail: EditText,
        etPassword: EditText,
        btnLogin: Button
    ) {
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString().trim()

        if (email.isNotEmpty() && password.isNotEmpty()) {
            btnLogin.isEnabled = true
            btnLogin.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#007AFF"))
            btnLogin.setTextColor(Color.WHITE)
        } else {
            btnLogin.isEnabled = false
            btnLogin.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#D3D3D3"))
            btnLogin.setTextColor(
                Color.parseColor("#ADADAD")
            )
        }
    }
}