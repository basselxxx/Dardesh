package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.PublicProfile
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.DardeshAvatar
import com.example.ui.components.ThemePickerDialog
import com.example.ui.components.localizedCopy
import com.example.ui.components.presenceColor
import com.example.ui.components.presenceLabel
import com.example.ui.theme.BusyRed

@Composable
fun ProfileScreen(
    userProfileState: UiState<UserProfile?>,
    language: AppLanguage,
    darkMode: Boolean,
    ignoredUids: Set<String>,
    discoverableUsers: List<PublicProfile>,
    friendsCount: Int,
    onUpdateProfile: (username: String, gender: String, country: String, bio: String, presence: String, customStatus: String, themeId: String) -> Unit,
    onUpdatePresence: (presence: String, customStatus: String) -> Unit,
    onSelectThemePreset: (String) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onUnignoreUser: (String) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val copy = localizedCopy(language)
    val isArabic = language == AppLanguage.AR

    var showEditDialog by remember { mutableStateOf(false) }
    var showPresenceDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showIgnoreListDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        when (userProfileState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            is UiState.Error -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(userProfileState.message, color = MaterialTheme.colorScheme.error)
            }
            is UiState.Success -> {
                val profile = userProfileState.data ?: UserProfile(username = "DardeshUser")

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Header card
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                DardeshAvatar(
                                    name = profile.username,
                                    gender = profile.gender,
                                    presence = profile.presence,
                                    avatarUrl = profile.avatarUrl,
                                    size = 80.dp,
                                )
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = profile.username,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.Circle,
                                        contentDescription = null,
                                        tint = presenceColor(profile.presence),
                                        modifier = Modifier.size(10.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = buildString {
                                            append(presenceLabel(profile.presence, isArabic))
                                            if (profile.country.isNotBlank()) append(" • ${profile.country}")
                                            append(" • $friendsCount ${copy.friends}")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                if (profile.customStatus.isNotBlank()) {
                                    Spacer(Modifier.height(8.dp))
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(10.dp),
                                    ) {
                                        Text(
                                            text = "💬 ${profile.customStatus}",
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        )
                                    }
                                }

                                if (profile.bio.isNotBlank()) {
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = profile.bio,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    // Action rows
                    item {
                        ProfileActionRow(
                            icon = { Icon(Icons.Default.Edit, contentDescription = null) },
                            title = copy.editProfile,
                            subtitle = if (isArabic) "الاسم، الدولة، النوع والنبذة الشخصية" else "Username, country, gender & bio",
                            onClick = { showEditDialog = true },
                            testTag = "profile_edit_row",
                        )
                    }

                    item {
                        ProfileActionRow(
                            icon = {
                                Icon(
                                    Icons.Default.Circle,
                                    contentDescription = null,
                                    tint = presenceColor(profile.presence),
                                )
                            },
                            title = if (isArabic) "الحالة والتواجد" else "Presence & Status",
                            subtitle = presenceLabel(profile.presence, isArabic) +
                                if (profile.customStatus.isNotBlank()) " — ${profile.customStatus}" else "",
                            onClick = { showPresenceDialog = true },
                            testTag = "profile_presence_row",
                        )
                    }

                    item {
                        ProfileActionRow(
                            icon = { Icon(Icons.Default.Palette, contentDescription = null) },
                            title = copy.themeAndMode,
                            subtitle = if (darkMode) "Dark Mode" else "Light Mode",
                            onClick = { showThemeDialog = true },
                            testTag = "profile_theme_row",
                        )
                    }

                    item {
                        ProfileActionRow(
                            icon = { Icon(Icons.Default.Language, contentDescription = null) },
                            title = copy.language,
                            subtitle = language.nativeName,
                            onClick = { showLanguageDialog = true },
                            testTag = "profile_language_row",
                        )
                    }

                    item {
                        ProfileActionRow(
                            icon = { Icon(Icons.Default.Block, contentDescription = null) },
                            title = copy.ignoreList,
                            subtitle = "${ignoredUids.size}",
                            onClick = { showIgnoreListDialog = true },
                            testTag = "profile_ignore_list_row",
                        )
                    }

                    item {
                        Spacer(Modifier.height(6.dp))
                        Button(
                            onClick = onSignOut,
                            colors = ButtonDefaults.buttonColors(containerColor = BusyRed),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("profile_sign_out_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = copy.signOut)
                            Spacer(Modifier.width(8.dp))
                            Text(copy.signOut, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (showEditDialog) {
                    EditProfileDialog(
                        profile = profile,
                        isArabic = isArabic,
                        onDismiss = { showEditDialog = false },
                        onSave = { name, gender, country, bio ->
                            showEditDialog = false
                            onUpdateProfile(
                                name,
                                gender,
                                country,
                                bio,
                                profile.presence,
                                profile.customStatus,
                                profile.themeId,
                            )
                        },
                    )
                }

                if (showPresenceDialog) {
                    PresenceDialog(
                        currentPresence = profile.presence,
                        currentStatus = profile.customStatus,
                        isArabic = isArabic,
                        onDismiss = { showPresenceDialog = false },
                        onSave = { presence, customStatus ->
                            showPresenceDialog = false
                            onUpdatePresence(presence, customStatus)
                        },
                    )
                }

                if (showThemeDialog) {
                    ThemePickerDialog(
                        currentPresetId = profile.themeId,
                        darkMode = darkMode,
                        language = language,
                        onSelectPreset = onSelectThemePreset,
                        onToggleDarkMode = onToggleDarkMode,
                        onDismiss = { showThemeDialog = false },
                    )
                }

                if (showLanguageDialog) {
                    AlertDialog(
                        onDismissRequest = { showLanguageDialog = false },
                        title = { Text(copy.language) },
                        text = {
                            Column {
                                AppLanguage.entries.forEach { lang ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .clickable {
                                                onSelectLanguage(lang)
                                                showLanguageDialog = false
                                            },
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        RadioButton(
                                            selected = lang == language,
                                            onClick = {
                                                onSelectLanguage(lang)
                                                showLanguageDialog = false
                                            },
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(lang.nativeName)
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { showLanguageDialog = false }) {
                                Text(if (isArabic) "إغلاق" else "Close")
                            }
                        },
                    )
                }

                if (showIgnoreListDialog) {
                    AlertDialog(
                        onDismissRequest = { showIgnoreListDialog = false },
                        title = { Text(copy.ignoreList) },
                        text = {
                            if (ignoredUids.isEmpty()) {
                                Text(if (isArabic) "لا يوجد مستخدمون في قائمة التجاهل." else "Your ignore list is empty.")
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ignoredUids.forEach { uid ->
                                        val name = discoverableUsers.firstOrNull { it.userId == uid }?.username ?: uid
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(name, modifier = Modifier.weight(1f))
                                            OutlinedButton(onClick = { onUnignoreUser(uid) }) {
                                                Text(copy.unignore)
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { showIgnoreListDialog = false }) {
                                Text(if (isArabic) "تم" else "Done")
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileActionRow(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon()
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                if (subtitle.isNotBlank()) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditProfileDialog(
    profile: UserProfile,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onSave: (username: String, gender: String, country: String, bio: String) -> Unit,
) {
    var username by remember { mutableStateOf(profile.username) }
    var gender by remember { mutableStateOf(profile.gender) }
    var country by remember { mutableStateOf(profile.country) }
    var bio by remember { mutableStateOf(profile.bio) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isArabic) "تعديل الملف الشخصي" else "Edit Profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = username,
                    onValueChange = { if (it.length <= 30) username = it },
                    label = { Text(if (isArabic) "الاسم" else "Username") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_username_input"),
                )
                OutlinedTextField(
                    value = country,
                    onValueChange = { if (it.length <= 60) country = it },
                    label = { Text(if (isArabic) "الدولة" else "Country") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_country_input"),
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { if (it.length <= 200) bio = it },
                    label = { Text(if (isArabic) "النبذة الشخصية" else "Bio") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_bio_input"),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("male" to "👨 Male", "female" to "👩 Female", "other" to "✨ Other").forEach { (key, label) ->
                        FilterChip(
                            selected = gender == key,
                            onClick = { gender = key },
                            label = { Text(label) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(username, gender, country, bio) },
                enabled = username.trim().length >= 2,
                modifier = Modifier.testTag("save_profile_button"),
            ) {
                Text(if (isArabic) "حفظ" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إلغاء" else "Cancel")
            }
        },
    )
}

@Composable
private fun PresenceDialog(
    currentPresence: String,
    currentStatus: String,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onSave: (presence: String, customStatus: String) -> Unit,
) {
    var presence by remember { mutableStateOf(currentPresence) }
    var statusText by remember { mutableStateOf(currentStatus) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isArabic) "الحالة والتواجد" else "Presence & Status") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("available", "away", "busy", "invisible").forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { presence = option },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = presence == option, onClick = { presence = option })
                        Icon(
                            Icons.Default.Circle,
                            contentDescription = null,
                            tint = presenceColor(option),
                            modifier = Modifier.size(12.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(presenceLabel(option, isArabic))
                    }
                }
                OutlinedTextField(
                    value = statusText,
                    onValueChange = { if (it.length <= 80) statusText = it },
                    label = { Text(if (isArabic) "رسالة الحالة" else "Custom Status Message") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(presence, statusText) }) {
                Text(if (isArabic) "تحديث" else "Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إلغاء" else "Cancel")
            }
        },
    )
}
