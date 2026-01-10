package com.cheervinsky.isitai

import android.content.Context
import android.content.SharedPreferences

object OnboardingManager {
    private const val PREFS_NAME = "onboarding_prefs"
    private const val KEY_ONBOARDING_SHOWN = "onboarding_shown"
    
    /**
     * Check if onboarding has been shown before
     */
    fun isOnboardingShown(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_ONBOARDING_SHOWN, false)
    }
    
    /**
     * Alias for isOnboardingShown for backward compatibility
     */
    fun hasSeenOnboarding(context: Context): Boolean = isOnboardingShown(context)
    
    /**
     * Mark onboarding as shown
     */
    fun setOnboardingShown(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_ONBOARDING_SHOWN, true).apply()
    }
}

