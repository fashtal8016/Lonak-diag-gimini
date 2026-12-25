package com.lonak.diag

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

@Composable
fun LiveParametersScreen(
    library: ObdLibrary,
    selectedLiveIds: List<String>,
    liveValues: Map<String, Float>,
    settings: AppSettings,
    onUpdateSelected: (List<String>) -> Unit,
    onExportPdf: () -> Unit
) {
    val activePids = remember(library, selectedLiveIds) {
        library.pids.filter { selectedLiveIds.contains(it.id) }
    }
    val pageSize = 10
    val totalPages = maxOf(1, (activePids.size + pageSize - 1) / pageSize)
    var currentPage by remember { mutableIntStateOf(0) }
    if (currentPage >= totalPages) currentPage = totalPages - 1
    var showEditDialog by remember { mutableStateOf(false) }

    val pageItems = activePids.drop(currentPage * pageSize).take(pageSize)
    val paramColor = Color(settings.paramFontColor)
    val valColor = Color(settings.ecuValueColor)
    val stdColor = Color(settings.standardValueColor)

    Column(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { showEditDialog = true },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = DiagColors.AccentCyan)
            ) {
                Icon(Icons.Default.Edit, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("ادیت پارامترها", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            Button(
                onClick = onExportPdf,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = DiagColors.AccentOrange)
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("گزارش PDF", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        Surface(color = DiagColors.PanelDark, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("پارامتر (از obdii)", modifier = Modifier.weight(1.6f), color = paramColor, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text("مقدار ECU", modifier = Modifier.weight(1.0f), color = valColor, fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.Center)
                Text("استاندارد", modifier = Modifier.weight(1.2f), color = stdColor, fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.End)
            }
        }

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(pageItems) { spec ->
                val v = liveValues[spec.id]
                val vText = if (v != null) String.format(Locale.US, "%.2f %s", v, spec.unit) else "--"
                Surface(
                    color = DiagColors.CardDark,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.8.dp, DiagColors.BorderSlate),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1.6f)) {
                            Text(spec.name, color = paramColor, fontSize = settings.fontSizeSp.sp, fontWeight = FontWeight.SemiBold)
                            Text("${spec.command}${if (spec.define.isNotEmpty()) " • ${spec.define}" else ""}", color = DiagColors.TextMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                        }
                        Text(
                            vText,
                            modifier = Modifier.weight(1.0f),
                            color = valColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = settings.fontSizeSp.sp,
                            fontFamily = FontFamily.Monospace,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            spec.standard,
                            modifier = Modifier.weight(1.2f),
                            color = stdColor,
                            fontSize = (settings.fontSizeSp - 2f).coerceAtLeast(10f).sp,
                            textAlign = TextAlign.End
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(onClick = { if (currentPage > 0) currentPage-- }, enabled = currentPage > 0) {
                Text("صفحه قبل")
            }
            Text("صفحه ${currentPage + 1} از $totalPages  (${activePids.size} پارامتر)", color = Color.White, fontSize = 12.sp)
            OutlinedButton(onClick = { if (currentPage < totalPages - 1) currentPage++ }, enabled = currentPage < totalPages - 1) {
                Text("صفحه بعد")
            }
        }
    }

    if (showEditDialog) {
        MultiSelectDialog(
            title = "انتخاب پارامترهای زنده",
            items = library.pids.map { it.id to it.name },
            initiallySelected = selectedLiveIds,
            onDismiss = { showEditDialog = false },
            onSave = {
                onUpdateSelected(it)
                showEditDialog = false
            }
        )
    }
}

@Composable
fun LiveChartsScreen(
    library: ObdLibrary,
    selectedChartIds: List<String>,
    liveValues: Map<String, Float>,
    chartHistory: Map<String, List<Float>>,
    settings: AppSettings,
    onUpdateCharts: (List<String>) -> Unit
) {
    var showAddEditDialog by remember { mutableStateOf(false) }
    val activeCharts = remember(library, selectedChartIds) {
        selectedChartIds.mapNotNull { id -> library.pids.find { it.id == id } }
    }

    Column(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("داشبورد منحنی زنده (${activeCharts.size} نمودار)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Button(
                onClick = { showAddEditDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = DiagColors.AccentCyan),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("افزودن / حذف از obdii", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (activeCharts.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("هیچ نموداری انتخاب نشده است.", color = DiagColors.TextMuted)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
                items(activeCharts, key = { it.id }) { spec ->
                    val points = chartHistory[spec.id] ?: emptyList()
                    val current = liveValues[spec.id]
                    Surface(
                        color = DiagColors.CardDark,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, DiagColors.BorderSlate),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(spec.name, color = Color(settings.paramFontColor), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("استاندارد: ${spec.standard}", color = Color(settings.standardValueColor), fontSize = 10.sp)
                                }
                                Text(
                                    if (current != null) String.format(Locale.US, "%.2f %s", current, spec.unit) else "--",
                                    color = Color(settings.ecuValueColor),
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 14.sp
                                )
                                IconButton(onClick = { onUpdateCharts(selectedChartIds - spec.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف", tint = DiagColors.AccentRed, modifier = Modifier.size(18.dp))
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            LineChartCanvas(
                                points = points,
                                minVal = spec.min,
                                maxVal = spec.max,
                                lineColor = Color(settings.ecuValueColor),
                                modifier = Modifier.fillMaxWidth().height(92.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddEditDialog) {
        MultiSelectDialog(
            title = "مدیریت نمودارها از کتابخانه obdii",
            items = library.pids.map { it.id to "${it.name} (${it.command})" },
            initiallySelected = selectedChartIds,
            onDismiss = { showAddEditDialog = false },
            onSave = {
                onUpdateCharts(it)
                showAddEditDialog = false
            }
        )
    }
}

@Composable
private fun LineChartCanvas(points: List<Float>, minVal: Float, maxVal: Float, lineColor: Color, modifier: Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val range = (maxVal - minVal).takeIf { it > 0f } ?: 1f

        for (i in 0..3) {
            val gy = h * i / 3f
            drawLine(color = Color(0xFF26323F), start = Offset(0f, gy), end = Offset(w, gy), strokeWidth = 1f)
        }
        if (points.size >= 2) {
            val path = Path()
            val step = w / (points.size - 1).coerceAtLeast(1)
            points.forEachIndexed { idx, value ->
                val norm = ((value - minVal) / range).coerceIn(0f, 1f)
                val x = idx * step
                val y = h - (norm * (h - 6f) + 3f)
                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path = path, color = lineColor, style = Stroke(width = 3f))
        }
    }
}

@Composable
fun ActuatorTestsScreen(
    library: ObdLibrary,
    favoriteIds: List<String>,
    actuatorResults: Map<String, String>,
    isConnected: Boolean,
    settings: AppSettings,
    onToggleFavorite: (String) -> Unit,
    onUpdateFavorites: (List<String>) -> Unit,
    onRunActuator: (ActuatorItem) -> Unit
) {
    val allGroups = remember(library) {
        listOf("همه", "دلخواه ★") + library.actuators.map { it.group }.distinct()
    }
    var selectedGroup by remember { mutableStateOf("همه") }
    var currentPage by remember { mutableIntStateOf(0) }
    var showFavEditor by remember { mutableStateOf(false) }

    val filtered = remember(library, selectedGroup, favoriteIds) {
        when (selectedGroup) {
            "همه" -> library.actuators
            "دلخواه ★" -> library.actuators.filter { favoriteIds.contains(it.id) }
            else -> library.actuators.filter { it.group == selectedGroup }
        }
    }

    val pageSize = 10
    val totalPages = maxOf(1, (filtered.size + pageSize - 1) / pageSize)
    if (currentPage >= totalPages) currentPage = totalPages - 1
    val pageItems = filtered.drop(currentPage * pageSize).take(pageSize)

    Column(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(allGroups) { grp ->
                FilterChip(
                    selected = selectedGroup == grp,
                    onClick = { selectedGroup = grp; currentPage = 0 },
                    label = { Text(grp, fontSize = 12.sp) }
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "گروه: $selectedGroup (${filtered.size} مورد)",
                color = DiagColors.TextMuted,
                fontSize = 12.sp
            )
            OutlinedButton(onClick = { showFavEditor = true }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFFCA28), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("ادیت منوی دلخواه", fontSize = 11.sp)
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("هنوز موردی به منوی دلخواه اضافه نشده است.", color = DiagColors.TextMuted)
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(pageItems, key = { it.id }) { item ->
                    val isFav = favoriteIds.contains(item.id)
                    val result = actuatorResults[item.id]
                    Surface(
                        color = DiagColors.CardDark,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.8.dp, if (item.type == "test") DiagColors.AccentOrange else DiagColors.BorderSlate),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(onClick = { onToggleFavorite(item.id) }, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    if (isFav) Icons.Default.Star else Icons.Default.StarBorder,
                                    contentDescription = "دلخواه",
                                    tint = if (isFav) Color(0xFFFFCA28) else DiagColors.TextMuted
                                )
                            }
                            Column(modifier = Modifier.weight(1f).padding(horizontal = 6.dp)) {
                                Text(item.name, color = Color(settings.paramFontColor), fontWeight = FontWeight.Bold, fontSize = settings.fontSizeSp.sp)
                                Text("گروه: ${item.group} | ${item.mode}: ${item.command}", color = DiagColors.TextMuted, fontSize = 10.sp)
                                Text("استاندارد: ${item.standard}", color = Color(settings.standardValueColor), fontSize = 10.sp)
                                if (!result.isNullOrBlank()) {
                                    Text("پاسخ: $result", color = Color(settings.ecuValueColor), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                                }
                            }
                            Button(
                                onClick = { onRunActuator(item) },
                                enabled = isConnected,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (item.type == "test") DiagColors.AccentOrange else DiagColors.AccentCyan
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(if (item.type == "test") "تست" else "خواندن", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(onClick = { if (currentPage > 0) currentPage-- }, enabled = currentPage > 0) {
                Text("صفحه قبل")
            }
            Text("صفحه ${currentPage + 1} از $totalPages", color = Color.White, fontSize = 12.sp)
            OutlinedButton(onClick = { if (currentPage < totalPages - 1) currentPage++ }, enabled = currentPage < totalPages - 1) {
                Text("صفحه بعد")
            }
        }
    }

    if (showFavEditor) {
        MultiSelectDialog(
            title = "تیک زدن تست عملگرهای دلخواه",
            items = library.actuators.map { it.id to "${it.name} [${it.group}]" },
            initiallySelected = favoriteIds,
            onDismiss = { showFavEditor = false },
            onSave = {
                onUpdateFavorites(it)
                showFavEditor = false
            }
        )
    }
}

@Composable
fun MultiSelectDialog(
    title: String,
    items: List<Pair<String, String>>,
    initiallySelected: List<String>,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit
) {
    val checked = remember { mutableStateMapOf<String, Boolean>().apply {
        initiallySelected.forEach { this[it] = true }
    }}
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                items(items) { (id, label) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked[id] == true,
                            onCheckedChange = { checked[id] = it }
                        )
                        Text(label, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(items.map { it.first }.filter { checked[it] == true })
            }) {
                Text("ذخیره")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("بستن") }
        }
    )
}
