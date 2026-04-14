package com.example.mediskin

import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.widget.AppCompatButton
import androidx.appcompat.app.AppCompatActivity
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
class ProfileActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_profile)

        val nameEdit = findViewById<EditText>(R.id.NameEdit)
        val birthEdit = findViewById<EditText>(R.id.BirthEdit)
        val genderEdit = findViewById<EditText>(R.id.GenderEdit)
        val btnUpdate = findViewById<AppCompatButton>(R.id.BtnUpdate)
        val btnBack = findViewById<android.view.View>(R.id.BtnBack)

        // 기존 정보 불러오기
        val sharedPref = getSharedPreferences("UserPrefs", MODE_PRIVATE)
        nameEdit.setText(sharedPref.getString("userName", ""))
        val birth = sharedPref.getInt("userBirth", 0)
        if (birth != 0) birthEdit.setText(birth.toString())
        genderEdit.setText(sharedPref.getString("userGender", ""))

        // 3. 뒤로가기
        btnBack.setOnClickListener { finish() }

        // 정보 수정 버튼
        btnUpdate.setOnClickListener {
            val newName = nameEdit.text.toString().trim()
            val newBirth = birthEdit.text.toString().trim()
            val newGender = genderEdit.text.toString().trim()

            // 논리 체크 : 하나라도 비어있으면 서버에 보내지 않고 중단
            if (newName.isEmpty() || newBirth.isEmpty() || newGender.isEmpty()) {
                Toast.makeText(this, "모든 정보를 정확히 입력해주세요.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
                }
            // 서버(FastApi) 전송을 위한 객체 생성
            val updateData = UpdateProfileRequest(newName, newBirth.toInt(), newGender)

            // Retrofit을 이용한 서버 통신
            RetrofitClient.service.updateUserProfile(updateData).enqueue(object : Callback<UpdateProfileResponse> {
                override fun onResponse(call: Call<UpdateProfileResponse>, response: Response<UpdateProfileResponse>) {
                    if (response.isSuccessful) {
                        val serverMessage = response.body()?.message ?: "수정이 완료되었습니다."

                        // 내 휴대폰 데이터 동기화
                        val editor = sharedPref.edit()
                        editor.putString("userName", newName)
                        editor.putInt("userBirth", newBirth.toInt())
                        editor.putString("userGender", newGender)
                        editor.apply()

                        Toast.makeText(this@ProfileActivity, serverMessage, Toast.LENGTH_SHORT).show()
                        finish()
                    } else {
                        Toast.makeText(this@ProfileActivity, "수정 실패: ${response.code()}", Toast.LENGTH_SHORT).show()
                    }
                }
                override fun onFailure(call: Call<UpdateProfileResponse>, t: Throwable) {
                    Toast.makeText(this@ProfileActivity, "네트워크 오류가 발생했습니다.", Toast.LENGTH_SHORT).show()
                }
            })
        }
    }
}
