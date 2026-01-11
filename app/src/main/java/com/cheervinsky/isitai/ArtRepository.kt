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
    
    // Video list URLs - separate file for videos
    private const val VIDEO_JSON_URL = "https://raw.githubusercontent.com/itmaryna/isitai_warehouse-/main/videolist.json"
    private const val VIDEO_JSON_URL_FALLBACK = "https://raw.githubusercontent.com/itmaryna/isitai_warehouse-/main/videolist"
    
    // Audio list URLs - separate file for audio
    private const val AUDIO_JSON_URL = "https://raw.githubusercontent.com/itmaryna/isitai_warehouse-/main/audiolist.json"
    private const val AUDIO_JSON_URL_FALLBACK = "https://raw.githubusercontent.com/itmaryna/isitai_warehouse-/main/audiolist"
    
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
    
    suspend fun fetchVideoList(): Result<ArtListResponse> = withContext(Dispatchers.IO) {
        // Try primary video URL first
        var result = fetchFromUrl(VIDEO_JSON_URL)
        
        // If failed, try fallback URL
        if (result.isFailure) {
            android.util.Log.d("ArtRepository", "Primary video URL failed, trying fallback...")
            result = fetchFromUrl(VIDEO_JSON_URL_FALLBACK)
        }
        
        // If both video URLs failed, try fetching from artlist and filter for videos
        if (result.isFailure) {
            android.util.Log.d("ArtRepository", "Video list URLs failed, trying to extract videos from artlist...")
            val artListResult = fetchArtList()
            artListResult.onSuccess { artList ->
                // Filter artlist to only include video items (.mp4)
                val videoItems = artList.items.filter { item ->
                    val aiIsVideo = item.aiLink.lowercase().endsWith(".mp4")
                    val realIsVideo = item.artLink.lowercase().endsWith(".mp4")
                    aiIsVideo && realIsVideo
                }
                if (videoItems.isNotEmpty()) {
                    android.util.Log.d("ArtRepository", "Found ${videoItems.size} video items in artlist")
                    val videoArtList = artList.copy(items = videoItems)
                    result = Result.success(videoArtList)
                } else {
                    android.util.Log.d("ArtRepository", "No video items found in artlist")
                }
            }
        }
        
        result
    }
    
    suspend fun fetchAudioList(): Result<ArtListResponse> = withContext(Dispatchers.IO) {
        // Try primary audio URL first
        var result = fetchFromUrl(AUDIO_JSON_URL)
        
        // If failed, try fallback URL
        if (result.isFailure) {
            android.util.Log.d("ArtRepository", "Primary audio URL failed, trying fallback...")
            result = fetchFromUrl(AUDIO_JSON_URL_FALLBACK)
        }
        
        // If both audio URLs failed, try fetching from artlist and filter for audio
        if (result.isFailure) {
            android.util.Log.d("ArtRepository", "Audio list URLs failed, trying to extract audio from artlist...")
            val artListResult = fetchArtList()
            artListResult.onSuccess { artList ->
                // Filter artlist to only include audio items (.mp3)
                val audioItems = artList.items.filter { item ->
                    val aiIsAudio = item.aiLink.lowercase().endsWith(".mp3")
                    val realIsAudio = item.artLink.lowercase().endsWith(".mp3")
                    aiIsAudio && realIsAudio
                }
                if (audioItems.isNotEmpty()) {
                    android.util.Log.d("ArtRepository", "Found ${audioItems.size} audio items in artlist")
                    val audioArtList = artList.copy(items = audioItems)
                    result = Result.success(audioArtList)
                } else {
                    android.util.Log.d("ArtRepository", "No audio items found in artlist")
                }
            }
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
            // Only include items that have both links and are NOT videos (.mp4) or audio (.mp3)
            if (item.aiLink.isNotBlank() && item.artLink.isNotBlank()) {
                val aiUrlLower = item.aiLink.lowercase()
                val realUrlLower = item.artLink.lowercase()
                
                // Skip if either link is a video (.mp4) - safety check even though videos should be in separate file
                if (aiUrlLower.endsWith(".mp4") || realUrlLower.endsWith(".mp4")) {
                    android.util.Log.d("ArtRepository", "Skipping video item in artlist: ${item.artName}")
                    return@mapNotNull null
                }
                
                // Skip if either link is an audio file (.mp3) - audio files should only be used in audio games
                if (aiUrlLower.endsWith(".mp3") || realUrlLower.endsWith(".mp3")) {
                    android.util.Log.d("ArtRepository", "Skipping audio item in artlist: ${item.artName}")
                    return@mapNotNull null
                }
                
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
    
    fun convertToVideoPairs(videoList: ArtListResponse): List<ImagePair> {
        val baseUrl = videoList.baseReleaseUrl ?: ""
        return videoList.items.mapNotNull { item ->
            // Only include items that have both links and ARE videos (.mp4)
            if (item.aiLink.isNotBlank() && item.artLink.isNotBlank()) {
                val aiUrlLower = item.aiLink.lowercase()
                val realUrlLower = item.artLink.lowercase()
                
                // Only include if both links are videos (.mp4)
                if (!aiUrlLower.endsWith(".mp4") || !realUrlLower.endsWith(".mp4")) {
                    android.util.Log.d("ArtRepository", "Skipping non-video item in videolist: ${item.artName}")
                    return@mapNotNull null
                }
                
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
                
                android.util.Log.d("ArtRepository", "Video URLs - AI: $aiUrl, Real: $realUrl")
                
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
    
    fun convertToAudioPairs(artList: ArtListResponse): List<ImagePair> {
        val baseUrl = artList.baseReleaseUrl ?: ""
        return artList.items.mapNotNull { item ->
            // Only include items that have both links and ARE audio files (.mp3)
            if (item.aiLink.isNotBlank() && item.artLink.isNotBlank()) {
                val aiUrlLower = item.aiLink.lowercase()
                val realUrlLower = item.artLink.lowercase()
                
                // Only include if both links are audio files (.mp3)
                if (!aiUrlLower.endsWith(".mp3") || !realUrlLower.endsWith(".mp3")) {
                    android.util.Log.d("ArtRepository", "Skipping non-audio item: ${item.artName}")
                    return@mapNotNull null
                }
                
                // Check if filenames start with ai_ and real_ prefixes
                val aiFileName = aiUrlLower.substringAfterLast("/")
                val realFileName = realUrlLower.substringAfterLast("/")
                
                if (!aiFileName.startsWith("ai_") || !realFileName.startsWith("real_")) {
                    android.util.Log.d("ArtRepository", "Skipping audio item without proper prefixes: ${item.artName}")
                    return@mapNotNull null
                }
                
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
                
                android.util.Log.d("ArtRepository", "Audio URLs - AI: $aiUrl, Real: $realUrl")
                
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

