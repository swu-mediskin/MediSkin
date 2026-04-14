package com.example.mediskin
//
//import android.app.AlertDialog
//import android.os.Bundle
//import android.content.Intent
//import android.util.Log
//import android.widget.ImageView
//import android.widget.RelativeLayout
//import android.widget.TextView
//import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
//import androidx.recyclerview.widget.LinearLayoutManager
//import androidx.recyclerview.widget.RecyclerView
//import retrofit2.Call
//import retrofit2.Callback
//import retrofit2.Response
//
class MyPageActivity : AppCompatActivity() {
//
//    override fun onCreate(savedInstanceState: Bundle?) {
//        super.onCreate(savedInstanceState)
//        setContentView(R.layout.activity_mypage) // 작성하신 ScrollView XML 파일명
//
//        // 1. XML 뷰 연결 (ID 확인 필수)
//        val btnMedicalRecord = findViewById<ImageView>(R.id.outline_che2) // 진단기록 화살표
//        val btnEditInfo = findViewById<TextView>(R.id.text1) // 내 정보 수정
//        val btnLogout = findViewById<TextView>(R.id.text2) // 로그아웃
//        val btnWithdraw = findViewById<TextView>(R.id.text3) // 회원 탈퇴
//        val rvRecent = findViewById<RecyclerView>(R.id.rv_recent_records)
//
//        // 2. 리사이클러뷰 설정 (중요: 레이아웃 매니저를 지정해야 목록이 보입니다)
//        rvRecent.layoutManager = LinearLayoutManager(this)
//
//        // 3. 서버에서 최근 진단 기록 불러오기 호출
//        loadRecentDiagnosis(rvRecent)
//
//        // 4. 내 진단기록 페이지 이동
//        btnMedicalRecord.setOnClickListener {
//            val intent = Intent(this, MedicalRecordActivity::class.java)
//            startActivity(intent)
//        }
//
//        // 5. 내 정보 수정 페이지 이동
//        btnEditInfo.setOnClickListener {
//            val intent = Intent(this, ProfileActivity::class.java)
//            startActivity(intent)
//        }
//
//        // 6. 로그아웃 기능
//        btnLogout.setOnClickListener {
//            performLogout()
//        }
//
//        // 7. 회원 탈퇴 (대화상자 띄우기)
//        btnWithdraw.setOnClickListener {
//            showWithdrawDialog()
//        }
//        // 서버에서 사용자 이름 가져오고 싶으면 xml에 이름을 표시할 textview를 추가하고
//        // 아래 loadUserProfile()을 호출
//    }
//
//    // Retrofit을 이용해 서버의 'getDiagnosisHistory' API에 데이터 요청을 보냄.
//    private fun loadRecentDiagnosis(recyclerView: RecyclerView) {
//        RetrofitClient.service.getDiagnosisHistory().enqueue(object : Callback<List<DiagnosisRecord>> {
//            // 서버로부터 응답이 돌아왔을 때 실행되는 구역
//            override fun onResponse(call: Call<List<DiagnosisRecord>>?, response: Response<List<DiagnosisRecord>>?) {
//                if (response.isSuccessful) {
//                    val records = response.body() ?: return
//
//                    // 핵심: 날짜 내림차순 정렬 후 상위 3개 추출
//                    val recentThree = records.sortedByDescending { it.date }.take(3)
//
//                    // 어댑터 연결 (아이템 디자인 적용)
//                    recyclerView.adapter = MedicalRecordAdapter(recentThree)
//                }
//            }
//
//            override fun onFailure(call: Call<List<DiagnosisRecord>>, t: Throwable) {
//                Log.e("MyPage", "데이터 로드 실패: ${t.message}")
//            }
//        })
//    }
//    private fun performLogout() {
//        // 로컬 토큰 삭제 로직
//        Toast.makeText(this, "로그아웃 되었습니다.", Toast.LENGTH_SHORT).show()
//        val intent = Intent(this, LoginActivity::class.java)
//        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
//        startActivity(intent)
//        finish()
//    }
//    // 회원 탈퇴 팝업
//    private fun showWithdrawDialog() {
//        AlertDialog.Builder(this)
//            .setTitle("회원 탈퇴")
//            .setMessage("정말로 탈퇴하시겠습니까?")
//            .setPositiveButton("예" ) {_, _ ->
//                 withdrawFormServer() // "예"를 누르면 실제 서버 통신 시작
//            }
//            .setNegativeButton("아니요", null)
//            .show()
//    }
//    // 실제 서버 통신 (Retrofit 호출)
//    private fun withdrawFormServer() {
//        //RetrofitClient.service를 통해 ApiService의 withdrawUser() 호출
//        RetrofitClient.service.withdrawUser().enqueue(object : Callback<Void> {
//            override fun onResponse(call: Call<Void?>?, response: Response<Void?>) {
//                if (response.isSuccessful) {
//                    // 성공(HTTP 200~299)
//                    Log.d("MyPage", "탈퇴 성공")
//                    Toast.makeText(this@MyPageActivity, "회원 탈퇴가 완료되었습니다.", Toast.LENGTH_SHORT)
//                        .show()
//                    // 탈퇴 후 로그인 화면으로 이동
//                    val intent = Intent(this@MyPageActivity, LoginActivity::class.java)
//                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
//                    startActivity(intent)
//                } else {
//                    // 서버 에러 (400, 401, 500 등)
//                }
//            }
//
//            override fun onFailure(call: Call<Void?>?, t: Throwable) {
//                // 네트워크 오류 (서버 꺼짐 등)
//                Log.e("MyPaqge", "네트워크 오류: ${t.message}")
//                Toast.makeText(this@MyPageActivity, "서버 연결 실패", Toast.LENGTH_SHORT).show()
//            }
//        })
//    }
}
