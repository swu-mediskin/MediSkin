package com.example.mediskin

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File
import java.util.Locale

class MedicalRecordActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_medical_record)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val btnBack = findViewById<ImageView>(R.id.outline_che)
        val emptyView = findViewById<LinearLayout>(R.id.layout_empty_view)
        val rvAllRecords = findViewById<RecyclerView>(R.id.rv_all_records)

        btnBack.setOnClickListener { finish() }

        rvAllRecords.layoutManager = LinearLayoutManager(this)

        val sharedPref = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        val currentUserEmail = sharedPref.getString("userEmail", "") ?: ""
        val allRecordsJson = sharedPref.getString("recent_records_list_$currentUserEmail", null)

        if (!allRecordsJson.isNullOrEmpty()) {
            val gson = Gson()
            val type = object : TypeToken<ArrayList<MyPageActivity.ActualRecordData>>() {}.type
            val allRecordsList: ArrayList<MyPageActivity.ActualRecordData> =
                gson.fromJson(allRecordsJson, type) ?: arrayListOf()

            if (allRecordsList.isNotEmpty()) {
                emptyView.visibility = View.GONE
                rvAllRecords.visibility = View.VISIBLE
                allRecordsList.sortByDescending { it.date }
                rvAllRecords.adapter = AllRecordAdapter(allRecordsList)
            } else {
                rvAllRecords.visibility = View.GONE
                emptyView.visibility = View.VISIBLE
            }
        } else {
            rvAllRecords.visibility = View.GONE
            emptyView.visibility = View.VISIBLE
        }
    }

    inner class AllRecordAdapter(private val items: List<MyPageActivity.ActualRecordData>) :
        RecyclerView.Adapter<AllRecordAdapter.ViewHolder>() {

        inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val ivRecordImage: ImageView = view.findViewById(R.id.iv_record_image)
            val tvRecordDate: TextView = view.findViewById(R.id.tv_record_date)
            val tvRecordTitle: TextView = view.findViewById(R.id.tv_record_title)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_medical_record, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = items[position]
            holder.tvRecordDate.text = item.date

            val diseaseName = when (item.prediction?.uppercase(Locale.ROOT)) {
                "MEL" -> "악성 흑색종"
                "BCC" -> "기저세포암"
                "SCC" -> "편평세포암"
                "NEV" -> "일반 점"
                else -> item.prediction ?: "미확인 병변"
            }

            val confidence = item.confidence ?: 0.0
            val probability = if (confidence <= 1.0) {
                confidence * 100.0
            } else {
                confidence
            }

            holder.tvRecordTitle.text = if (confidence > 0.0) {
                String.format(
                    Locale.KOREA,
                    "%.1f%%의 확률로 %s",
                    probability,
                    diseaseName
                )
            } else {
                diseaseName
            }

            holder.ivRecordImage.setImageDrawable(null)
            if (!item.photoPath.isNullOrEmpty()) {
                val file = File(item.photoPath)
                if (file.exists()) {
                    val bitmap = decodeSampledBitmapFromPath(file.absolutePath, 100, 100)
                    if (bitmap != null) {
                        holder.ivRecordImage.setImageBitmap(bitmap)
                        holder.ivRecordImage.scaleType = ImageView.ScaleType.CENTER_CROP
                    }
                }
            }

            holder.itemView.setOnClickListener {
                val intent = Intent(this@MedicalRecordActivity, DiagnosisActivity::class.java)
                intent.putExtra("record_json", Gson().toJson(item))
                startActivity(intent)
            }
        }

        private fun decodeSampledBitmapFromPath(path: String, reqWidth: Int, reqHeight: Int): Bitmap? {
            return BitmapFactory.Options().run {
                inJustDecodeBounds = true
                BitmapFactory.decodeFile(path, this)
                inSampleSize = calculateInSampleSize(this, reqWidth, reqHeight)
                inJustDecodeBounds = false
                BitmapFactory.decodeFile(path, this)
            }
        }

        private fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
            val (height, width) = options.outHeight to options.outWidth
            var inSampleSize = 1
            if (height > reqHeight || width > reqWidth) {
                val halfHeight = height / 2
                val halfWidth = width / 2
                while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                    inSampleSize *= 2
                }
            }
            return inSampleSize
        }

        override fun getItemCount(): Int = items.size
    }
}