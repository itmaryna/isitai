package com.cheervinsky.isitai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

object ArtRepository {
    private const val JSON_URL = "https://raw.githubusercontent.com/itmaryna/isitai_warehouse-/main/artlist"
    private val client = OkHttpClient()
    private val json = Json { ignoreUnknownKeys = true }
    
    suspend fun fetchArtList(): Result<ArtListResponse> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(JSON_URL)
                .build()
            
            val response = client.newCall(request).execute()
            
            if (!response.isSuccessful) {
                return@withContext Result.failure(
                    IOException("Failed to fetch art list: ${response.code}")
                )
            }
            
            val jsonString = response.body?.string()
                ?: return@withContext Result.failure(IOException("Empty response body"))
            
            val artList = json.decodeFromString<ArtListResponse>(jsonString)
            Result.success(artList)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    fun convertToImagePairs(artList: ArtListResponse): List<ImagePair> {
        return artList.items.map { item ->
            ImagePair(
                aiImageUrl = item.aiLink,
                realImageUrl = item.artLink,
                name = item.artName
            )
        }
    }
}

