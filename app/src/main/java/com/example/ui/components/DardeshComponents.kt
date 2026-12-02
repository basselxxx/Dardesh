package com.example.ui.components

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AppLanguage
import com.example.data.model.PublicProfile
import com.example.ui.theme.AwayAmber
import com.example.ui.theme.BusyRed
import com.example.ui.theme.DardeshThemePresets
import com.example.ui.theme.DardeshViolet
import com.example.ui.theme.FemalePink
import com.example.ui.theme.InvisibleSlate
import com.example.ui.theme.MaleBlue
import com.example.ui.theme.OnlineGreen

object AudioFeedbackHelper {
    fun playBuzzTone() {
        runCatching {
            val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80)
            tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 320)
        }
    }

    fun playAudibleTone() {
        runCatching {
            val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 70)
            tg.startTone(ToneGenerator.TONE_PROP_ACK, 200)
        }
    }
}

fun presenceColor(presence: String): Color = when (presence) {
    "available" -> OnlineGreen
    "away" -> AwayAmber
    "busy" -> BusyRed
    else -> InvisibleSlate
}

fun presenceLabel(presence: String, isArabic: Boolean): String = when (presence) {
    "available" -> if (isArabic) "متاح" else "Available"
    "away" -> if (isArabic) "بالخارج" else "Away"
    "busy" -> if (isArabic) "مشغول" else "Busy"
    else -> if (isArabic) "متخفي" else "Invisible"
}

/**
 * Avatar with presence dot positioned outside the clipped circle
 * (fixes the original web CSS overflow:hidden bug where .online-dot was clipped).
 */
@Composable
fun DardeshAvatar(
    name: String,
    gender: String = "other",
    presence: String? = "available",
    avatarUrl: String? = null,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    val accent = when (gender) {
        "male" -> MaleBlue
        "female" -> FemalePink
        else -> DardeshViolet
    }
    val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "D"
    val dotSize = (size * 0.28f).coerceIn(10.dp, 16.dp)

    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(accent.copy(alpha = 0.85f), MaterialTheme.colorScheme.primary)
                    )
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (!avatarUrl.isNullOrBlank()) {
                AsyncImage(
                    model = avatarUrl,
                    contentDescription = "$name avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
            } else {
                Text(
                    text = initial,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    style = if (size >= 56.dp) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                )
            }
        }

        if (presence != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(presenceColor(presence))
            )
        }
    }
}

@Composable
fun ProfileCardDialog(
    profile: PublicProfile,
    isSelf: Boolean,
    isFriend: Boolean,
    isPending: Boolean,
    isIgnored: Boolean,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onAddFriend: () -> Unit,
    onStartDm: () -> Unit,
    onStartVideoCall: () -> Unit,
    onStartVoiceCall: () -> Unit,
    onToggleIgnore: () -> Unit,
    onReportUser: () -> Unit,
) {
    val copy = localizedCopy(language)
    val isArabic = language == AppLanguage.AR

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DardeshAvatar(
                    name = profile.username,
                    gender = profile.gender,
                    presence = profile.presence,
                    avatarUrl = profile.avatarUrl,
                    size = 54.dp,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile.username,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = buildString {
                            append(presenceLabel(profile.presence, isArabic))
                            if (profile.country.isNotBlank()) {
                                append(" • ${profile.country}")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (profile.customStatus.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "💬 ${profile.customStatus}",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }

                if (profile.bio.isNotBlank()) {
                    Text(
                        text = profile.bio,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                } else {
                    Text(
                        text = if (isArabic) "لا توجد نبذة شخصية بعد." else "No bio added yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (!isSelf) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = onStartVideoCall,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("profile_video_call_button"),
                        ) {
                            Icon(Icons.Default.Videocam, contentDescription = copy.videoCall, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(copy.videoCall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onStartVoiceCall,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("profile_voice_call_button"),
                        ) {
                            Icon(Icons.Default.Call, contentDescription = copy.voiceCall, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(copy.voiceCall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onStartDm,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("profile_message_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Message, contentDescription = copy.messages, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(copy.messages, maxLines = 1)
                        }

                        Button(
                            onClick = onAddFriend,
                            enabled = !isFriend && !isPending,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isFriend) OnlineGreen else MaterialTheme.colorScheme.secondary,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("profile_add_friend_button"),
                        ) {
                            Icon(
                                imageVector = if (isFriend) Icons.Default.Check else Icons.Default.PersonAdd,
                                contentDescription = copy.addFriend,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = when {
                                    isFriend -> copy.friendsBadge
                                    isPending -> copy.pendingBadge
                                    else -> copy.addFriend
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        TextButton(
                            onClick = onToggleIgnore,
                            modifier = Modifier.testTag("profile_ignore_button"),
                        ) {
                            Icon(Icons.Default.Block, contentDescription = copy.ignore, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isIgnored) copy.unignore else copy.ignore)
                        }
                        TextButton(
                            onClick = onReportUser,
                            modifier = Modifier.testTag("profile_report_button"),
                        ) {
                            Icon(Icons.Default.Flag, contentDescription = copy.report, tint = BusyRed, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(copy.report, color = BusyRed)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إغلاق" else "Close")
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemePickerDialog(
    currentPresetId: String,
    darkMode: Boolean,
    language: AppLanguage,
    onSelectPreset: (String) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val isArabic = language == AppLanguage.AR
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(localizedCopy(language).themeAndMode, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = if (isArabic) "الوضع الداكن" else "Dark Mode",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = if (isArabic) "تباين عالي ومريح للعين" else "High contrast in dark & light modes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = darkMode,
                        onCheckedChange = onToggleDarkMode,
                        modifier = Modifier.testTag("dark_mode_switch"),
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    DardeshThemePresets.forEach { preset ->
                        val selected = preset.id == currentPresetId
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) preset.primary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) preset.primary else MaterialTheme.colorScheme.outline,
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .clickable { onSelectPreset(preset.id) }
                                .testTag("theme_preset_${preset.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(preset.primary, preset.accent)))
                                )
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "تم" else "Done")
            }
        },
    )
}
