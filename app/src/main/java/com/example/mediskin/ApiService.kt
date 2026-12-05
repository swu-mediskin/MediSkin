package com.example.mediskin

import com.google.gson.annotations.SerializedName
import okhttp3.MultipartBody
import retrofit2.Call

import retrofit2.http.*

data class RegisterRequest(
    val name: String,
    val birth_year: Int,
    val gender: String,
    val email: String,
    val password: String
)
data class RegisterResponse(
    val id: Int?,
    val email: String,
    val name: String,
    val birth_year: Int,
    val gender: String
)
data class LoginRequest(
    val email: String,
    val password: String
)
data class LoginResponse(
    @SerializedName("access_token")
    val accessToken: String,
    @SerializedName("token_type")
    val tokenType: String,
    @SerializedName("name")
    val name: String
)
data class UserProfileResponse(
    val id: Int?,
    val name: String,
    val email: String,
    val birth_year: Int,
    val gender: String
)
data class UpdateProfileRequest(
    val name: String?,
    val birth_year: Int?,
    val gender: String
)
data class UpdateProfileResponse(
    val message: String
)
data class UploadSkinResponse(
    val message: String,
    @SerializedName("image_id")
    val imageId: Int,
    val file_path: String,
    val user_email: String
)
// 개별 채팅 메시지
data class ChatMessage(
    val role: String,
    val text: String
)
// Gemini 문진 요청 데이터
data class DiagnosisRequest(
    val messages: List<ChatMessage>,
    val age: Int? = null,
    val gender: String? = "미상",

    @SerializedName("image_id")
    val imageId: Int
)
// Gemini 문진 최종 추출 데이터
data class ExtractedMedicalData(
    val age: Int?,
    val gender: String?,
    val region: String?,
    val smoke: Boolean?,
    val drink: Boolean?,
    val itch: Boolean?,
    val pain: Boolean?,
    val growth: Boolean?,

    @SerializedName("clinical_prompt")
    val clinicalPrompt: String
)
// Gemini 문진 응답 데이터
data class ChatResponse(
    val reply: String,
    @SerializedName("is_complete")
    val isComplete: Boolean,
    @SerializedName("extracted_data")
    val extractedData: ExtractedMedicalData?
)
data class UploadSkinAndDiagnoseResponse(
    @SerializedName("message")
    val message: String,
    @SerializedName("diagnosis_id")
    val diagnosisId: Int,
    @SerializedName("result")
    val result: AIResult?
)
data class AIResult(
    @SerializedName("prediction")
    val prediction: String?,
    @SerializedName("confidence")
    val confidence: Double?
)
data class NaturalLanguageInput(
    val text: String
)
data class ExtractedMetadataResponse(
    @SerializedName("age")
    val age: Int?,
    @SerializedName("gender")
    val gender: String?,
    @SerializedName("region")
    val region: String?,
    @SerializedName("smoke")
    val smoke: Boolean?

)
data class ProcessTextRequest(
    @SerializedName("description_text")
    val descriptionText: String

)
data class GetBasicMetadataResponse(
    val smoke: Boolean?,     // null 그대로 유지
    val drink: Boolean?,
    val pesticide: Boolean?,
    val skinCancerHistory: Boolean?,
    val cancerHistory: Boolean?,
    val fitspatrick: Float,
    val age: Int
)
data class SaveBasicMetadataResponse(
    @SerializedName("message")
    val message: String
)
data class UpdateBasicMetadataResponse(
    @SerializedName("message")
    val message: String,
    @SerializedName("updated_data")
    val updatedData: BasicMetadataDetail
)
data class BasicMetadataDetail(
    @SerializedName("smoke")
    val smoke: Boolean?,
    @SerializedName("drink")
    val drink: Boolean?,
    @SerializedName("pesticide")
    val pesticide: Boolean?,
    @SerializedName("skin_cancer_history")
    val skinCancerHistory: Boolean?,
    @SerializedName("cancer_history")
    val cancerHistory: Boolean?,
    @SerializedName("fitspatrick")
    val fitspatrick: Double,
    @SerializedName("age")
    val age: Int
)
interface ApiService {
    // 회원가입
    @POST("/signup")
    fun registerUser(@Body request: RegisterRequest): Call<RegisterResponse>
    // 로그인
    @POST("/login")
    fun loginUser(@Body request: LoginRequest): Call<LoginResponse>
    // 회원탈퇴
    @DELETE("/withdraw")
    fun withdrawUser(@Header("Authorization") token: String): Call<Void>
    // 내 정보 조회
    @GET("/users/me")
    fun getUserProfile(@Header("Authorization") token: String): Call<UserProfileResponse>
    // 내 정보 수정
    @PATCH("/users/me")
    fun updateUserProfile(
        @Header("Authorization") token: String,
        @Body request: UpdateProfileRequest
    ): Call<UpdateProfileResponse>
    // ── 이미지 단순 저장 (/upload-skin-image) ──────────────────
    @Multipart
    @POST("/upload-skin-image")
    fun uploadSkinImage(
        @Header("Authorization") token: String,
        @Part file: MultipartBody.Part
    ): Call<UploadSkinResponse>
    // ── 이미지 + AI 진단 (/upload-skin) ───────────────────────
    @Multipart
    @POST("/upload-skin")
    fun uploadSkinAndDiagnose(
        @Header("Authorization") token: String,
        @Part   file: MultipartBody.Part,
        @Query("age") age: Int = 0,
        @Query("region") region: String = "FACE",
        @Query("diameter_1") diameter1: Float = 0f,
        @Query("diameter_2") diameter2: Float = 0f,
        @Query("itch") itch: Boolean = false,
        @Query("grew") grew: Boolean = false,
        @Query("hurt") hurt: Boolean = false,
        @Query("changed") changed: Boolean = false,
        @Query("bleed") bleed: Boolean = false,
        @Query("elevation") elevation: Boolean = false
    ): Call<UploadSkinAndDiagnoseResponse>
    // ── 기본 메타데이터 최초 저장 (POST /user/metadata/basic) ──
    @POST("/user/metadata/basic")
    fun saveBasicMetadata(
        @Header("Authorization") token: String,
        @QueryMap options: Map<String, String>
    ): Call<SaveBasicMetadataResponse>
    // ── 기본 메타데이터 조회 (GET /user/metadata/basic) ────────
    @GET("/user/metadata/basic")
    fun getBasicMetadata(
        @Header("Authorization") token: String
    ): Call<GetBasicMetadataResponse>
    // ── 기본 메타데이터 수정 (PATCH /user/metadata/basic) ──────
    @PATCH("/user/metadata/basic")
    fun updateBasicMetadata(
        @Header("Authorization") token: String,
        @QueryMap options: Map<String, String>
    ): Call<UpdateBasicMetadataResponse>
    // 자연어 메타데이터 추출
    @POST("/api/extract-metadata")
    fun extractMetadata(
        @Body request: NaturalLanguageInput
    ): Call<ExtractedMetadataResponse>
    // Gemini 문진 API
    @POST("/api/diagnose")
    fun sendDiagnosisMessage(
        @Body request: DiagnosisRequest
    ): Call<ChatResponse>
}
