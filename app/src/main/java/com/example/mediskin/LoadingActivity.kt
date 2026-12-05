package com.example.mediskin

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.animation.AnimationUtils
import android.widget.ImageView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class LoadingActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_loading)
        // 상태바 겹침 방지
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.loading)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        // MetaDataActivity에서 전달받은 데이터
        val prediction = intent.getStringExtra("prediction")
        val confidence = intent.getDoubleExtra("confidence", 0.0)
        val photoPath = intent.getStringExtra("photo_path")
        // 로딩 아이콘 연결
        val loadingIcon =
            findViewById<ImageView>(R.id.loading_icon)
        // 회전 애니메이션 적용
        val rotateAnimation =
            AnimationUtils.loadAnimation(
                this,
                R.anim.rotate_loading
            )
        // 애니메이션 시작
        loadingIcon.startAnimation(rotateAnimation)
        // 3초 후 ReportActivity 이동
        Handler(Looper.getMainLooper()).postDelayed({
            val reportIntent =
                Intent(this, DiagnosisActivity::class.java).apply {
                  // ReportActivity로 데이터 전달
                    putExtra("prediction", prediction)
                    putExtra("confidence", confidence)
                    putExtra("photo_path", photoPath)
                }
            startActivity(reportIntent)
            finish()
        }, 3000)
    }
}