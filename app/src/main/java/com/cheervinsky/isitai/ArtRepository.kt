package com.cheervinsky.isitai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

object ArtRepository {
    // Try with .json extension first, fallback to without extension
    private const val JSON_URL = "https://raw.githubusercontent.com/itmaryna/isitai_warehouse-/main/artlist.json"
    private const val JSON_URL_FALLBACK = "https://raw.githubusercontent.com/itmaryna/isitai_warehouse-/main/artlist"
    private val client = OkHttpClient()
    private val json = Json { 
        ignoreUnknownKeys = true
        isLenient = true
    }
    
    suspend fun fetchArtList(): Result<ArtListResponse> = withContext(Dispatchers.IO) {
        // Try primary URL first
        var result = fetchFromUrl(JSON_URL)
        
        // If failed, try fallback URL
        if (result.isFailure) {
            android.util.Log.d("ArtRepository", "Primary URL failed, trying fallback...")
            result = fetchFromUrl(JSON_URL_FALLBACK)
        }
        
        result
    }
    
    private suspend fun fetchFromUrl(url: String): Result<ArtListResponse> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(url)
                .build()
            
            val response = client.newCall(request).execute()
            
            if (!response.isSuccessful) {
                android.util.Log.e("ArtRepository", "HTTP error from $url: ${response.code} - ${response.message}")
                return@withContext Result.failure(
                    IOException("Failed to fetch art list: ${response.code} - ${response.message}")
                )
            }
            
            val jsonString = response.body?.string()
                ?: return@withContext Result.failure(IOException("Empty response body"))
            
            android.util.Log.d("ArtRepository", "JSON received from $url: ${jsonString.take(200)}...")
            
            val artList = json.decodeFromString<ArtListResponse>(jsonString)
            android.util.Log.d("ArtRepository", "Successfully parsed ${artList.items.size} items")
            Result.success(artList)
        } catch (e: Exception) {
            android.util.Log.e("ArtRepository", "Error fetching from $url", e)
            Result.failure(e)
        }
    }
    
    fun convertToImagePairs(artList: ArtListResponse): List<ImagePair> {
        val baseUrl = artList.baseReleaseUrl ?: ""
        return artList.items.mapNotNull { item ->
            // Only include items that have both links
            if (item.aiLink.isNotBlank() && item.artLink.isNotBlank()) {
                // If links are relative, prepend baseReleaseUrl; if absolute, use as-is
                val aiUrl = if (item.aiLink.startsWith("http://") || item.aiLink.startsWith("https://")) {
                    item.aiLink
                } else {
                    baseUrl + item.aiLink
                }
                val realUrl = if (item.artLink.startsWith("http://") || item.artLink.startsWith("https://")) {
                    item.artLink
                } else {
                    baseUrl + item.artLink
                }
                
                android.util.Log.d("ArtRepository", "Image URLs - AI: $aiUrl, Real: $realUrl")
                
                ImagePair(
                    aiImageUrl = aiUrl,
                    realImageUrl = realUrl,
                    name = item.artName
                )
            } else {
                android.util.Log.w("ArtRepository", "Skipping item ${item.artName} - missing links")
                null
            }
        }
    }
}

