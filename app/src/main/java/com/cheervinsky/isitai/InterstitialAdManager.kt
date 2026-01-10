package com.cheervinsky.isitai

import android.content.Context
import android.content.SharedPreferences
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback

object InterstitialAdManager {
    private const val PREFS_NAME = "interstitial_ad_prefs"
    private const val KEY_CONTINUE_COUNT = "continue_count"
    private const val INTERSTITIAL_SHOW_INTERVAL = 20 // Show ad every 20 continues
    
    private const val INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-9720598880619526/9297271983"
    
    private var interstitialAd: InterstitialAd? = null
    
    /**
     * Get the current continue count
     */
    fun getContinueCount(context: Context): Int {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_CONTINUE_COUNT, 0)
    }
    
    /**
     * Increment continue count and check if we should show ad
     * Returns true if ad should be shown
     */
    fun incrementContinueCount(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val currentCount = prefs.getInt(KEY_CONTINUE_COUNT, 0)
        val newCount = currentCount + 1
        
        prefs.edit().putInt(KEY_CONTINUE_COUNT, newCount).apply()
        
        // Show ad every INTERSTITIAL_SHOW_INTERVAL times
        return newCount % INTERSTITIAL_SHOW_INTERVAL == 0
    }
    
    /**
     * Load interstitial ad
     */
    fun loadInterstitialAd(context: Context) {
        val adRequest = AdRequest.Builder().build()
        
        InterstitialAd.load(
            context,
            INTERSTITIAL_AD_UNIT_ID,
            adRequest,
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitialAd = ad
                    android.util.Log.d("InterstitialAdManager", "Interstitial ad loaded")
                }
                
                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitialAd = null
                    android.util.Log.e("InterstitialAdManager", "Interstitial ad failed to load: ${error.message}")
                }
            }
        )
    }
    
    /**
     * Show interstitial ad if loaded and should be shown
     * Returns true if ad was shown, false otherwise
     */
    fun showInterstitialAd(context: Context, onAdDismissed: () -> Unit): Boolean {
        val ad = interstitialAd
        if (ad != null) {
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    interstitialAd = null
                    // Load next ad
                    loadInterstitialAd(context)
                    onAdDismissed()
                }
                
                override fun onAdFailedToShowFullScreenContent(error: com.google.android.gms.ads.AdError) {
                    interstitialAd = null
                    // Load next ad
                    loadInterstitialAd(context)
                    onAdDismissed()
                }
                
                override fun onAdShowedFullScreenContent() {
                    // Ad is showing
                }
            }
            
            ad.show(context as android.app.Activity)
            return true
        } else {
            // Ad not loaded, load it for next time
            loadInterstitialAd(context)
            onAdDismissed()
            return false
        }
    }
}


