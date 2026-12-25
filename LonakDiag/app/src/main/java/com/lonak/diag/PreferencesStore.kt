package com.lonak.diag

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object PreferencesStore {
    private const val PREF_NAME = "lonak_diag_prefs"

    fun loadSettings(context: Context): AppSettings {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return AppSettings(
            paramFontColor = sp.getLong("paramFontColor", 0xFFE6EDF3L),
            ecuValueColor = sp.getLong("ecuValueColor", 0xFF00E676L),
            standardValueColor = sp.getLong("standardValueColor", 0xFF40C4FFL),
            fontSizeSp = sp.getFloat("fontSizeSp", 14f),
            fullScreen = sp.getBoolean("fullScreen", true),
            selectedProtocol = sp.getString("selectedProtocol", "ATSP0") ?: "ATSP0"
        )
    }

    fun saveSettings(context: Context, s: AppSettings) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putLong("paramFontColor", s.paramFontColor)
            .putLong("ecuValueColor", s.ecuValueColor)
            .putLong("standardValueColor", s.standardValueColor)
            .putFloat("fontSizeSp", s.fontSizeSp)
            .putBoolean("fullScreen", s.fullScreen)
            .putString("selectedProtocol", s.selectedProtocol)
            .apply()
    }

    fun loadStringList(context: Context, key: String, fallback: List<String>): List<String> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getString(key, null)
            ?: return fallback
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { arr.getString(it) }
        } catch (_: Exception) {
            fallback
        }
    }

    fun saveStringList(context: Context, key: String, values: List<String>) {
        val arr = JSONArray()
        values.forEach { arr.put(it) }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putString(key, arr.toString())
            .apply()
    }

    fun loadWifiConfig(context: Context): Pair<String, Int> {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val ip = sp.getString("wifiIp", "192.168.0.10") ?: "192.168.0.10"
        val port = sp.getInt("wifiPort", 35000)
        return ip to port
    }

    fun saveWifiConfig(context: Context, ip: String, port: Int) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putString("wifiIp", ip)
            .putInt("wifiPort", port)
            .apply()
    }

    fun exportBackupJson(
        context: Context,
        settings: AppSettings,
        selectedLiveIds: List<String>,
        selectedChartIds: List<String>,
        favoriteActuatorIds: List<String>
    ): String {
        val root = JSONObject()
        root.put("backup_app", "lonak diag")
        root.put("backup_version", 2)
        val sObj = JSONObject()
        sObj.put("paramFontColor", settings.paramFontColor)
        sObj.put("ecuValueColor", settings.ecuValueColor)
        sObj.put("standardValueColor", settings.standardValueColor)
        sObj.put("fontSizeSp", settings.fontSizeSp.toDouble())
        sObj.put("fullScreen", settings.fullScreen)
        sObj.put("selectedProtocol", settings.selectedProtocol)
        root.put("settings", sObj)
        root.put("selectedLiveIds", JSONArray(selectedLiveIds))
        root.put("selectedChartIds", JSONArray(selectedChartIds))
        root.put("favoriteActuatorIds", JSONArray(favoriteActuatorIds))
        root.put("customLibraryRaw", ObdLibraryManager.getActiveLibraryRaw(context))
        return root.toString(2)
    }

    fun importBackupJson(context: Context, jsonText: String): Triple<AppSettings, List<String>, Pair<List<String>, List<String>>> {
        val root = JSONObject(jsonText)
        val sObj = root.getJSONObject("settings")
        val settings = AppSettings(
            paramFontColor = sObj.optLong("paramFontColor", 0xFFE6EDF3L),
            ecuValueColor = sObj.optLong("ecuValueColor", 0xFF00E676L),
            standardValueColor = sObj.optLong("standardValueColor", 0xFF40C4FFL),
            fontSizeSp = sObj.optDouble("fontSizeSp", 14.0).toFloat(),
            fullScreen = sObj.optBoolean("fullScreen", true),
            selectedProtocol = sObj.optString("selectedProtocol", "ATSP0")
        )
        saveSettings(context, settings)
        fun readArr(key: String): List<String> {
            val arr = root.optJSONArray(key) ?: return emptyList()
            return List(arr.length()) { arr.getString(it) }
        }
        val live = readArr("selectedLiveIds")
        val charts = readArr("selectedChartIds")
        val favs = readArr("favoriteActuatorIds")
        saveStringList(context, "live_ids", live)
        saveStringList(context, "chart_ids", charts)
        saveStringList(context, "fav_actuators", favs)
        val libRaw = root.optString("customLibraryRaw", "")
        if (libRaw.isNotBlank()) {
            ObdLibraryManager.saveUpdatedLibraryFile(context, "obdii_library.json", libRaw)
        }
        return Triple(settings, live, charts to favs)
    }
}
