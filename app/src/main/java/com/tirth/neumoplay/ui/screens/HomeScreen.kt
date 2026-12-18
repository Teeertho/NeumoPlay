package com.tirth.neumoplay.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tirth.neumoplay.model.MediaType
import com.tirth.neumoplay.model.RecentItem
import com.tirth.neumoplay.ui.components.NeumoBadge
import com.tirth.neumoplay.ui.components.NeumoCard
import com.tirth.neumoplay.ui.components.NeumoIconButton
import com.tirth.neumoplay.ui.components.NeumoPillButton
import com.tirth.neumoplay.ui.components.neumorphicInset
import com.tirth.neumoplay.ui.theme.NeumoTheme
import com.tirth.neumoplay.util.MediaUtils

private enum class LibraryFilter(val label: String) {
    ALL("All"),
    LOTTIE("Lottie"),
    VIDEO("Video"),
    AUDIO("Audio")
}

@Composable
fun HomeScreen(
    recentItems: List<RecentItem>,
    onPickAnyFile: () -> Unit,
    onPickLottie: () -> Unit,
    onPickVideo: () -> Unit,
    onPickAudio: () -> Unit,
    onOpenDemoLottie: () -> Unit,
    onOpenRecent: (RecentItem) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onClearRecents: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = NeumoTheme.colors
    var filter by remember { mutableStateOf(LibraryFilter.ALL) }

    val filtered = remember(recentItems, filter) {
        when (filter) {
            LibraryFilter.ALL -> recentItems
            LibraryFilter.LOTTIE -> recentItems.filter { it.mediaType == MediaType.LOTTIE }
            LibraryFilter.VIDEO -> recentItems.filter { it.mediaType == MediaType.VIDEO }
            LibraryFilter.AUDIO -> recentItems.filter { it.mediaType == MediaType.AUDIO }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .windowInsetsPadding(
                WindowInsets.statusBars.union(WindowInsets.displayCutout).union(WindowInsets.navigationBars)
            ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Brand Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(palette.accent, palette.accentSecondary)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "NeumoPlay",
                            color = palette.onBackground,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp
                        )
                        Text(
                            text = "Video · Audio · Lottie",
                            color = palette.onSurfaceMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                NeumoIconButton(
                    icon = Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    onClick = onOpenSettings,
                    size = 48.dp
                )
            }
        }

        // Hero Open File Card
        item {
            NeumoCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 28.dp,
                elevation = 10.dp,
                accentGlow = true,
                onClick = onPickAnyFile
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        palette.accent.copy(alpha = 0.24f),
                                        palette.accentSecondary.copy(alpha = 0.20f)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Open File",
                            color = palette.onBackground,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "Play .json, .lottie, .mp4, .mkv, .mp3 & more with synced audio",
                            color = palette.onSurfaceMuted,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        }

        // Quick Category Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickActionCard(
                    title = "Lottie",
                    subtitle = ".json / .lottie",
                    icon = Icons.Rounded.AutoAwesome,
                    accent = palette.accentSecondary,
                    onClick = onPickLottie,
                    modifier = Modifier.weight(1f)
                )
                QuickActionCard(
                    title = "Video",
                    subtitle = ".mp4 / .mkv",
                    icon = Icons.Rounded.Movie,
                    accent = palette.accent,
                    onClick = onPickVideo,
                    modifier = Modifier.weight(1f)
                )
                QuickActionCard(
                    title = "Audio",
                    subtitle = ".mp3 / .wav",
                    icon = Icons.Rounded.MusicNote,
                    accent = Color(0xFFA78BFA),
                    onClick = onPickAudio,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Try Demo Lottie banner
        item {
            NeumoCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                elevation = 6.dp,
                onClick = onOpenDemoLottie
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(palette.accentSecondary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = palette.accentSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Preview Demo Lottie",
                                color = palette.onBackground,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "60 FPS orbit vector animation",
                                color = palette.onSurfaceMuted,
                                fontSize = 12.sp
                            )
                        }
                    }
                    NeumoBadge(text = "DEMO", accentColor = palette.accentSecondary)
                }
            }
        }

        // Recents Header + Filter Chips
        item {
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Recent Files",
                    color = palette.onBackground,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                if (recentItems.isNotEmpty()) {
                    NeumoPillButton(
                        text = "Clear",
                        icon = Icons.Rounded.DeleteOutline,
                        onClick = onClearRecents,
                        cornerRadius = 14.dp
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(LibraryFilter.entries) { chip ->
                    NeumoPillButton(
                        text = chip.label,
                        active = filter == chip,
                        onClick = { filter = chip },
                        cornerRadius = 16.dp
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .neumorphicInset(palette, cornerRadius = 24.dp)
                        .padding(vertical = 36.dp, horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = if (filter == LibraryFilter.LOTTIE) {
                                Icons.Rounded.AutoAwesome
                            } else {
                                Icons.Rounded.FolderOpen
                            },
                            contentDescription = null,
                            tint = palette.onSurfaceMuted,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = if (recentItems.isEmpty()) {
                                "No recent files yet"
                            } else {
                                "No ${filter.label.lowercase()} files in recents"
                            },
                            color = palette.onBackground,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Tap a file in any app and pick NeumoPlay from the bottom sheet, or open one above.",
                            color = palette.onSurfaceMuted,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.uriString }) { item ->
                RecentFileCard(
                    item = item,
                    onOpen = { onOpenRecent(item) },
                    onRemove = { onRemoveRecent(item.uriString) }
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun QuickActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = NeumoTheme.colors
    NeumoCard(
        modifier = modifier,
        cornerRadius = 22.dp,
        elevation = 7.dp,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                color = palette.onBackground,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = palette.onSurfaceMuted,
                fontSize = 10.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun RecentFileCard(
    item: RecentItem,
    onOpen: () -> Unit,
    onRemove: () -> Unit
) {
    val palette = NeumoTheme.colors
    val accent = when (item.mediaType) {
        MediaType.LOTTIE -> palette.accentSecondary
        MediaType.VIDEO -> palette.accent
        MediaType.AUDIO -> Color(0xFFA78BFA)
    }
    val icon = when (item.mediaType) {
        MediaType.LOTTIE -> Icons.Rounded.AutoAwesome
        MediaType.VIDEO -> Icons.Rounded.Movie
        MediaType.AUDIO -> Icons.Rounded.MusicNote
    }
    val progress = if (item.durationMs > 0L) {
        (item.lastPositionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    NeumoCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        elevation = 6.dp,
        onClick = onOpen
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.displayName,
                    color = palette.onBackground,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(5.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NeumoBadge(
                        text = MediaUtils.extensionBadge(item.displayName, item.mediaType),
                        accentColor = accent
                    )
                    if (item.durationMs > 0L) {
                        Text(
                            text = MediaUtils.formatTimeMs(item.durationMs),
                            color = palette.onSurfaceMuted,
                            fontSize = 11.sp
                        )
                    }
                    if (item.fileSizeBytes > 0L) {
                        Text(
                            text = MediaUtils.formatBytes(item.fileSizeBytes),
                            color = palette.onSurfaceMuted,
                            fontSize = 11.sp
                        )
                    }
                }
                if (progress > 0.01f && progress < 0.98f) {
                    Spacer(Modifier.height(7.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(palette.surfaceInset)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(accent)
                        )
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            NeumoIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Remove from recents",
                onClick = onRemove,
                size = 34.dp,
                iconSize = 16.dp,
                elevation = 3.dp
            )
        }
    }
}
