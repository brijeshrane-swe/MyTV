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

    fun getWebsites(): List<WebsiteEntry> {
        val raw = prefs.getString("websites", "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split("###").mapNotNull {
            val parts = it.split("|||")
            if (parts.size == 2) WebsiteEntry(parts[0], parts[1]) else null
        }
    }

    fun saveWebsites(list: List<WebsiteEntry>) {
        val serialized = list.joinToString("###") { "${it.title}|||${it.url}" }
        prefs.edit { putString("websites", serialized) }
    }
}
