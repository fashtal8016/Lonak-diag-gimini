package com.lonak.diag

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        applyFullscreen(PreferencesStore.loadSettings(this).fullScreen)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissionLauncher.launch(
                arrayOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN)
            )
        } else {
            permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION))
        }

        setContent {
            LonakDiagRoot(onToggleFullscreen = { applyFullscreen(it) })
        }
    }

    private fun applyFullscreen(enabled: Boolean) {
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        if (enabled) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}

@Composable
fun LonakDiagRoot(onToggleFullscreen: (Boolean) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val elm = remember { Elm327Manager() }

    var library by remember { mutableStateOf(ObdLibraryManager.loadLibrary(context)) }
    var settings by remember { mutableStateOf(PreferencesStore.loadSettings(context)) }
    var selectedLiveIds by remember {
        mutableStateOf(PreferencesStore.loadStringList(context, "live_ids", library.pids.map { it.id }))
    }
    var selectedChartIds by remember {
        mutableStateOf(PreferencesStore.loadStringList(context, "chart_ids", library.defaultCharts))
    }
    var favoriteActuators by remember {
        mutableStateOf(PreferencesStore.loadStringList(context, "fav_actuators", emptyList()))
    }

    var currentScreen by remember { mutableStateOf(AppScreen.HOME) }
    var isConnected by remember { mutableStateOf(false) }
    var connStatus by remember { mutableStateOf("قطع ارتباط") }
    var showConnectMenu by remember { mutableStateOf(false) }
    var showWifiDialog by remember { mutableStateOf(false) }
    var showBtDialog by remember { mutableStateOf(false) }

    var vehicleInfo by remember { mutableStateOf(VehicleInfo()) }
    var isScanningEcu by remember { mutableStateOf(false) }

    val liveValues = remember { mutableStateMapOf<String, Float>() }
    val chartHistory = remember { mutableStateMapOf<String, List<Float>>() }
    var dtcList by remember { mutableStateOf<List<DtcRecord>>(emptyList()) }
    var freezeFrameRaw by remember { mutableStateOf("") }
    var dtcStatusMsg by remember { mutableStateOf("") }
    val actuatorResults = remember { mutableStateMapOf<String, String>() }
    var modeResult by remember { mutableStateOf("") }
    var terminalLog by remember { mutableStateOf("lonak diag ELM327 v1.5 Ready...\n") }
    var settingsMsg by remember { mutableStateOf("") }

    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri: Uri? ->
        if (uri != null) {
            val activePids = library.pids.filter { selectedLiveIds.contains(it.id) }
            val res = PdfReportExporter.exportLiveReportToUri(context, uri, vehicleInfo, activePids, liveValues)
            settingsMsg = res.fold(onSuccess = { it }, onFailure = { "خطای PDF: ${it.message}" })
            dtcStatusMsg = settingsMsg
        }
    }

    val libPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                val fileName = getDisplayName(context, uri)
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                val (updated, msg) = ObdLibraryManager.saveUpdatedLibraryFile(context, fileName, content)
                library = updated
                settingsMsg = msg
            } catch (e: Exception) {
                settingsMsg = "خطا در آپدیت کتابخانه: ${e.message}"
            }
        }
    }

    val backupExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) {
            try {
                val json = PreferencesStore.exportBackupJson(context, settings, selectedLiveIds, selectedChartIds, favoriteActuators)
                context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                settingsMsg = "بکاپ کامل با موفقیت ذخیره شد."
            } catch (e: Exception) {
                settingsMsg = "خطا در بکاپ: ${e.message}"
            }
        }
    }

    val backupImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                val (newSet, liveIds, chartsFavs) = PreferencesStore.importBackupJson(context, text)
                settings = newSet
                onToggleFullscreen(newSet.fullScreen)
                if (liveIds.isNotEmpty()) selectedLiveIds = liveIds
                if (chartsFavs.first.isNotEmpty()) selectedChartIds = chartsFavs.first
                favoriteActuators = chartsFavs.second
                library = ObdLibraryManager.loadLibrary(context)
                settingsMsg = "بکاپ با موفقیت بازیابی شد."
            } catch (e: Exception) {
                settingsMsg = "خطا در بازیابی بکاپ: ${e.message}"
            }
        }
    }

    LaunchedEffect(isConnected, currentScreen, library, selectedLiveIds, selectedChartIds) {
        while (isConnected && (currentScreen == AppScreen.LIVE_DATA || currentScreen == AppScreen.LIVE_CHARTS)) {
            val targetIds = if (currentScreen == AppScreen.LIVE_CHARTS) selectedChartIds else selectedLiveIds
            val targets = library.pids.filter { targetIds.contains(it.id) }
            targets.forEach { spec ->
                val raw = elm.sendCommand(spec.command)
                ObdLibraryManager.evaluatePid(spec, raw)?.let { v ->
                    liveValues[spec.id] = v
                    val prev = chartHistory[spec.id] ?: emptyList()
                    chartHistory[spec.id] = (prev + v).takeLast(40)
                }
            }
            delay(200)
        }
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = DiagColors.BgRoot,
            surface = DiagColors.PanelDark,
            primary = DiagColors.AccentCyan
        )
    ) {
        Scaffold(
            containerColor = DiagColors.BgRoot,
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
            topBar = {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Surface(
                        color = DiagColors.PanelDark,
                        shadowElevation = 4.dp,
                        border = BorderStroke(1.dp, DiagColors.BorderSlate),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            // TOP-LEFT: Connection Menu (Wi-Fi / Bluetooth ELM327 v1.5)
                            Box {
                                Button(
                                    onClick = { showConnectMenu = true },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isConnected) Color(0xFF0F3826) else DiagColors.CardDark
                                    ),
                                    border = BorderStroke(1.dp, if (isConnected) DiagColors.AccentGreen else DiagColors.AccentCyan),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(9.dp).background(
                                            if (isConnected) DiagColors.AccentGreen else DiagColors.AccentOrange,
                                            CircleShape
                                        )
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (isConnected) "متصل • ELM327" else "اتصال ELM327 v1.5",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                DropdownMenu(expanded = showConnectMenu, onDismissRequest = { showConnectMenu = false }) {
                                    DropdownMenuItem(
                                        text = { Text("اتصال با وای‌فای (Wi-Fi)") },
                                        leadingIcon = { Icon(Icons.Default.Wifi, contentDescription = null) },
                                        onClick = { showConnectMenu = false; showWifiDialog = true }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("اتصال با بلوتوث (Bluetooth)") },
                                        leadingIcon = { Icon(Icons.Default.Bluetooth, contentDescription = null) },
                                        onClick = { showConnectMenu = false; showBtDialog = true }
                                    )
                                    if (isConnected) {
                                        DropdownMenuItem(
                                            text = { Text("قطع اتصال") },
                                            leadingIcon = { Icon(Icons.Default.Close, contentDescription = null) },
                                            onClick = {
                                                showConnectMenu = false
                                                elm.disconnect()
                                                isConnected = false
                                                connStatus = "قطع ارتباط"
                                            }
                                        )
                                    }
                                }
                            }

                            if (currentScreen != AppScreen.HOME) {
                                TextButton(onClick = { currentScreen = AppScreen.HOME }) {
                                    Icon(Icons.Default.ArrowBack, contentDescription = "بازگشت", tint = DiagColors.AccentCyan, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(currentScreen.title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Text(connStatus, color = DiagColors.TextMuted, fontSize = 10.sp)
                            }

                            // TOP-RIGHT: Logo text "lonak diag"
                            Surface(
                                color = Color(0xFF0A1F2C),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, DiagColors.AccentCyan)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "lonak diag",
                                        color = DiagColors.AccentCyan,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        ) { padding ->
            Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                when (currentScreen) {
                    AppScreen.HOME -> HomePortableScreen(isConnected, vehicleInfo) { currentScreen = it }
                    AppScreen.IDENTIFY_ECU -> IdentifyEcuScreen(
                        isConnected = isConnected,
                        vehicleInfo = vehicleInfo,
                        isScanning = isScanningEcu,
                        onIdentify = {
                            scope.launch {
                                isScanningEcu = true
                                vehicleInfo = elm.identifyVehicleAndEcu(library.ecuSignatures)
                                isScanningEcu = false
                            }
                        }
                    )
                    AppScreen.DIAGNOSTICS -> DiagnosticsScreen(
                        isConnected = isConnected,
                        dtcs = dtcList,
                        freezeFrameRaw = freezeFrameRaw,
                        statusMsg = dtcStatusMsg,
                        onReadAll = {
                            scope.launch {
                                dtcStatusMsg = "در حال خواندن خطاها..."
                                val stored = elm.readDtcByMode("03", "43", library.dtcDictionary, "ذخیره شده")
                                val pending = elm.readDtcByMode("07", "47", library.dtcDictionary, "موقت")
                                val perm = elm.readDtcByMode("0A", "4A", library.dtcDictionary, "دائم")
                                dtcList = stored + pending + perm
                                freezeFrameRaw = elm.sendCommand("020200")
                                dtcStatusMsg = "خواندن انجام شد: ${dtcList.size} کد خطا یافت شد."
                            }
                        },
                        onClearAll = {
                            scope.launch {
                                val res = elm.clearDtcCodes()
                                dtcList = emptyList()
                                freezeFrameRaw = ""
                                dtcStatusMsg = "دستور پاک کردن خطا ارسال شد ($res)."
                            }
                        }
                    )
                    AppScreen.LIVE_DATA -> LiveParametersScreen(
                        library = library,
                        selectedLiveIds = selectedLiveIds,
                        liveValues = liveValues,
                        settings = settings,
                        onUpdateSelected = {
                            selectedLiveIds = it
                            PreferencesStore.saveStringList(context, "live_ids", it)
                        },
                        onExportPdf = {
                            pdfLauncher.launch("lonak_diag_report.pdf")
                        }
                    )
                    AppScreen.LIVE_CHARTS -> LiveChartsScreen(
                        library = library,
                        selectedChartIds = selectedChartIds,
                        liveValues = liveValues,
                        chartHistory = chartHistory,
                        settings = settings,
                        onUpdateCharts = {
                            selectedChartIds = it
                            PreferencesStore.saveStringList(context, "chart_ids", it)
                        }
                    )
                    AppScreen.ACTUATORS -> ActuatorTestsScreen(
                        library = library,
                        favoriteIds = favoriteActuators,
                        actuatorResults = actuatorResults,
                        isConnected = isConnected,
                        settings = settings,
                        onToggleFavorite = { id ->
                            val next = if (favoriteActuators.contains(id)) favoriteActuators - id else favoriteActuators + id
                            favoriteActuators = next
                            PreferencesStore.saveStringList(context, "fav_actuators", next)
                        },
                        onUpdateFavorites = {
                            favoriteActuators = it
                            PreferencesStore.saveStringList(context, "fav_actuators", it)
                        },
                        onRunActuator = { item ->
                            scope.launch {
                                actuatorResults[item.id] = "در حال اجرا..."
                                val res = elm.sendCommand(item.command)
                                actuatorResults[item.id] = res.ifBlank { "NO DATA / پشتیبانی نشده" }
                            }
                        }
                    )
                    AppScreen.VEHICLE_INFO -> VehicleInfoScreen(vehicleInfo, isConnected) {
                        scope.launch { vehicleInfo = elm.identifyVehicleAndEcu(library.ecuSignatures) }
                    }
                    AppScreen.PROTOCOLS_MODES -> ProtocolsAndModesScreen(
                        library = library,
                        selectedProtocol = settings.selectedProtocol,
                        isConnected = isConnected,
                        modeResult = modeResult,
                        onSelectProtocol = { code ->
                            val updated = settings.copy(selectedProtocol = code)
                            settings = updated
                            PreferencesStore.saveSettings(context, updated)
                            if (isConnected) scope.launch { elm.setProtocol(code) }
                        },
                        onRunMode = { modeInfo ->
                            scope.launch {
                                val res = elm.sendCommand(modeInfo.sampleCmd)
                                modeResult = "${modeInfo.title} [${modeInfo.sampleCmd}] -> ${res.ifBlank { "NO DATA" }}"
                            }
                        }
                    )
                    AppScreen.TERMINAL -> TerminalScreen(terminalLog, isConnected) { cmd ->
                        scope.launch {
                            val res = elm.sendCommand(cmd)
                            terminalLog += "> $cmd\n< ${res.ifBlank { "NO DATA" }}\n"
                        }
                    }
                    AppScreen.SETTINGS -> SettingsAndLibraryScreen(
                        library = library,
                        settings = settings,
                        statusMessage = settingsMsg,
                        onUpdateSettings = { s ->
                            settings = s
                            PreferencesStore.saveSettings(context, s)
                            onToggleFullscreen(s.fullScreen)
                        },
                        onPickLibraryFile = {
                            libPickerLauncher.launch(arrayOf("*/*"))
                        },
                        onResetLibrary = {
                            library = ObdLibraryManager.resetToDefault(context)
                            selectedLiveIds = library.pids.map { it.id }
                            selectedChartIds = library.defaultCharts
                            settingsMsg = "کتابخانه به نسخه پیش‌فرض داخلی بازگردانده شد."
                        },
                        onExportBackup = {
                            backupExportLauncher.launch("lonak_diag_backup.json")
                        },
                        onImportBackup = {
                            backupImportLauncher.launch(arrayOf("application/json", "*/*"))
                        },
                        onExportPdf = {
                            pdfLauncher.launch("lonak_diag_report.pdf")
                        }
                    )
                }
            }
        }
    }

    if (showWifiDialog) {
        val (savedIp, savedPort) = remember { PreferencesStore.loadWifiConfig(context) }
        var ip by remember { mutableStateOf(savedIp) }
        var port by remember { mutableStateOf(savedPort.toString()) }
        AlertDialog(
            onDismissRequest = { showWifiDialog = false },
            title = { Text("اتصال وای‌فای به ELM327 v1.5") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = ip, onValueChange = { ip = it }, label = { Text("آدرس IP") }, singleLine = true)
                    OutlinedTextField(value = port, onValueChange = { port = it }, label = { Text("پورت (پیش‌فرض 35000)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    showWifiDialog = false
                    val p = port.toIntOrNull() ?: 35000
                    PreferencesStore.saveWifiConfig(context, ip, p)
                    connStatus = "در حال اتصال وای‌فای..."
                    scope.launch {
                        val r = elm.connectWifi(ip, p, library.initCommands, settings.selectedProtocol)
                        r.onSuccess {
                            isConnected = true
                            connStatus = it
                        }.onFailure {
                            isConnected = false
                            connStatus = "خطا: ${it.message}"
                        }
                    }
                }) { Text("اتصال") }
            },
            dismissButton = { TextButton(onClick = { showWifiDialog = false }) { Text("انصراف") } }
        )
    }

    if (showBtDialog) {
        BluetoothPickerDialog(
            onDismiss = { showBtDialog = false },
            onSelect = { addr ->
                showBtDialog = false
                connStatus = "در حال اتصال بلوتوث..."
                scope.launch {
                    val r = elm.connectBluetooth(addr, library.initCommands, settings.selectedProtocol)
                    r.onSuccess {
                        isConnected = true
                        connStatus = it
                    }.onFailure {
                        isConnected = false
                        connStatus = "خطا: ${it.message}"
                    }
                }
            }
        )
    }
}

@SuppressLint("MissingPermission")
@Composable
private fun BluetoothPickerDialog(onDismiss: () -> Unit, onSelect: (String) -> Unit) {
    val paired = remember {
        try {
            BluetoothAdapter.getDefaultAdapter()?.bondedDevices?.toList() ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("انتخاب ماژول بلوتوث ELM327 v1.5") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (paired.isEmpty()) {
                    Text("دستگاه جفت‌شده‌ای یافت نشد. ابتدا ماژول OBDII/ELM327 را در تنظیمات بلوتوث گوشی Pair کنید.", fontSize = 12.sp)
                } else {
                    paired.forEach { dev ->
                        Surface(
                            color = DiagColors.CardDark,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth().clickable { onSelect(dev.address) }
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(dev.name ?: "ELM327", color = Color.White, fontWeight = FontWeight.Bold)
                                Text(dev.address, color = DiagColors.AccentCyan, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("بستن") } }
    )
}

private fun getDisplayName(context: android.content.Context, uri: Uri): String {
    var name = "library.json"
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) name = cursor.getString(idx) ?: name
        }
    }
    return name
}
