package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.data.WorkoutStatsSummary
import com.example.data.local.GrowthRecordEntity
import com.example.data.local.WorkoutSessionEntity
import com.example.ui.components.formatClock
import com.example.ui.theme.GreenBright
import com.example.ui.theme.GreenContainer
import com.example.ui.theme.GreenPrimary
import com.example.ui.theme.OrangeBright
import com.example.ui.theme.OrangeContainer
import com.example.ui.theme.OrangePrimary
import com.example.ui.theme.SkyBright
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.SurfaceCream
import com.example.ui.theme.SurfaceSkyTint

private enum class StatsRange(val label: String) {
    DAY("Ngày"),
    WEEK("Tuần"),
    MONTH("Tháng")
}

@Composable
fun StatsScreen(
    stats: WorkoutStatsSummary,
    workouts: List<WorkoutSessionEntity>,
    growthRecords: List<GrowthRecordEntity>,
    onAddGrowthRecord: (Float, Float, String) -> Unit,
    onDeleteGrowthRecord: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedRange by remember { mutableStateOf(StatsRange.DAY) }
    var showAddGrowthDialog by remember { mutableStateOf(false) }

    val chartPoints = remember(workouts, selectedRange) {
        buildChartPoints(workouts, selectedRange)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(SurfaceSkyTint, SurfaceCream)))
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    "Thống kê & Tăng trưởng",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold)
                )
            }

            // Summary KPI Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiTile("Tổng số nhảy", "${stats.totalJumps}", Icons.Rounded.BarChart, GreenPrimary, GreenContainer, Modifier.weight(1f))
                        KpiTile("Chuỗi ngày tập", "${stats.streakDays} ngày", Icons.Rounded.LocalFireDepartment, OrangePrimary, OrangeContainer, Modifier.weight(1f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiTile("Kỷ lục 1 lượt", "${stats.bestSetJumps} cái", Icons.Rounded.EmojiEvents, SkyPrimary, SkyContainer, Modifier.weight(1f))
                        KpiTile("Thời gian tập", "${stats.totalDurationSeconds / 60} phút", Icons.Rounded.Schedule, Color(0xFF7C3AED), Color(0xFFEDE9FE), Modifier.weight(1f))
                    }
                }
            }

            // Jump Activity Chart (Day / Week / Month)
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White,
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Biểu đồ nhảy dây", style = MaterialTheme.typography.titleLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatsRange.entries.forEach { range ->
                                    FilterChip(
                                        selected = selectedRange == range,
                                        onClick = { selectedRange = range },
                                        label = { Text(range.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = GreenPrimary,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                        }

                        if (workouts.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Chưa có buổi tập nào.\nHãy bắt đầu lượt nhảy đầu tiên để xem biểu đồ!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            BarChartCanvas(
                                points = chartPoints,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                chartPoints.forEach { (label, _) ->
                                    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            // Growth Tracker (Height & Weight - positive, zero weight-loss pressure!)
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White,
                    shadowElevation = 2.dp,
                    border = BorderStroke(1.5.dp, SkyContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Theo dõi chiều cao & cân nặng", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "Ghi lại sự lớn khôn tự nhiên của con",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = { showAddGrowthDialog = true },
                                modifier = Modifier.testTag("add_growth_record_btn")
                            ) {
                                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Ghi")
                            }
                        }

                        // Positive non-pressuring health note
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = GreenContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Nhảy dây giúp cơ thể dẻo dai, vui khỏe và hỗ trợ phát triển tự nhiên. Không đặt áp lực giảm cân hay mục tiêu cân nặng thấp cho trẻ.",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF14532D),
                                modifier = Modifier.padding(10.dp)
                            )
                        }

                        val latest = growthRecords.lastOrNull()
                        if (latest != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(color = SkyContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f)) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Height, null, tint = SkyPrimary)
                                        Spacer(Modifier.width(8.dp))
                                        Column {
                                            Text("Chiều cao", style = MaterialTheme.typography.labelSmall)
                                            Text("${"%.1f".format(latest.heightCm)} cm", style = MaterialTheme.typography.titleMedium, color = SkyPrimary)
                                        }
                                    }
                                }
                                Surface(color = OrangeContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f)) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.MonitorWeight, null, tint = OrangePrimary)
                                        Spacer(Modifier.width(8.dp))
                                        Column {
                                            Text("Cân nặng", style = MaterialTheme.typography.labelSmall)
                                            Text("${"%.1f".format(latest.weightKg)} kg", style = MaterialTheme.typography.titleMedium, color = OrangePrimary)
                                        }
                                    }
                                }
                            }
                        }

                        if (growthRecords.size >= 2) {
                            GrowthLineChartCanvas(
                                records = growthRecords,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                LegendDot(SkyBright, "Chiều cao (cm)")
                                Spacer(Modifier.width(16.dp))
                                LegendDot(OrangeBright, "Cân nặng (kg)")
                            }
                        } else if (growthRecords.isEmpty()) {
                            Text(
                                "Bấm nút \"Ghi\" để lưu số đo đầu tiên cho bé.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Growth history items
                        growthRecords.takeLast(4).reversed().forEach { rec ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        "${DateUtils.formatFullDate(rec.dateEpochDay)} • ${"%.1f".format(rec.heightCm)} cm • ${"%.1f".format(rec.weightKg)} kg",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    if (rec.note.isNotEmpty()) {
                                        Text(rec.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                IconButton(onClick = { onDeleteGrowthRecord(rec.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, "Xóa số đo", tint = Color(0xFF94A3B8))
                                }
                            }
                        }
                    }
                }
            }

            // Recent Workout History
            item {
                Text("Lịch sử tập luyện (${stats.totalSessions} buổi)", style = MaterialTheme.typography.titleLarge)
            }

            if (workouts.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Chưa có lịch sử tập luyện nào. Cùng bắt đầu nhảy dây thôi!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(workouts.take(20), key = { it.id }) { session ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White,
                        shadowElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    DateUtils.formatFullDate(session.dateEpochDay),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SkyPrimary
                                )
                                Text(
                                    "${session.totalJumps} cái • ${session.setsCompleted}/${session.totalSetsPlanned} lượt • ${formatClock(session.durationSeconds)}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Surface(color = OrangeContainer, shape = CircleShape) {
                                Text(
                                    "+${session.coinsEarned} xu",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = OrangePrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    if (showAddGrowthDialog) {
        var hText by remember { mutableStateOf(growthRecords.lastOrNull()?.heightCm?.toString() ?: "") }
        var wText by remember { mutableStateOf(growthRecords.lastOrNull()?.weightKg?.toString() ?: "") }
        var note by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAddGrowthDialog = false },
            shape = RoundedCornerShape(26.dp),
            title = { Text("Ghi chỉ số tăng trưởng", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = hText,
                        onValueChange = { hText = it; err = null },
                        label = { Text("Chiều cao (cm)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    OutlinedTextField(
                        value = wText,
                        onValueChange = { wText = it; err = null },
                        label = { Text("Cân nặng (kg)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it.take(60) },
                        label = { Text("Ghi chú (không bắt buộc)") },
                        singleLine = true
                    )
                    if (err != null) {
                        Text(err!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val h = hText.replace(',', '.').toFloatOrNull()
                    val w = wText.replace(',', '.').toFloatOrNull()
                    if (h == null || h !in 80f..210f || w == null || w !in 15f..120f) {
                        err = "Vui lòng nhập số đo hợp lệ (cao 80–210 cm, nặng 15–120 kg)."
                    } else {
                        onAddGrowthRecord(h, w, note)
                        showAddGrowthDialog = false
                    }
                }) { Text("Lưu") }
            },
            dismissButton = {
                TextButton(onClick = { showAddGrowthDialog = false }) { Text("Hủy") }
            }
        )
    }
}

@Composable
private fun KpiTile(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    container: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = CircleShape, color = container, modifier = Modifier.size(40.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, null, tint = accent, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = accent)
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(10.dp).background(color, CircleShape))
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun BarChartCanvas(points: List<Pair<String, Int>>, modifier: Modifier = Modifier) {
    val maxVal = (points.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
    Canvas(modifier = modifier) {
        val count = points.size.coerceAtLeast(1)
        val slotW = size.width / count
        val barW = slotW * 0.52f
        val maxH = size.height - 16f

        points.forEachIndexed { idx, (_, value) ->
            val ratio = (value.toFloat() / maxVal).coerceIn(0f, 1f)
            val barH = maxH * ratio
            val x = idx * slotW + (slotW - barW) / 2f
            val y = size.height - barH

            drawRoundRect(
                color = Color(0xFFE2F1EC),
                topLeft = Offset(x, 8f),
                size = Size(barW, maxH),
                cornerRadius = CornerRadius(14f, 14f)
            )
            if (value > 0) {
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(GreenBright, SkyBright)),
                    topLeft = Offset(x, y),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(14f, 14f)
                )
            }
        }
    }
}

@Composable
private fun GrowthLineChartCanvas(records: List<GrowthRecordEntity>, modifier: Modifier = Modifier) {
    val list = records.takeLast(10)
    Canvas(modifier = modifier) {
        if (list.size < 2) return@Canvas
        val minH = list.minOf { it.heightCm } - 2f
        val maxH = (list.maxOf { it.heightCm } + 2f).coerceAtLeast(minH + 1f)
        val minW = list.minOf { it.weightKg } - 1f
        val maxW = (list.maxOf { it.weightKg } + 1f).coerceAtLeast(minW + 1f)

        val stepX = size.width / (list.size - 1).coerceAtLeast(1)
        val hPath = Path()
        val wPath = Path()

        list.forEachIndexed { i, rec ->
            val x = i * stepX
            val hy = size.height - ((rec.heightCm - minH) / (maxH - minH)) * (size.height - 24f) - 12f
            val wy = size.height - ((rec.weightKg - minW) / (maxW - minW)) * (size.height - 24f) - 12f
            if (i == 0) {
                hPath.moveTo(x, hy)
                wPath.moveTo(x, wy)
            } else {
                hPath.lineTo(x, hy)
                wPath.lineTo(x, wy)
            }
            drawCircle(SkyBright, radius = 7f, center = Offset(x, hy))
            drawCircle(OrangeBright, radius = 7f, center = Offset(x, wy))
        }
        drawPath(hPath, SkyBright, style = Stroke(width = 6f, cap = StrokeCap.Round))
        drawPath(wPath, OrangeBright, style = Stroke(width = 6f, cap = StrokeCap.Round))
    }
}

private fun buildChartPoints(
    workouts: List<WorkoutSessionEntity>,
    range: StatsRange
): List<Pair<String, Int>> {
    val todayEpoch = DateUtils.todayEpochDay()
    return when (range) {
        StatsRange.DAY -> {
            (6 downTo 0).map { offset ->
                val epoch = todayEpoch - offset.toLong()
                val sum = workouts.filter { it.dateEpochDay == epoch }.sumOf { it.totalJumps }
                DateUtils.formatDayMonth(epoch) to sum
            }
        }
        StatsRange.WEEK -> {
            (3 downTo 0).map { weekOffset ->
                val end = todayEpoch - weekOffset * 7L
                val start = end - 6L
                val sum = workouts.filter { it.dateEpochDay in start..end }.sumOf { it.totalJumps }
                (if (weekOffset == 0) "Nay" else "T-${weekOffset + 1}") to sum
            }
        }
        StatsRange.MONTH -> {
            (3 downTo 0).map { monthOffset ->
                val (year, month, label) = DateUtils.monthKeyOffset(monthOffset)
                val sum = workouts.filter {
                    val (wy, wm) = DateUtils.yearMonthKey(it.dateEpochDay)
                    wy == year && wm == month
                }.sumOf { it.totalJumps }
                label to sum
            }
        }
    }
}
