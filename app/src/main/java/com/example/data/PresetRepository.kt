package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class PresetRepository(private val presetDao: PresetDao) {
    val allPresets: Flow<List<PresetEntity>> = presetDao.getAllPresets()

    suspend fun insertPreset(preset: PresetEntity): Long {
        return presetDao.insertPreset(preset)
    }

    suspend fun deletePreset(preset: PresetEntity) {
        presetDao.deletePreset(preset)
    }

    suspend fun deletePresetById(id: Int) {
        presetDao.deletePresetById(id)
    }

    suspend fun checkAndPrepopulate() {
        try {
            val current = allPresets.first()
            if (current.isEmpty()) {
                val defaults = listOf(
                    PresetEntity(
                        id = 1,
                        name = "Flat (Default)",
                        band31 = 0f, band62 = 0f, band125 = 0f, band250 = 0f, band500 = 0f,
                        band1000 = 0f, band2000 = 0f, band4000 = 0f, band8000 = 0f, band16000 = 0f,
                        preamp = 0f, isCustom = false
                    ),
                    PresetEntity(
                        id = 2,
                        name = "Super Bass Boost",
                        band31 = 7.5f, band62 = 9.0f, band125 = 6.0f, band250 = 3.5f, band500 = 0f,
                        band1000 = -1.5f, band2000 = -2.0f, band4000 = 0f, band8000 = 2.0f, band16000 = 3.5f,
                        preamp = 1.0f, isCustom = false
                    ),
                    PresetEntity(
                        id = 3,
                        name = "Vocal Clarity",
                        band31 = -3.0f, band62 = -2.0f, band125 = 0f, band250 = 1.5f, band500 = 3.0f,
                        band1000 = 5.0f, band2000 = 4.5f, band4000 = 2.5f, band8000 = 1.0f, band16000 = 0f,
                        preamp = 0f, isCustom = false
                    ),
                    PresetEntity(
                        id = 4,
                        name = "Electronic & Dance",
                        band31 = 5.0f, band62 = 6.5f, band125 = 4.0f, band250 = 0f, band500 = -2.0f,
                        band1000 = 0.5f, band2000 = 2.0f, band4000 = 3.5f, band8000 = 5.0f, band16000 = 6.0f,
                        preamp = -1.0f, isCustom = false
                    ),
                    PresetEntity(
                        id = 5,
                        name = "Acoustic Soft",
                        band31 = 2.0f, band62 = 3.0f, band125 = 1.5f, band250 = 0.5f, band500 = 1.0f,
                        band1000 = 1.5f, band2000 = 2.5f, band4000 = 3.0f, band8000 = 2.0f, band16000 = 1.0f,
                        preamp = 0f, isCustom = false
                    ),
                    PresetEntity(
                        id = 6,
                        name = "Bose Studio Signature",
                        band31 = 4.0f, band62 = 3.0f, band125 = 1.5f, band250 = -1.0f, band500 = -2.5f,
                        band1000 = 1.0f, band2000 = 3.0f, band4000 = 4.0f, band8000 = 3.5f, band16000 = 5.0f,
                        preamp = 2.0f, isCustom = false
                    )
                )
                for (preset in defaults) {
                    presetDao.insertPreset(preset)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
