package com.example.mediskin

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class EditProfileMainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_edit_profile_main)
        // 패딩 적용 위치를 루트 뷰 ID로 명확히 변경
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.edit_profile_main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        val btnBack = findViewById<View>(R.id.btnBack)
        val editProfile = findViewById<View>(R.id.profile_go)
        val editInfo = findViewById<View>(R.id.info_go)

        btnBack.setOnClickListener {
            finish()
        }
        // 각 항목 클릭 시 해당 액티비티로 이동
        editProfile.setOnClickListener {
            val intent = Intent(this, ProfileActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            startActivity(intent)
        }
        editInfo.setOnClickListener {
            val intent = Intent(this, EditInfoActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            startActivity(intent)
        }
    }
}