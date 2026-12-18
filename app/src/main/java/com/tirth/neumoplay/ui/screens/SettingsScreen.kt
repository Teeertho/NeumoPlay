package com.tirth.neumoplay.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tirth.neumoplay.model.AppSettings
import com.tirth.neumoplay.model.LottieEngine
import com.tirth.neumoplay.model.LottieRenderMode
import com.tirth.neumoplay.ui.components.NeumoBadge
import com.tirth.neumoplay.ui.components.NeumoCard
import com.tirth.neumoplay.ui.components.NeumoIconButton
import com.tirth.neumoplay.ui.components.NeumoPillButton
import com.tirth.neumoplay.ui.components.NeumoSlider
import com.tirth.neumoplay.ui.components.neumorphicInset
import com.tirth.neumoplay.ui.theme.NeumoTheme
import com.tirth.neumoplay.util.MediaUtils
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: AppSettings,
    cacheSizeBytes: Long,
    onBack: () -> Unit,
    onSkipSecondsChange: (Int) -> Unit,
    onDarkThemeChange: (Boolean) -> Unit,
    onAutoLoopLottieChange: (Boolean) -> Unit,
    onAutoLoopMediaChange: (Boolean) -> Unit,
    onRememberVolumeChange: (Boolean) -> Unit,
    onLottieEngineChange: (LottieEngine) -> Unit,
    onLottieRenderModeChange: (LottieRenderMode) -> Unit,
    onShowFrameCounterChange: (Boolean) -> Unit,
    onAutoRotateChange: (Boolean) -> Unit,
    onClearCache: () -> Long,
    modifier: Modifier = Modifier
) {
    val palette = NeumoTheme.colors
    var currentCacheBytes by remember(cacheSizeBytes) { mutableLongStateOf(cacheSizeBytes) }
    var cacheClearedBanner by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .windowInsetsPadding(
                WindowInsets.statusBars.union(WindowInsets.displayCutout).union(WindowInsets.navigationBars)
            )
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NeumoIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                onClick = onBack,
                size = 46.dp
            )
            Spacer(Modifier.width(16.dp))
            Column {
                Text(
                    text = "Settings",
                    color = palette.onBackground,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Customize playback, Lottie & UI",
                    color = palette.onSurfaceMuted,
                    fontSize = 13.sp
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        // Double-Tap Skip Duration Card (1–10 seconds)
        SectionTitle("GESTURES & SEEK")
        Spacer(Modifier.height(10.dp))
        NeumoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 26.dp) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Double-Tap Skip",
                            color = palette.onBackground,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Rewind or skip ahead by ${settings.skipSeconds} seconds",
                            color = palette.onSurfaceMuted,
                            fontSize = 12.sp
                        )
                    }
                    NeumoBadge(
                        text = "${settings.skipSeconds}s",
                        accentColor = palette.accent
                    )
                }

                Spacer(Modifier.height(16.dp))

                // Preview pills showing -Ns / +Ns
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .neumorphicInset(palette, cornerRadius = 18.dp)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.FastRewind,
                            contentDescription = null,
                            tint = palette.accentSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "-${settings.skipSeconds}s",
                            color = palette.onBackground,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                    Text(
                        text = "Double tap left / right",
                        color = palette.onSurfaceMuted,
                        fontSize = 11.sp
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "+${settings.skipSeconds}s",
                            color = palette.onBackground,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.FastForward,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NeumoIconButton(
                        icon = Icons.Rounded.Remove,
                        contentDescription = "Decrease skip seconds",
                        onClick = { onSkipSecondsChange((settings.skipSeconds - 1).coerceAtLeast(1)) },
                        size = 40.dp,
                        iconSize = 20.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    NeumoSlider(
                        value = (settings.skipSeconds - 1) / 9f,
                        onValueChange = { fraction ->
                            val sec = (1 + (fraction * 9f).roundToInt()).coerceIn(1, 10)
                            if (sec != settings.skipSeconds) onSkipSecondsChange(sec)
                        },
                        modifier = Modifier.weight(1f),
                        trackHeight = 9.dp,
                        thumbRadius = 10.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    NeumoIconButton(
                        icon = Icons.Rounded.Add,
                        contentDescription = "Increase skip seconds",
                        onClick = { onSkipSecondsChange((settings.skipSeconds + 1).coerceAtMost(10)) },
                        size = 40.dp,
                        iconSize = 20.dp
                    )
                }

                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf(1, 3, 5, 8, 10).forEach { sec ->
                        val selected = settings.skipSeconds == sec
                        Text(
                            text = "${sec}s",
                            color = if (selected) palette.accent else palette.onSurfaceMuted,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { onSkipSecondsChange(sec) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(22.dp))

        // Appearance
        SectionTitle("APPEARANCE")
        Spacer(Modifier.height(10.dp))
        NeumoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 26.dp) {
            SettingsToggleRow(
                icon = if (settings.darkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                title = "Dark Neumorphism",
                subtitle = if (settings.darkTheme) "Soft charcoal UI for comfortable viewing" else "Soft porcelain light UI",
                checked = settings.darkTheme,
                onCheckedChange = onDarkThemeChange
            )
        }

        Spacer(Modifier.height(22.dp))

        // Lottie Engine
        SectionTitle("LOTTIE ENGINE")
        Spacer(Modifier.height(10.dp))
        NeumoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 26.dp) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Playback Engine",
                    color = palette.onBackground,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "Bodymovin SVG matches After Effects 1:1 (masks, text, effects, expressions & merge paths)",
                    color = palette.onSurfaceMuted,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LottieEngine.entries.forEach { eng ->
                        val shortLabel = when (eng) {
                            LottieEngine.BODYMOVIN_SVG -> "SVG"
                            LottieEngine.BODYMOVIN_CANVAS -> "Canvas"
                            LottieEngine.NATIVE_ANDROID -> "Native"
                        }
                        NeumoPillButton(
                            text = shortLabel,
                            active = settings.lottieEngine == eng,
                            primary = settings.lottieEngine == eng,
                            onClick = { onLottieEngineChange(eng) },
                            modifier = Modifier.weight(1f),
                            cornerRadius = 15.dp
                        )
                    }
                }

                if (settings.lottieEngine == LottieEngine.NATIVE_ANDROID) {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Native Renderer Mode",
                        color = palette.onBackground,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "Software is recommended for complex masks & mattes",
                        color = palette.onSurfaceMuted,
                        fontSize = 11.5.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LottieRenderMode.entries.forEach { mode ->
                            NeumoPillButton(
                                text = mode.label,
                                active = settings.lottieRenderMode == mode,
                                primary = settings.lottieRenderMode == mode,
                                onClick = { onLottieRenderModeChange(mode) },
                                modifier = Modifier.weight(1f),
                                cornerRadius = 15.dp
                            )
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(palette.borderSubtle)
                )
                Spacer(Modifier.height(6.dp))

                SettingsToggleRow(
                    icon = Icons.Rounded.Loop,
                    title = "Auto-loop Lottie files",
                    subtitle = "Replay animation and audio continuously",
                    checked = settings.autoLoopLottie,
                    onCheckedChange = onAutoLoopLottieChange,
                    padHorizontal = false
                )

                SettingsToggleRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Show frame counter",
                    subtitle = "Display live frame number & FPS badge",
                    checked = settings.showFrameCounter,
                    onCheckedChange = onShowFrameCounterChange,
                    padHorizontal = false
                )
            }
        }

        Spacer(Modifier.height(22.dp))

        // Video & Audio Playback
        SectionTitle("PLAYBACK")
        Spacer(Modifier.height(10.dp))
        NeumoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 26.dp) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                SettingsToggleRow(
                    icon = Icons.Rounded.Movie,
                    title = "Auto-loop videos & audio",
                    subtitle = "Repeat standard media when finished",
                    checked = settings.autoLoopMedia,
                    onCheckedChange = onAutoLoopMediaChange,
                    padHorizontal = false
                )
                SettingsToggleRow(
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    title = "Remember volume level",
                    subtitle = "Keep your last in-app volume across sessions",
                    checked = settings.rememberVolume,
                    onCheckedChange = onRememberVolumeChange,
                    padHorizontal = false
                )
                SettingsToggleRow(
                    icon = Icons.Rounded.ScreenRotation,
                    title = "Auto-rotate fullscreen",
                    subtitle = "Rotate freely while watching media",
                    checked = settings.autoRotateFullscreen,
                    onCheckedChange = onAutoRotateChange,
                    padHorizontal = false
                )
            }
        }

        Spacer(Modifier.height(22.dp))

        // Cache Card
        SectionTitle("STORAGE")
        Spacer(Modifier.height(10.dp))
        NeumoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 26.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Extracted Lottie Cache",
                        color = palette.onBackground,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = when {
                            cacheClearedBanner -> "Cache cleared!"
                            currentCacheBytes > 0L -> MediaUtils.formatBytes(currentCacheBytes)
                            else -> "Empty (0 KB)"
                        },
                        color = if (cacheClearedBanner) palette.success else palette.onSurfaceMuted,
                        fontSize = 12.sp
                    )
                }
                NeumoPillButton(
                    text = "Clear",
                    icon = Icons.Rounded.DeleteSweep,
                    onClick = {
                        onClearCache()
                        currentCacheBytes = 0L
                        cacheClearedBanner = true
                    },
                    cornerRadius = 16.dp
                )
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SectionTitle(text: String) {
    val palette = NeumoTheme.colors
    Text(
        text = text,
        color = palette.onSurfaceMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.4.sp,
        modifier = Modifier.padding(start = 6.dp)
    )
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    padHorizontal: Boolean = true
) {
    val palette = NeumoTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onCheckedChange(!checked) }
            .padding(
                horizontal = if (padHorizontal) 20.dp else 0.dp,
                vertical = 14.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(palette.accentSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.onBackground,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = palette.onSurfaceMuted,
                fontSize = 12.sp
            )
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = palette.accent,
                uncheckedThumbColor = palette.onSurfaceMuted,
                uncheckedTrackColor = palette.surfaceInset,
                uncheckedBorderColor = palette.borderSubtle
            )
        )
    }
}
