package com.lonak.diag

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothSocket
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.util.UUID

class Elm327Manager {
    private val sppUuid: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    private var btSocket: BluetoothSocket? = null
    private var wifiSocket: Socket? = null
    private var input: InputStream? = null
    private var output: OutputStream? = null

    var isConnected: Boolean = false
        private set
    var connectionLabel: String = "قطع ارتباط"
        private set
    var elmVersionText: String = "-"
        private set

    @SuppressLint("MissingPermission")
    suspend fun connectBluetooth(
        deviceAddress: String,
        initCommands: List<String>,
        protocolCmd: String = "ATSP0"
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            disconnect()
            val adapter = BluetoothAdapter.getDefaultAdapter()
                ?: return@withContext Result.failure(Exception("بلوتوث در دستگاه موجود نیست"))
            val device = adapter.getRemoteDevice(deviceAddress)
            adapter.cancelDiscovery()
            val socket = try {
                device.createRfcommSocketToServiceRecord(sppUuid)
            } catch (_: Exception) {
                device.createInsecureRfcommSocketToServiceRecord(sppUuid)
            }
            socket.connect()
            btSocket = socket
            input = socket.inputStream
            output = socket.outputStream
            isConnected = true
            runInit(initCommands, protocolCmd)
            connectionLabel = "بلوتوث ($elmVersionText)"
            Result.success(connectionLabel)
        } catch (e: Exception) {
            disconnect()
            Result.failure(e)
        }
    }

    suspend fun connectWifi(
        ip: String = "192.168.0.10",
        port: Int = 35000,
        initCommands: List<String>,
        protocolCmd: String = "ATSP0"
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            disconnect()
            val sock = Socket()
            sock.connect(InetSocketAddress(ip, port), 4500)
            sock.soTimeout = 3500
            wifiSocket = sock
            input = sock.getInputStream()
            output = sock.getOutputStream()
            isConnected = true
            runInit(initCommands, protocolCmd)
            connectionLabel = "وای‌فای ($elmVersionText)"
            Result.success(connectionLabel)
        } catch (e: Exception) {
            disconnect()
            Result.failure(e)
        }
    }

    private suspend fun runInit(commands: List<String>, protocolCmd: String) {
        commands.forEach { cmd ->
            if (!cmd.startsWith("ATSP")) {
                val res = sendCommand(cmd, if (cmd == "ATZ") 3000L else 1800L)
                if (cmd == "ATZ" && res.isNotBlank()) {
                    elmVersionText = res.take(24)
                }
            }
        }
        val ati = sendCommand("ATI")
        if (ati.isNotBlank()) elmVersionText = ati.take(24)
        sendCommand(protocolCmd)
    }

    suspend fun setProtocol(protocolCmd: String): String {
        return sendCommand(protocolCmd)
    }

    suspend fun sendCommand(cmd: String, timeoutMs: Long = 1800L): String = withContext(Dispatchers.IO) {
        val inp = input ?: return@withContext ""
        val out = output ?: return@withContext ""
        if (!isConnected) return@withContext ""
        try {
            while (inp.available() > 0) {
                inp.read()
            }
            out.write((cmd.trim() + "\r").toByteArray(Charsets.US_ASCII))
            out.flush()
            val sb = StringBuilder()
            val buf = ByteArray(1024)
            val deadline = System.currentTimeMillis() + timeoutMs
            while (System.currentTimeMillis() < deadline) {
                val avail = inp.available()
                if (avail > 0) {
                    val read = inp.read(buf, 0, minOf(avail, buf.size))
                    if (read > 0) {
                        val chunk = String(buf, 0, read, Charsets.US_ASCII)
                        sb.append(chunk)
                        if (chunk.contains(">")) break
                    }
                } else {
                    delay(15)
                }
            }
            sb.toString().replace("\r", " ").replace("\n", " ").replace(">", "").replace(Regex("\\s+"), " ").trim()
        } catch (_: Exception) {
            ""
        }
    }

    suspend fun readDtcByMode(modeHex: String, responseHeader: String, dict: Map<String, String>, typeLabel: String): List<DtcRecord> {
        val raw = sendCommand(modeHex).replace(" ", "").uppercase()
        if (raw.isEmpty() || raw.contains("NODATA")) return emptyList()
        val idx = raw.indexOf(responseHeader.uppercase())
        if (idx == -1) return emptyList()
        val hexData = raw.substring(idx + responseHeader.length)
        val out = mutableListOf<DtcRecord>()
        var i = 0
        while (i + 3 < hexData.length) {
            val word = hexData.substring(i, i + 4)
            if (word != "0000" && word.all { it in '0'..'9' || it in 'A'..'F' }) {
                val first = word[0].digitToInt(16)
                val prefix = when ((first shr 2) and 0x03) {
                    0 -> "P"
                    1 -> "C"
                    2 -> "B"
                    else -> "U"
                }
                val second = (first and 0x03).toString(16).uppercase()
                val code = prefix + second + word.substring(1)
                val desc = dict[code]
                out.add(
                    DtcRecord(
                        code = code,
                        description = desc ?: "کد خطای ناشناخته (در کتابخانه obdii ثبت نشده)",
                        type = typeLabel,
                        known = desc != null
                    )
                )
            }
            i += 4
        }
        return out.distinctBy { it.code + it.type }
    }

    suspend fun clearDtcCodes(): String = sendCommand("04")

    suspend fun identifyVehicleAndEcu(signatures: List<EcuSignature>): VehicleInfo {
        val elmVer = sendCommand("ATI").ifBlank { elmVersionText }
        val proto = sendCommand("ATDP").ifBlank { "-" }
        val volt = sendCommand("ATRV").ifBlank { "-" }
        val supported = sendCommand("0100").ifBlank { "-" }
        val rawVin = sendCommand("0902", 3000L)
        val rawCalId = sendCommand("0904")
        val rawEcuName = sendCommand("090A")
        val rawPsa2180 = sendCommand("2180")
        val rawPsa1A80 = sendCommand("1A80")
        val rawUdsF187 = sendCommand("22F187")

        val vinAscii = decodeAsciiFromHex(rawVin, "4902").ifBlank { "نامشخص / پشتیبانی نشده" }
        val calAscii = decodeAsciiFromHex(rawCalId, "4904").ifBlank { "-" }
        val ecuAscii = decodeAsciiFromHex(rawEcuName, "490A").ifBlank { "-" }

        val combined = listOf(rawEcuName, ecuAscii, rawCalId, calAscii, rawPsa2180, rawPsa1A80, rawUdsF187)
            .joinToString(" ")
            .uppercase()

        val match = signatures.firstOrNull { sig ->
            sig.patterns.any { p -> combined.contains(p.uppercase()) }
        }

        val detectedName = when {
            match != null -> match.model
            ecuAscii != "-" && ecuAscii.length > 2 -> "ECU شناسایی شده: $ecuAscii"
            else -> "مدل دقیق از پاسخ استاندارد تشخیص داده نشد"
        }

        val rawSummary = buildString {
            appendLine("ATDP: $proto")
            appendLine("0902 (VIN): ${rawVin.ifBlank { "NO DATA" }}")
            appendLine("0904 (CalID): ${rawCalId.ifBlank { "NO DATA" }}")
            appendLine("090A (ECU): ${rawEcuName.ifBlank { "NO DATA" }}")
            if (rawPsa2180.isNotBlank()) appendLine("2180: $rawPsa2180")
            if (rawPsa1A80.isNotBlank()) appendLine("1A80: $rawPsa1A80")
            if (rawUdsF187.isNotBlank()) appendLine("22F187: $rawUdsF187")
        }

        return VehicleInfo(
            vin = vinAscii,
            ecuName = detectedName,
            ecuVendor = match?.vendor ?: "نامشخص",
            ecuYears = match?.years ?: "2000-2026",
            calId = calAscii,
            protocol = proto,
            elmVersion = elmVer,
            voltage = volt,
            supportedPidsHex = supported,
            rawDetails = rawSummary
        )
    }

    private fun decodeAsciiFromHex(raw: String, marker: String): String {
        val clean = raw.replace(" ", "").uppercase()
        if (clean.isEmpty() || clean.contains("NODATA") || clean.contains("ERROR")) return ""
        val idx = clean.indexOf(marker)
        val hexPart = if (idx != -1) clean.substring(idx + marker.length) else clean
        val sb = StringBuilder()
        var i = 0
        while (i + 1 < hexPart.length) {
            val byteStr = hexPart.substring(i, i + 2)
            val v = byteStr.toIntOrNull(16)
            if (v != null && v in 32..126) {
                sb.append(v.toChar())
            }
            i += 2
        }
        return sb.toString().trim()
    }

    fun disconnect() {
        isConnected = false
        connectionLabel = "قطع ارتباط"
        try { btSocket?.close() } catch (_: Exception) {}
        try { wifiSocket?.close() } catch (_: Exception) {}
        btSocket = null
        wifiSocket = null
        input = null
        output = null
    }
}
