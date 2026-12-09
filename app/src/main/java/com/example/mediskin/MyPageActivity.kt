package com.example.mediskin

import android.app.AlertDialog
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.io.File

class MyPageActivity : AppCompatActivity() {
    private lateinit var emptyView: LinearLayout
    private lateinit var recentRecords: RecyclerView
    private lateinit var dividerLine: ImageView
    private var currentUserEmail: String = ""
    private lateinit var ivHome: ImageView
    private lateinit var tvHome: TextView
    private lateinit var ivPaper: ImageView
    private lateinit var tvPaper: TextView
    private lateinit var ivProfile: ImageView
    private lateinit var tvProfile: TextView

    // 진단 기록 데이터 클래스
    data class ActualRecordData(
        val date: String,
        val prediction: String?,
        val photoPath: String?,
        val confidence: Double?,
        val messages: List<ChatMessage>? = null
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_mypage)

        ivHome = findViewById(R.id.iv_home)
        tvHome = findViewById(R.id.tv_home)
        ivPaper = findViewById(R.id.iv_paper)
        tvPaper = findViewById(R.id.tv_paper)
        ivProfile = findViewById(R.id.iv_profile)
        tvProfile = findViewById(R.id.tv_profile)

        findViewById<ImageView>(R.id.iv_profile)
            .setColorFilter(android.graphics.Color.parseColor("#0057B8"))
        findViewById<TextView>(R.id.tv_profile)
            .setTextColor(android.graphics.Color.parseColor("#0057B8"))

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.mypage)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )
            insets
        }

        val goToHome = View.OnClickListener {
            startActivity(Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            })
            finish()
        }

        val goToRecord = View.OnClickListener {
            startActivity(Intent(this, CameraActivity::class.java))
        }

        ivHome.setOnClickListener(goToHome)
        tvHome.setOnClickListener(goToHome)
        ivPaper.setOnClickListener(goToRecord)
        tvPaper.setOnClickListener(goToRecord)

        val sharedPref = getSharedPreferences("UserPrefs", MODE_PRIVATE)
        currentUserEmail = sharedPref.getString("userEmail", "") ?: ""

        emptyView = findViewById(R.id.layout_empty_view)
        recentRecords = findViewById(R.id.rv_recent_records)
        dividerLine = findViewById(R.id.Rectangle)

        findViewById<ImageView>(R.id.outline_che2)?.setOnClickListener {
            startActivity(Intent(this, MedicalRecordActivity::class.java))
        }
        findViewById<TextView>(R.id.text1)?.setOnClickListener {
            startActivity(Intent(this, EditProfileMainActivity::class.java))
        }
        findViewById<TextView>(R.id.text2)?.setOnClickListener {
            performLogout()
        }
        findViewById<TextView>(R.id.text3)?.setOnClickListener {
            showWithdrawDialog()
        }

        recentRecords.layoutManager = LinearLayoutManager(this)
        loadLocalRecords()
    }

    override fun onResume() {
        super.onResume()
        val sharedPref = getSharedPreferences("UserPrefs", MODE_PRIVATE)
        currentUserEmail = sharedPref.getString("userEmail", "") ?: ""
        loadLocalRecords()
    }

    // 로컬 진단 기록 불러오기
    private fun loadLocalRecords() {
        val sharedPref = getSharedPreferences("UserPrefs", MODE_PRIVATE)
        val recentRecordsJson = sharedPref.getString(
            "recent_records_list_$currentUserEmail",
            null
        )
        val dividerParams = dividerLine.layoutParams as RelativeLayout.LayoutParams

        if (!recentRecordsJson.isNullOrEmpty()) {
            val gson = Gson()
            val type = object : TypeToken<ArrayList<ActualRecordData>>() {}.type
            val actualRecords: ArrayList<ActualRecordData> =
                gson.fromJson(recentRecordsJson, type)
            val cleanRecords = actualRecords.filter {
                !it.photoPath.isNullOrEmpty() && File(it.photoPath).exists()
            } as ArrayList<ActualRecordData>

            if (cleanRecords.isNotEmpty()) {
                emptyView.visibility = View.GONE
                recentRecords.visibility = View.VISIBLE
                cleanRecords.sortByDescending { it.date }
                recentRecords.adapter = ActualRecordAdapter(cleanRecords.take(3))
                dividerParams.removeRule(RelativeLayout.BELOW)
                dividerParams.addRule(RelativeLayout.BELOW, R.id.rv_recent_records)
                dividerLine.layoutParams = dividerParams
                return
            }
        }

        recentRecords.visibility = View.GONE
        emptyView.visibility = View.VISIBLE
        dividerParams.removeRule(RelativeLayout.BELOW)
        dividerParams.addRule(RelativeLayout.BELOW, R.id.layout_empty_view)
        dividerLine.layoutParams = dividerParams
    }

    // 로그아웃
    private fun performLogout() {
        getSharedPreferences("UserPrefs", MODE_PRIVATE).edit().apply {
            remove("userEmail")
            remove("userName")
            remove("accessToken")
            apply()
        }
        getSharedPreferences("UserAuth", MODE_PRIVATE)
            .edit()
            .clear()
            .apply()

        startActivity(Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }

    // 회원 탈퇴 확인 다이얼로그
    private fun showWithdrawDialog() {
        AlertDialog.Builder(this)
            .setTitle("회원 탈퇴")
            .setMessage("정말로 탈퇴하시겠습니까?")
            .setPositiveButton("예") { _, _ ->
                withdrawFromServer()
            }
            .setNegativeButton("아니요", null)
            .show()
    }

    // 실제 서버 회원 탈퇴 (DELETE /withdraw)
    private fun withdrawFromServer() {
        val sharedPref = getSharedPreferences("UserPrefs", MODE_PRIVATE)
        val rawToken = sharedPref.getString("accessToken", "") ?: ""
        if (rawToken.isBlank()) {
            Toast.makeText(this, "로그인 정보가 없습니다. 다시 로그인해 주세요.", Toast.LENGTH_SHORT).show()
            return
        }
        val authHeader = if (rawToken.startsWith("Bearer ", ignoreCase = true)) {
            rawToken
        } else {
            "Bearer $rawToken"
        }

        RetrofitClient.service.withdrawUser(authHeader)
            .enqueue(object : Callback<Void> {
                override fun onResponse(
                    call: Call<Void>,
                    response: Response<Void>
                ) {
                    if (response.isSuccessful) {
                        sharedPref.edit().clear().apply()
                        getSharedPreferences("UserAuth", MODE_PRIVATE)
                            .edit()
                            .clear()
                            .apply()

                        Toast.makeText(
                            this@MyPageActivity,
                            "회원 탈퇴가 완료되었습니다.",
                            Toast.LENGTH_SHORT
                        ).show()

                        startActivity(
                            Intent(
                                this@MyPageActivity,
                                LoginActivity::class.java
                            ).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                                        Intent.FLAG_ACTIVITY_CLEAR_TASK
                            }
                        )
                        finish()
                    } else {
                        Toast.makeText(
                            this@MyPageActivity,
                            "탈퇴 처리 실패 (코드: ${response.code()})",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                override fun onFailure(
                    call: Call<Void>,
                    t: Throwable
                ) {
                    Toast.makeText(
                        this@MyPageActivity,
                        "서버 연결 실패: ${t.localizedMessage}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            })
    }

    // 최근 진단 기록 RecyclerView Adapter
    inner class ActualRecordAdapter(
        private val items: List<ActualRecordData>
    ) : RecyclerView.Adapter<ActualRecordAdapter.ViewHolder>() {
        inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val ivRecordImage: ImageView? = view.findViewById(R.id.iv_record_image)
            val tvRecordDate: TextView? = view.findViewById(R.id.tv_record_date)
            val tvRecordTitle: TextView? = view.findViewById(R.id.tv_record_title)
        }

        override fun onCreateViewHolder(
            parent: ViewGroup,
            viewType: Int
        ) = ViewHolder(
            LayoutInflater.from(parent.context)
                .inflate(
                    R.layout.item_medical_record,
                    parent,
                    false
                )
        )

        override fun onBindViewHolder(
            holder: ViewHolder,
            position: Int
        ) {
            val item = items[position]
            holder.tvRecordDate?.text = item.date

            val diseaseName = when (item.prediction?.uppercase(java.util.Locale.ROOT)) {
                "MEL" -> "악성 흑색종"
                "BCC" -> "기저세포암"
                "SCC" -> "편평세포암"
                "NEV" -> "모반(점)"
                else -> "미확인 병변"
            }

            val confidence = item.confidence ?: 0.0
            val probability = if (confidence <= 1.0) {
                confidence * 100
            } else {
                confidence
            }
            holder.tvRecordTitle?.text = String.format(
                java.util.Locale.KOREA,
                "%.1f%%의 확률로 %s",
                probability,
                diseaseName
            )

            if (!item.photoPath.isNullOrEmpty()) {
                val file = File(item.photoPath)
                if (file.exists()) {
                    holder.ivRecordImage?.setImageBitmap(
                        BitmapFactory.decodeFile(file.absolutePath)
                    )
                }
            }

            holder.itemView.setOnClickListener {
                val intent = Intent(this@MyPageActivity, DiagnosisActivity::class.java)
                intent.putExtra(
                    "record_json",
                    Gson().toJson(item)
                )
                startActivity(intent)
            }
        }

        override fun getItemCount() = items.size
    }
}