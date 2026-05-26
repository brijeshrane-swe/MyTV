package com.mrappmaker.mytv.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs: SharedPreferences = context.getSharedPreferences("mytv_prefs", Context.MODE_PRIVATE)

    fun getTvIp(): String {
        return prefs.getString("tv_ip", "192.168.0.200") ?: "192.168.0.200"
    }

    fun saveTvIp(ip: String) {
        prefs.edit { putString("tv_ip", ip) }
    }
}
