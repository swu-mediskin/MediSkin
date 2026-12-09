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
    @SerializedName("file_path")
    val filePath: String,
    @SerializedName("user_email")
    val userEmail: String
)

// 개별 채팅 메시지
data class ChatMessage(
    val role: String,
    val text: String
)

// Gemini 문진 요청 데이터 (schemas.py DiagnosisRequest 기준)
data class DiagnosisRequest(
    val messages: List<ChatMessage>,
    val age: Int? = null,
    val gender: String? = "미상",
    @SerializedName("image_id")
    val imageId: Int
)

// Gemini 문진 최종 추출 데이터 (schemas.py ExtractedMedicalData 기준)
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

// AI 서버(/predict) 예측 결과 (schemas.py PredictionResult 기준)
data class PredictionResult(
    val prediction: String,
    @SerializedName("prediction_name")
    val predictionName: String,
    val confidence: Double,
    @SerializedName("all_probabilities")
    val allProbabilities: Map<String, Double>
)

// /api/diagnose 응답 데이터 (schemas.py DiagnosisResponse 기준)
data class DiagnosisResponse(
    val reply: String,
    @SerializedName("is_complete")
    val isComplete: Boolean,
    @SerializedName("extracted_data")
    val extractedData: ExtractedMedicalData?,
    val prediction: PredictionResult? = null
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
    val smoke: Boolean?,
    val drink: Boolean?,
    val pesticide: Boolean?,
    @SerializedName("skin_cancer_history")
    val skinCancerHistory: Boolean?,
    @SerializedName("cancer_history")
    val cancerHistory: Boolean?,
    val fitspatrick: String?,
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
    val fitspatrick: String?,
    @SerializedName("age")
    val age: Int
)

interface ApiService {
    @POST("/signup")
    fun registerUser(@Body request: RegisterRequest): Call<RegisterResponse>

    @POST("/login")
    fun loginUser(@Body request: LoginRequest): Call<LoginResponse>

    @DELETE("/withdraw")
    fun withdrawUser(@Header("Authorization") token: String): Call<Void>

    @GET("/users/me")
    fun getUserProfile(@Header("Authorization") token: String): Call<UserProfileResponse>

    @PATCH("/users/me")
    fun updateUserProfile(
        @Header("Authorization") token: String,
        @Body request: UpdateProfileRequest
    ): Call<UpdateProfileResponse>

    // 1. 이미지 업로드 (/upload-skin-image) -> image_id 반환
    @Multipart
    @POST("/upload-skin-image")
    fun uploadSkinImage(
        @Header("Authorization") token: String,
        @Part file: MultipartBody.Part
    ): Call<UploadSkinResponse>

    @Multipart
    @POST("/upload-skin")
    fun uploadSkinAndDiagnose(
        @Header("Authorization") token: String,
        @Part file: MultipartBody.Part,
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

    @POST("/user/metadata/basic")
    fun saveBasicMetadata(
        @Header("Authorization") token: String,
        @QueryMap options: Map<String, String>
    ): Call<SaveBasicMetadataResponse>

    @GET("/user/metadata/basic")
    fun getBasicMetadata(
        @Header("Authorization") token: String
    ): Call<GetBasicMetadataResponse>

    @PATCH("/user/metadata/basic")
    fun updateBasicMetadata(
        @Header("Authorization") token: String,
        @QueryMap options: Map<String, String>
    ): Call<UpdateBasicMetadataResponse>

    @POST("/api/extract-metadata")
    fun extractMetadata(
        @Body request: NaturalLanguageInput
    ): Call<ExtractedMetadataResponse>

    // 2. Gemini 문진 + AI 진단 (/api/diagnose)
    @POST("/api/diagnose")
    fun sendDiagnosisMessage(
        @Body request: DiagnosisRequest
    ): Call<DiagnosisResponse>
}