package com.mrappmaker.mytv.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "website_entries")
data class WebsiteEntry(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val url: String
)
