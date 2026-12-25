package com.lonak.diag

import android.content.Context
import org.json.JSONObject
import java.io.File

object ObdLibraryManager {
    private const val CUSTOM_JSON_FILE = "obdii_custom_library.json"
    private const val CUSTOM_HEADER_FILE = "obdii_custom_pids.h"
    private const val CUSTOM_PY_FILE = "obdii_custom_pids.py"

    fun loadLibrary(context: Context): ObdLibrary {
        val customJson = File(context.filesDir, CUSTOM_JSON_FILE)
        val jsonText = if (customJson.exists()) {
            customJson.readText()
        } else {
            context.assets.open("obdii/obdii_library.json").bufferedReader().use { it.readText() }
        }
        val base = parseJson(jsonText)

        // Overlay any #define lines imported from a .h file
        val customH = File(context.filesDir, CUSTOM_HEADER_FILE)
        val headerDefines = if (customH.exists()) {
            parseHeaderDefines(customH.readText())
        } else {
            parseHeaderDefines(
                context.assets.open("obdii/obdii_pids.h").bufferedReader().use { it.readText() }
            )
        }

        // Apply custom python overrides if imported
        val customPy = File(context.filesDir, CUSTOM_PY_FILE)
        val pyPids = if (customPy.exists()) {
            parsePythonParameters(customPy.readText())
        } else {
            emptyList()
        }

        val mergedPids = if (pyPids.isNotEmpty()) {
            val map = base.pids.associateBy { it.id }.toMutableMap()
            pyPids.forEach { map[it.id] = it }
            map.values.toList()
        } else {
            base.pids.map { p ->
                val overrideHex = headerDefines[p.define]
                if (overrideHex != null && p.command.startsWith("01") && overrideHex.length == 2) {
                    p.copy(hex = "0x$overrideHex", command = "01$overrideHex", header = "41$overrideHex")
                } else p
            }
        }
        return base.copy(pids = mergedPids)
    }

    fun getActiveLibraryRaw(context: Context): String {
        val customJson = File(context.filesDir, CUSTOM_JSON_FILE)
        return if (customJson.exists()) customJson.readText()
        else context.assets.open("obdii/obdii_library.json").bufferedReader().use { it.readText() }
    }

    fun saveUpdatedLibraryFile(context: Context, fileName: String, content: String): Pair<ObdLibrary, String> {
        val lower = fileName.lowercase()
        return when {
            lower.endsWith(".h") || content.contains("#define PID_") -> {
                val defs = parseHeaderDefines(content)
                if (defs.isEmpty()) throw IllegalArgumentException("هیچ خط #define معتبری پیدا نشد")
                File(context.filesDir, CUSTOM_HEADER_FILE).writeText(content)
                val current = loadLibrary(context)
                val existingDefines = current.pids.map { it.define }.toSet()
                val rawObj = JSONObject(getActiveLibraryRaw(context))
                val pidsArr = rawObj.getJSONArray("pids")
                var added = 0
                defs.forEach { (defName, hexByte) ->
                    if (defName.startsWith("PID_") && !existingDefines.contains(defName)) {
                        val o = JSONObject()
                        o.put("id", defName.lowercase())
                        o.put("name", defName.removePrefix("PID_").replace("_", " "))
                        o.put("define", defName)
                        o.put("hex", "0x$hexByte")
                        o.put("command", "01$hexByte")
                        o.put("header", "41$hexByte")
                        o.put("bytes", 1)
                        o.put("unit", "raw")
                        o.put("min", 0.0)
                        o.put("max", 255.0)
                        o.put("formula", "direct")
                        o.put("standard", "طبق کاتالوگ")
                        o.put("note", "افزوده‌شده از فایل .h")
                        pidsArr.put(o)
                        added++
                    }
                }
                if (added > 0) {
                    File(context.filesDir, CUSTOM_JSON_FILE).writeText(rawObj.toString(2))
                }
                loadLibrary(context) to "فایل هدر .h اعمال شد (${defs.size} تعریف، $added PID جدید)."
            }
            lower.endsWith(".py") || content.contains("LIVE_PARAMETERS") -> {
                val parsedPy = parsePythonParameters(content)
                if (parsedPy.isEmpty()) throw IllegalArgumentException("پارامتری در فایل پایتون یافت نشد")
                File(context.filesDir, CUSTOM_PY_FILE).writeText(content)
                loadLibrary(context) to "کتابخانه پایتون .py آپدیت شد (${parsedPy.size} پارامتر)."
            }
            else -> {
                parseJson(content)
                File(context.filesDir, CUSTOM_JSON_FILE).writeText(content)
                loadLibrary(context) to "کتابخانه JSON با موفقیت نصب و آپدیت شد."
            }
        }
    }

    fun resetToDefault(context: Context): ObdLibrary {
        File(context.filesDir, CUSTOM_JSON_FILE).delete()
        File(context.filesDir, CUSTOM_HEADER_FILE).delete()
        File(context.filesDir, CUSTOM_PY_FILE).delete()
        return loadLibrary(context)
    }

    fun parseHeaderDefines(text: String): Map<String, String> {
        val result = mutableMapOf<String, String>()
        val regex = Regex("^\\s*#define\\s+(\\w+)\\s+0[xX]([0-9A-Fa-f]{1,2})")
        text.lineSequence().forEach { line ->
            regex.find(line)?.let { m ->
                val name = m.groupValues[1]
                val hex = m.groupValues[2].uppercase().padStart(2, '0')
                result[name] = hex
            }
        }
        return result
    }

    fun parsePythonParameters(text: String): List<PidSpec> {
        val list = mutableListOf<PidSpec>()
        val startIdx = text.indexOf("LIVE_PARAMETERS")
        if (startIdx == -1) return emptyList()
        val braceRegex = Regex("\\{([^{}]+)\\}")
        val section = text.substring(startIdx)
        braceRegex.findAll(section).forEach { match ->
            try {
                val rawBody = match.groupValues[1].trim()
                val jsonCandidate = "{$rawBody}".replace(",}", "}")
                val obj = JSONObject(jsonCandidate)
                list.add(
                    PidSpec(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        command = obj.getString("command"),
                        header = obj.optString("header", ""),
                        bytes = obj.optInt("bytes", 1),
                        unit = obj.optString("unit", ""),
                        min = obj.optDouble("min", 0.0).toFloat(),
                        max = obj.optDouble("max", 100.0).toFloat(),
                        formula = obj.optString("formula", "direct"),
                        standard = obj.optString("standard", "-"),
                        note = "obdii_pids.py"
                    )
                )
            } catch (_: Exception) {}
        }
        return list
    }

    private fun parseJson(text: String): ObdLibrary {
        val root = JSONObject(text)
        val initArr = root.getJSONArray("init_commands")
        val initList = List(initArr.length()) { initArr.getString(it) }

        val defChartsArr = root.optJSONArray("default_charts")
        val defCharts = if (defChartsArr != null) List(defChartsArr.length()) { defChartsArr.getString(it) }
        else listOf("rpm", "speed", "coolant", "map", "tps", "o2_b1s1_v", "o2_b1s2_v", "battery_v", "engine_load", "timing")

        val protoArr = root.getJSONArray("protocols")
        val protocols = List(protoArr.length()) {
            val o = protoArr.getJSONObject(it)
            ObdProtocol(o.getString("code"), o.getString("name"), o.getString("desc"))
        }

        val modeArr = root.getJSONArray("modes")
        val modes = List(modeArr.length()) {
            val o = modeArr.getJSONObject(it)
            ObdModeInfo(o.getString("mode"), o.getString("title"), o.getString("desc"), o.getString("sample_cmd"))
        }

        val ecuArr = root.getJSONArray("ecu_signatures")
        val ecuList = List(ecuArr.length()) {
            val o = ecuArr.getJSONObject(it)
            val pArr = o.getJSONArray("patterns")
            EcuSignature(
                vendor = o.getString("vendor"),
                model = o.getString("model"),
                years = o.getString("years"),
                patterns = List(pArr.length()) { p -> pArr.getString(p) },
                protocol = o.getString("protocol")
            )
        }

        val pidArr = root.getJSONArray("pids")
        val pidList = List(pidArr.length()) {
            val o = pidArr.getJSONObject(it)
            PidSpec(
                id = o.getString("id"),
                name = o.getString("name"),
                define = o.optString("define", ""),
                hex = o.optString("hex", ""),
                command = o.getString("command"),
                header = o.optString("header", ""),
                bytes = o.optInt("bytes", 1),
                unit = o.optString("unit", ""),
                min = o.optDouble("min", 0.0).toFloat(),
                max = o.optDouble("max", 100.0).toFloat(),
                formula = o.optString("formula", "direct"),
                standard = o.optString("standard", "-"),
                note = o.optString("note", "")
            )
        }

        val actArr = root.getJSONArray("actuators")
        val actList = List(actArr.length()) {
            val o = actArr.getJSONObject(it)
            ActuatorItem(
                id = o.getString("id"),
                name = o.getString("name"),
                group = o.getString("group"),
                command = o.getString("command"),
                mode = o.optString("mode", "Mode 01"),
                standard = o.optString("standard", "-"),
                type = o.optString("type", "read")
            )
        }

        val dtcObj = root.getJSONObject("dtc_dictionary")
        val dtcMap = mutableMapOf<String, String>()
        dtcObj.keys().forEach { k -> dtcMap[k.uppercase()] = dtcObj.getString(k) }

        return ObdLibrary(
            libraryName = root.optString("library_name", "lonak diag OBD-II Library"),
            version = root.optString("version", "2.0.0"),
            initCommands = initList,
            defaultCharts = defCharts,
            protocols = protocols,
            modes = modes,
            ecuSignatures = ecuList,
            pids = pidList,
            actuators = actList,
            dtcDictionary = dtcMap
        )
    }

    fun evaluatePid(spec: PidSpec, rawResponse: String): Float? {
        val clean = rawResponse.replace(" ", "").replace("\r", "").replace("\n", "").uppercase()
        if (clean.isEmpty() || clean.contains("NODATA") || clean.contains("ERROR") || clean.contains("UNABLE")) return null
        if (spec.formula == "atrv") {
            val m = Regex("(\\d+\\.\\d+|\\d+)").find(clean)
            return m?.value?.toFloatOrNull()
        }
        val hdr = spec.header.uppercase()
        val idx = if (hdr.isNotEmpty()) clean.indexOf(hdr) else -1
        if (idx == -1) return null
        val start = idx + hdr.length
        return try {
            val a = clean.substring(start, start + 2).toInt(16)
            val b = if (spec.bytes >= 2 && clean.length >= start + 4) {
                clean.substring(start + 2, start + 4).toInt(16)
            } else 0
            when (spec.formula) {
                "rpm" -> ((a * 256) + b) / 4f
                "direct" -> a.toFloat()
                "uint16" -> ((a * 256) + b).toFloat()
                "temp" -> (a - 40).toFloat()
                "percent" -> (a * 100f) / 255f
                "o2_v" -> a / 200f
                "o2_trim" -> if (b == 0xFF) 0f else ((b - 128) * 100f) / 128f
                "o2_heater" -> (a * 256 + b) / 256f
                "inj_ms" -> ((a * 256) + b) / 1000f
                "rail_p" -> ((a * 256) + b) * 10f
                "timing" -> (a / 2f) - 64f
                "fuel_trim" -> ((a - 128) * 100f) / 128f
                else -> a.toFloat()
            }
        } catch (_: Exception) {
            null
        }
    }
}
