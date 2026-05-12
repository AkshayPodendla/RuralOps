package com.example.ro.api

import com.google.gson.annotations.SerializedName
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

interface WorkerCleanlinessApi {

    @Multipart
    @POST("predict")
    suspend fun predictCleanliness(
        @Part image: MultipartBody.Part
    ): Response<WorkerCleanlinessResponse>
}

data class WorkerCleanlinessResponse(
    @SerializedName("prediction")
    val prediction: String? = null,

    @SerializedName("class")
    val classLabel: String? = null,

    @SerializedName("label")
    val label: String? = null,

    @SerializedName("result")
    val result: String? = null,

    @SerializedName("status")
    val status: String? = null,

    val confidence: Double? = null,

    @SerializedName("confidence_score")
    val confidenceScore: Double? = null
) {
    fun predictionLabel(): String? {
        return prediction ?: classLabel ?: label ?: result ?: status
    }

    fun confidenceValue(): Double? {
        return confidence ?: confidenceScore
    }
}
