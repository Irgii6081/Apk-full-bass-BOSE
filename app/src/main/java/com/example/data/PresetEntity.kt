package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "presets")
data class PresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val band31: Float = 0f,
    val band62: Float = 0f,
    val band125: Float = 0f,
    val band250: Float = 0f,
    val band500: Float = 0f,
    val band1000: Float = 0f,
    val band2000: Float = 0f,
    val band4000: Float = 0f,
    val band8000: Float = 0f,
    val band16000: Float = 0f,
    val preamp: Float = 0f,
    val isCustom: Boolean = true
)
