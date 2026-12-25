package com.lonak.diag

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SettingsAndLibraryScreen(
    library: ObdLibrary,
    settings: AppSettings,
    statusMessage: String,
    onUpdateSettings: (AppSettings) -> Unit,
    onPickLibraryFile: () -> Unit,
    onResetLibrary: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onExportPdf: () -> Unit
) {
    val paramPalette = listOf(0xFFE6EDF3L, 0xFFFFF59DL, 0xFFFFCC80L, 0xFFCFD8DCL, 0xFFFFFFFFL)
    val ecuPalette = listOf(0xFF00E676L, 0xFF76FF03L, 0xFF1DE9B6L, 0xFF00E5FFL, 0xFFFFAB40L)
    val stdPalette = listOf(0xFF40C4FFL, 0xFF448AFFL, 0xFF80D8FFL, 0xFFB388FFL, 0xFF90CAF9L)

    Column(
        modifier = Modifier.fillMaxSize().padding(12.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (statusMessage.isNotBlank()) {
            Surface(color = Color(0xFF103025), shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, DiagColors.AccentGreen), modifier = Modifier.fillMaxWidth()) {
                Text(statusMessage, color = DiagColors.AccentGreen, fontSize = 12.sp, modifier = Modifier.padding(10.dp))
            }
        }

        Surface(color = DiagColors.CardDark, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("تنظیمات ظاهری (رنگ، فونت، فول‌اسکرین)", color = DiagColors.AccentCyan, fontWeight = FontWeight.Bold, fontSize = 15.sp)

                ColorRow("رنگ فونت پارامترها", paramPalette, settings.paramFontColor) {
                    onUpdateSettings(settings.copy(paramFontColor = it))
                }
                ColorRow("رنگ مقادیر خوانده شده ECU (پیش‌فرض سبز)", ecuPalette, settings.ecuValueColor) {
                    onUpdateSettings(settings.copy(ecuValueColor = it))
                }
                ColorRow("رنگ مقادیر استاندارد (پیش‌فرض آبی)", stdPalette, settings.standardValueColor) {
                    onUpdateSettings(settings.copy(standardValueColor = it))
                }

                Text("اندازه فونت: ${settings.fontSizeSp.toInt()} sp", color = Color.White, fontSize = 13.sp)
                Slider(
                    value = settings.fontSizeSp,
                    onValueChange = { onUpdateSettings(settings.copy(fontSizeSp = it)) },
                    valueRange = 11f..20f
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("حالت فول‌اسکرین (سازگار با اندروید جدید)", color = Color.White, fontSize = 13.sp)
                    Switch(
                        checked = settings.fullScreen,
                        onCheckedChange = { onUpdateSettings(settings.copy(fullScreen = it)) }
                    )
                }
            }
        }

        Surface(color = DiagColors.CardDark, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("کتابخانه obdii (پوشه داخلی برنامه)", color = DiagColors.AccentCyan, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text("نسخه فعال: ${library.version}", color = Color.White, fontSize = 12.sp)
                Text("تعداد PID: ${library.pids.size} | خطاها (DTC): ${library.dtcDictionary.size} | عملگرها: ${library.actuators.size}", color = DiagColors.TextMuted, fontSize = 11.sp)
                Text("پشتیبانی از آپدیت با فایل: .json  |  .py  |  .h (#define PID_...)", color = DiagColors.AccentGreen, fontSize = 11.sp)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = onPickLibraryFile, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = DiagColors.AccentCyan)) {
                        Icon(Icons.Default.UploadFile, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("آپدیت از فایل", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    OutlinedButton(onClick = onResetLibrary, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("بازگشت به پیش‌فرض", fontSize = 11.sp)
                    }
                }
            }
        }

        Surface(color = DiagColors.CardDark, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("بکاپ، ایمپورت و گزارش PDF", color = DiagColors.AccentCyan, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = onExportBackup, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("بکاپ کامل", fontSize = 12.sp)
                    }
                    Button(onClick = onImportBackup, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ایمپورت بکاپ", fontSize = 12.sp)
                    }
                }
                Button(
                    onClick = onExportPdf,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = DiagColors.AccentOrange)
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("خروجی PDF گزارش پارامترهای خوانده شده", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ColorRow(label: String, palette: List<Long>, selected: Long, onSelect: (Long) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = Color.White, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            palette.forEach { hex ->
                val isSelected = hex == selected
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(if (isSelected) 2.5.dp else 1.dp, if (isSelected) Color.White else DiagColors.BorderSlate, CircleShape)
                        .clickable { onSelect(hex) }
                )
            }
        }
    }
}
