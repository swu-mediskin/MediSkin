package com.example.mediskin

import com.example.mediskin.HelloResponse
import okhttp3.MultipartBody
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PATCH
import retrofit2.http.Part

//서버로 보낼 '회원가입 주머니' 데이터 모델
data class SignUpRequest(
    val name: String,
    val birthYear: Int,
    val gender: String,
    val email: String,
    val password: String,
    val passwordConfirm: String
)
//서버에서 보내주는 응답을 담는 모델 (기존에 있던 HelloResponse와 비슷한 역할)
//만약 서버가 회원가입 성공 시 메시지를 보내준다면 아래처럼 정의
data class RegisterResponse(
    val message: String
)

// 서버로 보낼 '로그인' 데이터 주머니
data class LoginRequest(
    val email: String,
    val password: String
)

// 서버가 로그인을 성공시킨 후 돌려주는 '응답' 주머니
data class LoginResponse(
    val message: String,
    val name: String
)

// 서버에서 "내 정보 좀 보내줘"라고 했을 때 받는 데이터 주머니
data class UserProfileResponse(
    val name: String,
    val email: String,
    val birthYear: Int,
    val gender: String
)

// 서버에 "내 정보 중 이거 수정해줘" 라고 보낼 요청 주머니
data class UpdateProfileRequest(
    val name: String?,
    val birthYear: Int?,
    val gender: String
)

// 수정을 마치고 서버가 잘 됐다고 알려주는 '응답' 주머니
data class UpdateProfileResponse(
    val message: String
)

interface ApiService {
    @GET("/")
    @Multipart
    @POST("/upload-diagnosis") // FastAPI 서버의 주소와 맞춰야 함
    fun uploadDiagnosisImage(
        @Part file: MultipartBody.Part
    ): Call<Void>  // 응답으로 받을 게 없다면 Void, 결과값이 있다면 Response 모델 사용

    //실제 회원가입 데이터를 FastAPI의 signup 경로로 보내는 함수
    fun getHello(): Call<HelloResponse>
    // 회원가입
    @POST("/api/v1/auth/signup")
    fun registerUser(@Body request: SignUpRequest): Call<RegisterResponse>
    // 로그인
    @POST("/api/v1/auth/login")
    fun loginUser(@Body request: LoginRequest): Call<LoginResponse>
    // 회원 탈퇴
    @DELETE("/api/v1/user/profile")
    fun withdrawUser(): Call<Void> //서버에 회원 탈퇴를 요청하되, 서버로부터 특별한 데이터(Body)를 돌려받지 않겠다.
    // 내 정보 조회
    @GET("/api/v1/user/profile")
    fun getUserProfile(): Call<UserProfileResponse>
    //내 정보 수정
    @PATCH("/api/v1/user/profile")
    fun updateUserProfile(@Body request: UpdateProfileRequest): Call<UpdateProfileResponse>
    // MedGemma 리포트 요청
    // 진단 기록 목록 조회
    // 진단 기록 상세 조회
    // 질환 설명 데이터 조회

}
