package com.shengjing.radio.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shengjing.radio.data.Station
import com.shengjing.radio.data.StationRepository
import com.shengjing.radio.ui.theme.CardSurface
import com.shengjing.radio.ui.theme.CardSurfaceActive
import com.shengjing.radio.ui.theme.ErrorRose
import com.shengjing.radio.ui.theme.GoldBright
import com.shengjing.radio.ui.theme.GoldLight
import com.shengjing.radio.ui.theme.GoldMain
import com.shengjing.radio.ui.theme.LiveGreen
import com.shengjing.radio.ui.theme.ObsidianBg
import com.shengjing.radio.ui.theme.RubyGlow
import com.shengjing.radio.ui.theme.TextPrimary
import com.shengjing.radio.ui.theme.TextSecondary
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun RadioScreen(
    currentStation: Station?,
    isPlaying: Boolean,
    isLoading: Boolean,
    errorText: String?,
    liveBitrateKbps: Int?,
    liveProgram: String?,
    usingBackup: Boolean,
    favorites: Set<String>,
    sleepMinutesLeft: Int,
    onSelectStation: (Station) -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleBackup: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onCycleSleepTimer: () -> Unit
) {
    val context = LocalContext.current
    var activeRegion by remember { mutableStateOf("全部") }
    var searchQuery by remember { mutableStateOf("") }

    val filteredStations = remember(activeRegion, searchQuery, favorites) {
        val q = searchQuery.trim().lowercase()
        StationRepository.stations.filter { s ->
            val matchRegion = when (activeRegion) {
                "全部" -> true
                "收藏" -> favorites.contains(s.id)
                else -> s.region == activeRegion
            }
            val matchQuery = q.isEmpty() ||
                s.name.lowercase().contains(q) ||
                s.freq.lowercase().contains(q) ||
                s.category.lowercase().contains(q) ||
                s.desc.lowercase().contains(q)
            matchRegion && matchQuery
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF1A130B),
                        ObsidianBg,
                        RubyGlow.copy(alpha = 0.25f),
                        ObsidianBg
                    )
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                TopHeader(
                    sleepMinutesLeft = sleepMinutesLeft,
                    onCycleSleepTimer = onCycleSleepTimer,
                    onShareM3u = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "chinese-talk-radio.m3u")
                            putExtra(Intent.EXTRA_TEXT, StationRepository.exportM3u())
                        }
                        context.startActivity(Intent.createChooser(intent, "分享 M3U 播放列表"))
                    }
                )
            }

            item {
                HeroConsoleCard(
                    station = currentStation,
                    isPlaying = isPlaying,
                    isLoading = isLoading,
                    errorText = errorText,
                    liveBitrateKbps = liveBitrateKbps,
                    liveProgram = liveProgram,
                    usingBackup = usingBackup,
                    isFavorite = currentStation?.let { favorites.contains(it.id) } ?: false,
                    onTogglePlayPause = onTogglePlayPause,
                    onPrev = onPrev,
                    onNext = onNext,
                    onToggleBackup = onToggleBackup,
                    onToggleFavorite = { currentStation?.let { onToggleFavorite(it.id) } },
                    onCopyUrl = {
                        currentStation?.let { st ->
                            val url = if (usingBackup && st.backupUrl != null) st.backupUrl else st.url
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("radio_url", url))
                            Toast.makeText(context, "已复制电台直链", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }

            item {
                RegionTabs(
                    activeRegion = activeRegion,
                    favCount = favorites.size,
                    onSelectRegion = { activeRegion = it }
                )
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("搜索电台名称、频率或简介...", color = TextSecondary.copy(alpha = 0.6f), fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = GoldBright.copy(alpha = 0.7f)) },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GoldBright,
                        unfocusedBorderColor = GoldMain.copy(alpha = 0.25f),
                        focusedContainerColor = Color.Black.copy(alpha = 0.35f),
                        unfocusedContainerColor = Color.Black.copy(alpha = 0.25f),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            items(filteredStations, key = { it.id }) { station ->
                val isActive = currentStation?.id == station.id
                val bitrateText = if (isActive && liveBitrateKbps != null) {
                    "$liveBitrateKbps kbps"
                } else {
                    station.bitrateLabel
                }
                StationCard(
                    station = station,
                    isActive = isActive,
                    isPlaying = isActive && isPlaying,
                    isFavorite = favorites.contains(station.id),
                    bitrateText = bitrateText,
                    liveProgram = if (isActive) liveProgram else null,
                    onClick = { onSelectStation(station) },
                    onToggleFavorite = { onToggleFavorite(station.id) }
                )
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun TopHeader(
    sleepMinutesLeft: Int,
    onCycleSleepTimer: () -> Unit,
    onShareM3u: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(GoldMain.copy(alpha = 0.32f), RubyGlow.copy(alpha = 0.55f)))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Radio, contentDescription = null, tint = GoldLight, modifier = Modifier.size(20.dp))
            }
            Column {
                Text(
                    text = "声境典藏",
                    color = GoldLight,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "SG · TW · CN 华语谈话电台",
                    color = TextSecondary,
                    fontSize = 10.sp,
                    letterSpacing = 1.sp
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.06f),
                border = BorderStroke(1.dp, GoldMain.copy(alpha = 0.28f)),
                modifier = Modifier.clickable { onCycleSleepTimer() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Default.NightsStay, contentDescription = null, tint = GoldBright, modifier = Modifier.size(14.dp))
                    Text(
                        text = if (sleepMinutesLeft > 0) "${sleepMinutesLeft}m" else "休眠",
                        color = GoldLight,
                        fontSize = 11.sp
                    )
                }
            }
            IconButton(onClick = onShareM3u) {
                Icon(Icons.Default.Share, contentDescription = "导出 M3U", tint = GoldBright, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun HeroConsoleCard(
    station: Station?,
    isPlaying: Boolean,
    isLoading: Boolean,
    errorText: String?,
    liveBitrateKbps: Int?,
    liveProgram: String?,
    usingBackup: Boolean,
    isFavorite: Boolean,
    onTogglePlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleBackup: () -> Unit,
    onToggleFavorite: () -> Unit,
    onCopyUrl: () -> Unit
) {
    val bitrateText = when {
        station == null -> "--"
        liveBitrateKbps != null -> "$liveBitrateKbps kbps"
        else -> station.bitrateLabel
    }
    val dialNum = when {
        station == null -> "--"
        liveBitrateKbps != null -> liveBitrateKbps.toString()
        station.bitrateNum != null -> station.bitrateNum.toString()
        else -> "HD"
    }
    val dialUnit = if (liveBitrateKbps != null || station?.bitrateNum != null) "KBPS" else (station?.format ?: "LIVE")

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface.copy(alpha = 0.92f)),
        border = BorderStroke(1.dp, GoldMain.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF281F12).copy(alpha = 0.45f), Color.Transparent, RubyGlow.copy(alpha = 0.25f))
                    )
                )
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AcousticDial(
                regionCode = station?.regionCode ?: "LIVE",
                centerValue = dialNum,
                centerUnit = dialUnit,
                isPlaying = isPlaying,
                isLoading = isLoading
            )

            Spacer(modifier = Modifier.height(12.dp))

            val statusLabel = when {
                errorText != null -> "连接失败"
                isLoading -> "连接直播流中..."
                isPlaying -> "直播中 · 正在播放"
                station != null -> "已暂停"
                else -> "点击下方电台开始播放"
            }
            val statusColor = when {
                errorText != null -> ErrorRose
                isPlaying -> LiveGreen
                else -> GoldBright
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = statusColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f))
            ) {
                Text(
                    text = statusLabel,
                    color = statusColor,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = station?.name ?: "选择一座声音频率",
                color = GoldLight,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = if (station != null) {
                    "${station.region} · ${station.freq} · ${station.format} · 码率: $bitrateText${if (usingBackup) " (备用线)" else ""}"
                } else {
                    "已收录新加坡、台湾与中国大陆 30 个新闻谈话电台"
                },
                color = TextSecondary,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (station != null && !liveProgram.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = GoldMain.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = null,
                            tint = GoldBright,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "正在播出 · $liveProgram",
                            color = GoldLight,
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (errorText != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorText,
                    color = ErrorRose,
                    fontSize = 11.sp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IconButton(onClick = onToggleFavorite, enabled = station != null) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Star else Icons.Outlined.StarOutline,
                        contentDescription = "收藏",
                        tint = if (isFavorite) GoldBright else TextSecondary
                    )
                }
                IconButton(onClick = onPrev) {
                    Icon(Icons.Default.SkipPrevious, contentDescription = "上一台", tint = GoldLight, modifier = Modifier.size(28.dp))
                }
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(GoldLight, GoldMain, Color(0xFF9B7419))))
                        .clickable { onTogglePlayPause() },
                    contentAlignment = Alignment.Center
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(color = Color(0xFF161108), strokeWidth = 2.5.dp, modifier = Modifier.size(24.dp))
                    } else {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "播放/暂停",
                            tint = Color(0xFF161108),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                IconButton(onClick = onNext) {
                    Icon(Icons.Default.SkipNext, contentDescription = "下一台", tint = GoldLight, modifier = Modifier.size(28.dp))
                }
                IconButton(onClick = onCopyUrl, enabled = station != null) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "复制直链", tint = TextSecondary, modifier = Modifier.size(20.dp))
                }
            }

            if (station?.backupUrl != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = GoldMain.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, GoldMain.copy(alpha = 0.35f)),
                    modifier = Modifier.clickable { onToggleBackup() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = GoldBright, modifier = Modifier.size(13.dp))
                        Text(
                            text = if (usingBackup) "切回主线路" else "切换备用线路",
                            color = GoldBright,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AcousticDial(
    regionCode: String,
    centerValue: String,
    centerUnit: String,
    isPlaying: Boolean,
    isLoading: Boolean
) {
    val transition = rememberInfiniteTransition(label = "dial")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isPlaying) 3200 else 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    Box(modifier = Modifier.size(156.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val innerR = size.minDimension * 0.34f
            val ticks = 48
            for (i in 0 until ticks) {
                val angle = (i.toFloat() / ticks) * Math.PI * 2.0 + phase * 0.25
                val len = when {
                    isPlaying -> 8f + ((sin(phase * 3 + i * 0.55) * 0.5 + 0.5) * 26f).toFloat()
                    isLoading -> 8f + ((sin(phase * 2 + i * 0.4) * 0.5 + 0.5) * 12f).toFloat()
                    i % 4 == 0 -> 14f
                    else -> 7f
                }
                val start = Offset(
                    cx + (cos(angle) * innerR).toFloat(),
                    cy + (sin(angle) * innerR).toFloat()
                )
                val end = Offset(
                    cx + (cos(angle) * (innerR + len)).toFloat(),
                    cy + (sin(angle) * (innerR + len)).toFloat()
                )
                drawLine(
                    color = if (isPlaying) GoldBright.copy(alpha = 0.85f) else GoldMain.copy(alpha = 0.32f),
                    start = start,
                    end = end,
                    strokeWidth = if (i % 4 == 0) 4f else 2.5f,
                    cap = StrokeCap.Round
                )
            }
            drawCircle(
                color = GoldMain.copy(alpha = 0.4f),
                radius = innerR - 6f,
                style = Stroke(width = 2.5f)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(regionCode, color = GoldBright.copy(alpha = 0.8f), fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.SemiBold)
            Text(centerValue, color = GoldLight, fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            Text(centerUnit, color = TextSecondary, fontSize = 9.sp, letterSpacing = 1.sp)
        }
    }
}

@Composable
private fun RegionTabs(
    activeRegion: String,
    favCount: Int,
    onSelectRegion: (String) -> Unit
) {
    val tabs = listOf(
        "全部" to "全部 (${StationRepository.stations.size})",
        "新加坡" to "新加坡 (${StationRepository.stations.count { it.region == "新加坡" }})",
        "台湾" to "台湾 (${StationRepository.stations.count { it.region == "台湾" }})",
        "中国大陆" to "中国大陆 (${StationRepository.stations.count { it.region == "中国大陆" }})",
        "收藏" to "★ 收藏 ($favCount)"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tabs.forEach { (key, label) ->
            val selected = activeRegion == key
            Surface(
                shape = RoundedCornerShape(50),
                color = if (selected) GoldMain.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.04f),
                border = BorderStroke(1.dp, if (selected) GoldBright else GoldMain.copy(alpha = 0.2f)),
                modifier = Modifier.clickable { onSelectRegion(key) }
            ) {
                Text(
                    text = label,
                    color = if (selected) GoldLight else TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun StationCard(
    station: Station,
    isActive: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    bitrateText: String,
    liveProgram: String?,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = if (isActive) CardSurfaceActive else CardSurface),
        border = BorderStroke(1.dp, if (isActive) GoldBright else GoldMain.copy(alpha = 0.16f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = GoldMain.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, GoldMain.copy(alpha = 0.3f))
                    ) {
                        Text(
                            text = station.region,
                            color = GoldBright,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Text(station.freq, color = TextSecondary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                }

                IconButton(onClick = onToggleFavorite, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Star else Icons.Outlined.StarOutline,
                        contentDescription = "收藏",
                        tint = if (isFavorite) GoldBright else TextSecondary.copy(alpha = 0.6f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = station.name,
                    color = if (isActive) GoldLight else TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(if (isPlaying) GoldMain else GoldMain.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = if (isPlaying) Color(0xFF161108) else GoldBright,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = station.desc,
                color = TextSecondary,
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (!liveProgram.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = null,
                        tint = GoldBright,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "正在播出：$liveProgram",
                        color = GoldLight,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(station.category, color = GoldBright.copy(alpha = 0.7f), fontSize = 11.sp)
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color.Black.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, GoldMain.copy(alpha = 0.22f))
                ) {
                    Text(
                        text = bitrateText,
                        color = GoldLight,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
