package com.example.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.model.AppLanguage
import com.example.ui.screens.GuestConfig
import com.example.ui.theme.DardeshGold
import com.example.ui.theme.DardeshViolet

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
    selectedLanguage: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onAuthSuccess: () -> Unit,
    onContinueAsGuest: (GuestConfig) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showGuestDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        GoogleAuthHelper.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        DardeshViolet.copy(alpha = 0.22f),
                        MaterialTheme.colorScheme.background,
                    )
                )
            )
            .safeDrawingPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.dardesh_brand_logo),
                    contentDescription = "Dardesh Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(132.dp)
                        .clip(RoundedCornerShape(30.dp))
                        .border(2.dp, DardeshViolet.copy(alpha = 0.6f), RoundedCornerShape(30.dp)),
                )

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = if (selectedLanguage == AppLanguage.AR) "مرحباً بك في دردش" else "Welcome to Dardesh",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = if (selectedLanguage == AppLanguage.AR)
                        "غرف دردشة حسب الموقع، رسائل خاصة، حائط يومي ومكالمات فيديو"
                    else
                        "Location-based chat rooms, private messaging, personal wall & HD video calls",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Highlights row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FeatureBadge(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.Public,
                        label = if (selectedLanguage == AppLanguage.AR) "غرف عالمية" else "World Rooms",
                    )
                    FeatureBadge(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.Videocam,
                        label = if (selectedLanguage == AppLanguage.AR) "مكالمات فيديو" else "Video Calls",
                    )
                    FeatureBadge(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.Lock,
                        label = if (selectedLanguage == AppLanguage.AR) "آمن ومزامن" else "Cloud Sync",
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Language selector
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = selectedLanguage == lang,
                            onClick = { onLanguageChange(lang) },
                            label = { Text(lang.nativeName, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("lang_chip_${lang.code}"),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        errorMsg = null
                        isLoading = true
                        GoogleAuthHelper.onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            scope = scope,
                            onAuthSuccess = {
                                isLoading = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isLoading = false
                                errorMsg = msg
                            },
                            onAuthCancelled = {
                                isLoading = false
                            },
                        )
                    },
                    enabled = !isLoading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF1F1F1F),
                    ),
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("google_sign_in_button"),
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = DardeshViolet,
                            strokeWidth = 2.5.dp,
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(DardeshViolet.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("G", fontWeight = FontWeight.ExtraBold, color = DardeshViolet)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (selectedLanguage == AppLanguage.AR)
                                "المتابعة بحساب Google"
                            else
                                "Continue with Google",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = { showGuestDialog = true },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("continue_as_guest_button"),
                ) {
                    Text(
                        text = if (selectedLanguage == AppLanguage.AR)
                            "الدخول كضيف (محلي)"
                        else
                            "Continue as Guest (Local Mode)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                if (errorMsg != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = errorMsg!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp),
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                TextButton(
                    onClick = { showPrivacyDialog = true },
                    modifier = Modifier.testTag("privacy_terms_button"),
                ) {
                    Text(
                        text = if (selectedLanguage == AppLanguage.AR)
                            "الخصوصية وشروط الاستخدام"
                        else
                            "Privacy & Community Terms",
                        color = DardeshGold,
                    )
                }
            }
        }
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = {
                Text(
                    if (selectedLanguage == AppLanguage.AR) "الخصوصية والأمان" else "Privacy & Community Terms"
                )
            },
            text = {
                Text(
                    if (selectedLanguage == AppLanguage.AR)
                        "• يتم حماية حسابك عبر تسجيل الدخول الآمن من Google.\n• المكالمات المرئية تطلب إذن الكاميرا والميكروفون فقط عند بدء المكالمة.\n• يُمنع نشر المحتوى المسيء أو المضايقة، ويمكنك تجاهل أي مستخدم فوراً."
                    else
                        "• Accounts are protected by Google Sign-In and Firebase security rules.\n• Camera and microphone permissions are requested only when starting or joining a video call.\n• Harassment and spam are prohibited; you can ignore any user instantly."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text(if (selectedLanguage == AppLanguage.AR) "حسناً" else "Got it")
                }
            },
        )
    }

    if (showGuestDialog) {
        var nickname by remember { mutableStateOf("") }
        var gender by remember { mutableStateOf("other") }
        var country by remember { mutableStateOf("Egypt") }
        val isArabic = selectedLanguage == AppLanguage.AR

        AlertDialog(
            onDismissRequest = { showGuestDialog = false },
            title = { Text(if (isArabic) "الدخول كضيف" else "Enter as Guest") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isArabic)
                            "استكشف غرف العالم والحائط ومعاينة الفيديو محلياً. لتبادل الرسائل والمكالمات مع الآخرين سجّل الدخول بحساب Google."
                        else
                            "Explore World Rooms, Wall, Themes, and Video Camera Preview locally. Sign in with Google anytime to chat and call others.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = nickname,
                        onValueChange = { if (it.length <= 30) nickname = it },
                        label = { Text(if (isArabic) "الاسم المستعار" else "Nickname") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("guest_nickname_input"),
                    )
                    OutlinedTextField(
                        value = country,
                        onValueChange = { if (it.length <= 40) country = it },
                        label = { Text(if (isArabic) "الدولة" else "Country") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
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
                    onClick = {
                        showGuestDialog = false
                        onContinueAsGuest(
                            GuestConfig(
                                nickname = nickname.trim().ifBlank { if (isArabic) "ضيف" else "Guest" },
                                gender = gender,
                                country = country.trim(),
                            )
                        )
                    },
                    modifier = Modifier.testTag("confirm_guest_entry_button"),
                ) {
                    Text(if (isArabic) "دخول" else "Enter")
                }
            },
            dismissButton = {
                TextButton(onClick = { showGuestDialog = false }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            },
        )
    }
}

@Composable
private fun FeatureBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = DardeshGold,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}
