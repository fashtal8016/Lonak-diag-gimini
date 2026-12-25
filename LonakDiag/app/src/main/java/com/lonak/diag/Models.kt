package com.lonak.diag

data class PidSpec(
    val id: String,
    val name: String,
    val define: String = "",
    val hex: String = "",
    val command: String,
    val header: String,
    val bytes: Int,
    val unit: String,
    val min: Float,
    val max: Float,
    val formula: String,
    val standard: String,
    val note: String = ""
)

data class EcuSignature(
    val vendor: String,
    val model: String,
    val years: String,
    val patterns: List<String>,
    val protocol: String
)

data class ActuatorItem(
    val id: String,
    val name: String,
    val group: String,
    val command: String,
    val mode: String,
    val standard: String,
    val type: String
)

data class ObdProtocol(
    val code: String,
    val name: String,
    val desc: String
)

data class ObdModeInfo(
    val mode: String,
    val title: String,
    val desc: String,
    val sampleCmd: String
)

data class ObdLibrary(
    val libraryName: String,
    val version: String,
    val initCommands: List<String>,
    val defaultCharts: List<String>,
    val protocols: List<ObdProtocol>,
    val modes: List<ObdModeInfo>,
    val ecuSignatures: List<EcuSignature>,
    val pids: List<PidSpec>,
    val actuators: List<ActuatorItem>,
    val dtcDictionary: Map<String, String>
)

data class VehicleInfo(
    val vin: String = "نامشخص",
    val ecuName: String = "شناسایی نشده",
    val ecuVendor: String = "-",
    val ecuYears: String = "-",
    val calId: String = "-",
    val protocol: String = "-",
    val elmVersion: String = "-",
    val voltage: String = "-",
    val supportedPidsHex: String = "-",
    val rawDetails: String = ""
)

data class DtcRecord(
    val code: String,
    val description: String,
    val type: String,
    val known: Boolean
)

data class AppSettings(
    val paramFontColor: Long = 0xFFE6EDF3L,
    val ecuValueColor: Long = 0xFF00E676L,
    val standardValueColor: Long = 0xFF40C4FFL,
    val fontSizeSp: Float = 14f,
    val fullScreen: Boolean = true,
    val selectedProtocol: String = "ATSP0"
)

enum class AppScreen(val title: String) {
    HOME("صفحه اصلی"),
    IDENTIFY_ECU("شناسایی ECU"),
    DIAGNOSTICS("عیب‌یابی"),
    LIVE_DATA("پارامترهای زنده"),
    LIVE_CHARTS("منحنی گرافیکی"),
    ACTUATORS("تست عملگرها"),
    VEHICLE_INFO("اطلاعات خودرو"),
    PROTOCOLS_MODES("پروتکل و مدها"),
    TERMINAL("ترمینال ELM"),
    SETTINGS("تنظیمات و کتابخانه")
}
