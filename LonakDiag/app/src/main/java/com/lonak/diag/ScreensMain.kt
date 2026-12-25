package com.lonak.diag

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun HomePortableScreen(
    isConnected: Boolean,
    vehicleInfo: VehicleInfo,
    onNavigate: (AppScreen) -> Unit
) {
    val tiles = listOf(
        Triple(AppScreen.IDENTIFY_ECU, "شناسایی ECU" to "بوش، زیمنس، والیو، ساژم (2000+)", Icons.Default.Memory),
        Triple(AppScreen.DIAGNOSTICS, "عیب‌یابی (DTC)" to "خطای موقت، دائم و پاک کردن", Icons.Default.Warning),
        Triple(AppScreen.LIVE_DATA, "پارامترهای زنده" to "لیست ۱۰ تایی + استاندارد + PDF", Icons.Default.List),
        Triple(AppScreen.LIVE_CHARTS, "منحنی گرافیکی" to "۱۰ نمودار آنلاین قابل ویرایش", Icons.Default.ShowChart),
        Triple(AppScreen.ACTUATORS, "تست عملگرها" to "گروه‌بندی شده + منوی دلخواه", Icons.Default.Build),
        Triple(AppScreen.VEHICLE_INFO, "اطلاعات خودرو" to "VIN, ECU, Protocol, ELM", Icons.Default.DirectionsCar),
        Triple(AppScreen.PROTOCOLS_MODES, "پروتکل و مدها" to "5 پروتکل و Mode 1 تا Mode 10", Icons.Default.Layers),
        Triple(AppScreen.TERMINAL, "ترمینال ELM" to "ارسال مستقیم دستورات AT/OBD", Icons.Default.Terminal),
        Triple(AppScreen.SETTINGS, "تنظیمات و آپدیت" to "رنگ، فونت، بکاپ و obdii", Icons.Default.Settings)
    )

    Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            color = DiagColors.PanelDark,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, if (isConnected) DiagColors.AccentGreen else DiagColors.BorderSlate),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isConnected) "وضعیت: متصل به خودرو" else "وضعیت: آماده اتصال (ELM327 v1.5)",
                        color = if (isConnected) DiagColors.AccentGreen else DiagColors.AccentOrange,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "ECU: ${vehicleInfo.ecuName}  |  پروتکل: ${vehicleInfo.protocol}",
                        color = DiagColors.TextMuted,
                        fontSize = 11.sp
                    )
                }
                Icon(
                    imageVector = if (isConnected) Icons.Default.CheckCircle else Icons.Default.Cable,
                    contentDescription = null,
                    tint = if (isConnected) DiagColors.AccentGreen else DiagColors.TextMuted
                )
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
            val chunked = tiles.chunked(2)
            items(chunked) { rowItems ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    rowItems.forEach { (screen, texts, icon) ->
                        ScannerTile(
                            title = texts.first,
                            subtitle = texts.second,
                            icon = icon,
                            accent = when (screen) {
                                AppScreen.DIAGNOSTICS -> DiagColors.AccentOrange
                                AppScreen.LIVE_DATA -> DiagColors.AccentGreen
                                AppScreen.LIVE_CHARTS -> DiagColors.AccentCyan
                                AppScreen.ACTUATORS -> Color(0xFFFFCA28)
                                AppScreen.SETTINGS -> Color(0xFF90CAF9)
                                else -> DiagColors.AccentCyan
                            },
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigate(screen) }
                        )
                    }
                    if (rowItems.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ScannerTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.height(108.dp).clickable(onClick = onClick),
        color = DiagColors.CardDark,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.2.dp, DiagColors.BorderSlate)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(30.dp))
            Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White, textAlign = TextAlign.Center)
            Text(subtitle, fontSize = 10.sp, color = DiagColors.TextMuted, textAlign = TextAlign.Center, maxLines = 1)
        }
    }
}

@Composable
fun IdentifyEcuScreen(
    isConnected: Boolean,
    vehicleInfo: VehicleInfo,
    isScanning: Boolean,
    onIdentify: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(12.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Button(
            onClick = onIdentify,
            enabled = isConnected && !isScanning,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = DiagColors.AccentCyan)
        ) {
            Icon(Icons.Default.Search, contentDescription = null, tint = Color.Black)
            Spacer(Modifier.width(8.dp))
            Text(
                if (isScanning) "در حال اسکن و شناسایی ایسیو..." else "شروع شناسایی اتومات ECU",
                color = Color.Black,
                fontWeight = FontWeight.Bold
            )
        }

        if (!isConnected) {
            Text("ابتدا از منوی بالا سمت چپ به ELM327 v1.5 متصل شوید.", color = DiagColors.AccentOrange, fontSize = 12.sp)
        }

        Surface(
            color = DiagColors.CardDark,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, DiagColors.AccentGreen),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("نتیجه شناسایی ECU", color = DiagColors.AccentCyan, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(vehicleInfo.ecuName, color = DiagColors.AccentGreen, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                HorizontalDivider(color = DiagColors.BorderSlate)
                InfoRow("سازنده:", vehicleInfo.ecuVendor)
                InfoRow("بازه سال:", vehicleInfo.ecuYears)
                InfoRow("پروتکل:", vehicleInfo.protocol)
                InfoRow("Calibration ID:", vehicleInfo.calId)
                InfoRow("VIN / شماره شاسی:", vehicleInfo.vin)
            }
        }

        Surface(color = DiagColors.PanelDark, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("گزارش خام پاسخ ECU:", color = DiagColors.TextMuted, fontSize = 12.sp)
                Spacer(Modifier.height(4.dp))
                Text(
                    vehicleInfo.rawDetails.ifBlank { "هنوز اسکن انجام نشده است." },
                    color = Color.White,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
fun DiagnosticsScreen(
    isConnected: Boolean,
    dtcs: List<DtcRecord>,
    freezeFrameRaw: String,
    statusMsg: String,
    onReadAll: () -> Unit,
    onClearAll: () -> Unit
) {
    var confirmClear by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onReadAll,
                enabled = isConnected,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = DiagColors.AccentCyan)
            ) {
                Text("خواندن خطاها", color = Color.Black, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = { confirmClear = true },
                enabled = isConnected,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = DiagColors.AccentRed)
            ) {
                Text("پاک کردن خطاها", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }

        if (statusMsg.isNotBlank()) {
            Text(statusMsg, color = DiagColors.AccentGreen, fontSize = 12.sp)
        }

        if (dtcs.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("خطایی ثبت نشده یا هنوز خواندن انجام نشده است.", color = DiagColors.TextMuted)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                items(dtcs) { item ->
                    Surface(
                        color = DiagColors.CardDark,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (item.known) DiagColors.AccentOrange else DiagColors.BorderSlate),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text(item.code, color = DiagColors.AccentOrange, fontWeight = FontWeight.Bold, fontSize = 18.sp, fontFamily = FontFamily.Monospace)
                                Surface(color = DiagColors.PanelDark, shape = RoundedCornerShape(6.dp)) {
                                    Text(item.type, color = DiagColors.AccentCyan, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                }
                            }
                            Text(item.description, color = Color.White, fontSize = 14.sp)
                        }
                    }
                }
            }
        }

        if (freezeFrameRaw.isNotBlank()) {
            Surface(color = DiagColors.PanelDark, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("فریز فریم (Mode 02):", color = DiagColors.AccentBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(freezeFrameRaw, color = Color.White, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("تایید پاک کردن کدهای خطا") },
            text = { Text("آیا مطمئن هستید که دستور پاک کردن خطاها (Mode 04) به ایسیو ارسال شود؟") },
            confirmButton = {
                Button(onClick = { confirmClear = false; onClearAll() }, colors = ButtonDefaults.buttonColors(containerColor = DiagColors.AccentRed)) {
                    Text("بله، پاک شود", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("انصراف") }
            }
        )
    }
}

@Composable
fun VehicleInfoScreen(vehicleInfo: VehicleInfo, isConnected: Boolean, onRefresh: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(12.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(onClick = onRefresh, enabled = isConnected, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Refresh, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("به‌روزرسانی اطلاعات خودرو")
        }
        Surface(color = DiagColors.CardDark, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoRow("شماره شاسی (VIN):", vehicleInfo.vin)
                InfoRow("نام ECU:", vehicleInfo.ecuName)
                InfoRow("سازنده:", vehicleInfo.ecuVendor)
                InfoRow("پروتکل فعال:", vehicleInfo.protocol)
                InfoRow("نسخه ELM327:", vehicleInfo.elmVersion)
                InfoRow("ولتاژ باتری:", vehicleInfo.voltage)
                InfoRow("Calibration ID:", vehicleInfo.calId)
                InfoRow("پاسخ 0100:", vehicleInfo.supportedPidsHex)
            }
        }
    }
}

@Composable
fun ProtocolsAndModesScreen(
    library: ObdLibrary,
    selectedProtocol: String,
    isConnected: Boolean,
    modeResult: String,
    onSelectProtocol: (String) -> Unit,
    onRunMode: (ObdModeInfo) -> Unit
) {
    LazyColumn(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text("پروتکل‌های استاندارد پشتیبانی‌شده:", color = DiagColors.AccentCyan, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        items(library.protocols) { p ->
            val active = selectedProtocol == p.code
            Surface(
                color = if (active) Color(0xFF10303E) else DiagColors.CardDark,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (active) DiagColors.AccentCyan else DiagColors.BorderSlate),
                modifier = Modifier.fillMaxWidth().clickable { onSelectProtocol(p.code) }
            ) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(p.desc, color = DiagColors.TextMuted, fontSize = 11.sp)
                    }
                    Text(p.code, color = DiagColors.AccentGreen, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                }
            }
        }
        item {
            Spacer(Modifier.height(6.dp))
            Text("مدهای کاری OBD-II (Mode 1 تا Mode 10):", color = DiagColors.AccentCyan, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        if (modeResult.isNotBlank()) {
            item {
                Surface(color = DiagColors.PanelDark, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(modeResult, color = DiagColors.AccentGreen, fontFamily = FontFamily.Monospace, fontSize = 11.sp, modifier = Modifier.padding(10.dp))
                }
            }
        }
        items(library.modes) { m ->
            Surface(color = DiagColors.CardDark, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${m.title} (${m.mode})", color = DiagColors.AccentOrange, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(m.desc, color = Color.White, fontSize = 12.sp)
                    }
                    Button(onClick = { onRunMode(m) }, enabled = isConnected, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                        Text("اجرا (${m.sampleCmd})", fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun TerminalScreen(
    log: String,
    isConnected: Boolean,
    onSend: (String) -> Unit
) {
    var cmd by remember { mutableStateOf("ATI") }
    val quickCmds = listOf("ATI", "ATDP", "ATRV", "0100", "010C", "0105", "03", "07", "0A", "0902")

    Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(quickCmds) { q ->
                AssistChip(onClick = { cmd = q; onSend(q) }, label = { Text(q, fontFamily = FontFamily.Monospace) })
            }
        }
        Surface(color = Color(0xFF070C10), shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
            Text(
                log,
                modifier = Modifier.padding(10.dp).verticalScroll(rememberScrollState()),
                color = DiagColors.AccentGreen,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = cmd,
                onValueChange = { cmd = it.uppercase() },
                modifier = Modifier.weight(1f),
                label = { Text("دستور AT / OBD") },
                singleLine = true
            )
            Button(onClick = { onSend(cmd) }, enabled = isConnected) {
                Text("ارسال")
            }
        }
    }
}

@Composable
fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = DiagColors.TextMuted, fontSize = 13.sp)
        Text(value, color = Color.White, fontWeight = FontWeight.Medium, fontSize = 13.sp, textAlign = TextAlign.End)
    }
}
