package com.example.data

import android.content.SharedPreferences
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.util.UUID

@JsonClass(generateAdapter = true)
data class MasjidPreset(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val fajrJamaat: String = "",
    val dhuhrJamaat: String = "",
    val asrJamaat: String = "",
    val maghribJamaat: String = "",
    val ishaJamaat: String = ""
) {
    fun jamaatForPrayer(prayerName: String): String {
        return when (prayerName) {
            "Fajr" -> fajrJamaat
            "Dhuhr" -> dhuhrJamaat
            "Asr" -> asrJamaat
            "Maghrib" -> maghribJamaat
            "Isha" -> ishaJamaat
            else -> ""
        }.trim()
    }
}

class MasjidPresetRepository(private val prefs: SharedPreferences) {
    companion object {
        private const val KEY_PRESETS_JSON = "masjid_presets_json"
        private const val KEY_SELECTED_PRESET_ID = "selected_masjid_preset_id"
    }

    private val moshi = Moshi.Builder().build()
    private val listType = Types.newParameterizedType(List::class.java, MasjidPreset::class.java)
    private val adapter = moshi.adapter<List<MasjidPreset>>(listType)

    fun loadPresets(): List<MasjidPreset> {
        val raw = prefs.getString(KEY_PRESETS_JSON, null) ?: return emptyList()
        return try {
            adapter.fromJson(raw) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun savePresets(presets: List<MasjidPreset>) {
        val json = adapter.toJson(presets)
        prefs.edit().putString(KEY_PRESETS_JSON, json).apply()
    }

    fun loadSelectedPresetId(): String? {
        return prefs.getString(KEY_SELECTED_PRESET_ID, null)?.takeIf { it.isNotBlank() }
    }

    fun saveSelectedPresetId(presetId: String?) {
        val editor = prefs.edit()
        if (presetId.isNullOrBlank()) {
            editor.remove(KEY_SELECTED_PRESET_ID)
        } else {
            editor.putString(KEY_SELECTED_PRESET_ID, presetId)
        }
        editor.apply()
    }
}
