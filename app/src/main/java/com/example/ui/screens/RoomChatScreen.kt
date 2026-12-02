package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.ChatRoom
import com.example.data.model.DARDESH_AUDIBLES
import com.example.data.model.PublicProfile
import com.example.data.model.RoomMessage
import com.example.data.model.UiState
import com.example.ui.components.AudioFeedbackHelper
import com.example.ui.components.DardeshAvatar
import com.example.ui.components.localizedCopy
import com.example.ui.theme.DardeshGold
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomChatScreen(
    room: ChatRoom,
    currentUserId: String,
    language: AppLanguage,
    messagesState: UiState<List<RoomMessage>>,
    discoverableUsers: List<PublicProfile>,
    ignoredUids: Set<String>,
    onBack: () -> Unit,
    onSendMessage: (text: String, msgType: String, replyAuthor: String?, replyText: String?, audibleEmoji: String?, audibleLabel: String?) -> Unit,
    onPinMessage: (String) -> Unit,
    onSelectUser: (PublicProfile) -> Unit,
) {
    BackHandler(onBack = onBack)

    val copy = localizedCopy(language)
    val isArabic = language == AppLanguage.AR

    var inputText by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<RoomMessage?>(null) }
    var showAudibles by remember { mutableStateOf(false) }
    var showUsersSheet by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }

    val shakeOffset = remember { Animatable(0f) }
    val listState = rememberLazyListState()
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    val allMessages = (messagesState as? UiState.Success)?.data.orEmpty()
    val visibleMessages = remember(allMessages, ignoredUids) {
        allMessages.filterNot { it.senderId in ignoredUids }
    }

    // Trigger BUZZ shake & sound when a new buzz message arrives
    val lastBuzzId = visibleMessages.lastOrNull { it.msgType == "buzz" }?.id
    LaunchedEffect(lastBuzzId) {
        if (lastBuzzId != null) {
            AudioFeedbackHelper.playBuzzTone()
            listOf(-18f, 18f, -12f, 12f, -6f, 0f).forEach { target ->
                shakeOffset.animateTo(target, animationSpec = tween(45))
            }
        }
    }

    LaunchedEffect(visibleMessages.size) {
        if (visibleMessages.isNotEmpty()) {
            listState.animateScrollToItem(visibleMessages.lastIndex)
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(room.emoji, style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = room.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${discoverableUsers.size} ${copy.onlineNow}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("room_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showPinDialog = true },
                        modifier = Modifier.testTag("room_pin_button"),
                    ) {
                        Icon(Icons.Default.PushPin, contentDescription = "Pin message")
                    }
                    IconButton(
                        onClick = { showUsersSheet = true },
                        modifier = Modifier.testTag("room_users_button"),
                    ) {
                        Icon(Icons.Default.Group, contentDescription = "Room Users")
                    }
                },
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 4.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding(),
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    if (replyTarget != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${replyTarget!!.senderName}: ${replyTarget!!.text}",
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = { replyTarget = null },
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Cancel reply", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = showAudibles) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(bottom = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            DARDESH_AUDIBLES.forEach { audible ->
                                AssistChip(
                                    onClick = {
                                        AudioFeedbackHelper.playAudibleTone()
                                        onSendMessage(
                                            "${audible.emoji} ${audible.label}",
                                            "audible",
                                            null,
                                            null,
                                            audible.emoji,
                                            audible.label,
                                        )
                                        showAudibles = false
                                    },
                                    label = { Text("${audible.emoji} ${audible.label}") },
                                    modifier = Modifier.testTag("audible_${audible.label}"),
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        IconButton(
                            onClick = { showAudibles = !showAudibles },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("room_audibles_toggle"),
                        ) {
                            Icon(
                                Icons.Default.MusicNote,
                                contentDescription = copy.audibles,
                                tint = if (showAudibles) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        IconButton(
                            onClick = {
                                onSendMessage(
                                    "⚡ BUZZ!",
                                    "buzz",
                                    null,
                                    null,
                                    null,
                                    null,
                                )
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("room_buzz_button"),
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = copy.buzz, tint = DardeshGold)
                        }

                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = { Text(copy.typeMessage) },
                            singleLine = true,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("room_message_input"),
                        )

                        IconButton(
                            onClick = {
                                val trimmed = inputText.trim()
                                if (trimmed.isNotEmpty()) {
                                    onSendMessage(
                                        trimmed,
                                        "text",
                                        replyTarget?.senderName,
                                        replyTarget?.text,
                                        null,
                                        null,
                                    )
                                    inputText = ""
                                    replyTarget = null
                                }
                            },
                            enabled = inputText.isNotBlank(),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("room_send_button"),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (room.pinnedText.isNotBlank()) {
                Surface(
                    color = DardeshGold.copy(alpha = 0.16f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.PushPin, contentDescription = null, tint = DardeshGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = room.pinnedText,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            when (messagesState) {
                is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                is UiState.Error -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(messagesState.message, color = MaterialTheme.colorScheme.error)
                }
                is UiState.Success -> {
                    if (visibleMessages.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = if (isArabic) "ابدأ الدردشة في ${room.name}!" else "Say hello in ${room.name}!",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(visibleMessages, key = { it.id.ifBlank { it.hashCode().toString() } }) { msg ->
                                val isMine = msg.senderId == currentUserId
                                val senderProfile = discoverableUsers.firstOrNull { it.userId == msg.senderId }
                                    ?: PublicProfile(
                                        id = msg.senderId,
                                        userId = msg.senderId,
                                        username = msg.senderName,
                                        gender = msg.senderGender,
                                        country = msg.senderCountry,
                                    )
                                val timeText = msg.createdAt?.toDate()?.let { timeFormatter.format(it) } ?: ""

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    if (!isMine) {
                                        DardeshAvatar(
                                            name = msg.senderName,
                                            gender = msg.senderGender,
                                            presence = senderProfile.presence,
                                            avatarUrl = senderProfile.avatarUrl,
                                            size = 38.dp,
                                            modifier = Modifier
                                                .clickable { onSelectUser(senderProfile) }
                                                .testTag("room_msg_avatar_${msg.senderId}"),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                    }

                                    Surface(
                                        color = when {
                                            msg.msgType == "buzz" -> DardeshGold.copy(alpha = 0.22f)
                                            isMine -> MaterialTheme.colorScheme.primaryContainer
                                            else -> MaterialTheme.colorScheme.surface
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        tonalElevation = 1.dp,
                                        modifier = Modifier.widthIn(max = 300.dp),
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Text(
                                                    text = msg.senderName,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.clickable { onSelectUser(senderProfile) },
                                                )
                                                if (timeText.isNotEmpty()) {
                                                    Text(
                                                        text = timeText,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                                Spacer(Modifier.weight(1f, fill = false))
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.Reply,
                                                    contentDescription = "Reply",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .clickable { replyTarget = msg },
                                                )
                                            }

                                            if (!msg.replyToText.isNullOrBlank()) {
                                                Surface(
                                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                                    shape = RoundedCornerShape(8.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(vertical = 4.dp),
                                                ) {
                                                    Text(
                                                        text = "↩ ${msg.replyToAuthor.orEmpty()}: ${msg.replyToText}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.padding(6.dp),
                                                    )
                                                }
                                            }

                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = if (msg.msgType == "audible" && !msg.audibleEmoji.isNullOrBlank()) {
                                                    "${msg.audibleEmoji} ${msg.audibleLabel.orEmpty()}"
                                                } else {
                                                    msg.text
                                                },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontWeight = if (msg.msgType == "buzz") FontWeight.Bold else FontWeight.Normal,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showUsersSheet) {
        ModalBottomSheet(onDismissRequest = { showUsersSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "${copy.onlineNow} (${discoverableUsers.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                discoverableUsers.filterNot { it.userId in ignoredUids }.forEach { user ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable {
                                showUsersSheet = false
                                onSelectUser(user)
                            }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DardeshAvatar(
                            name = user.username,
                            gender = user.gender,
                            presence = user.presence,
                            avatarUrl = user.avatarUrl,
                            size = 42.dp,
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(user.username, fontWeight = FontWeight.SemiBold)
                            if (user.country.isNotBlank()) {
                                Text(
                                    user.country,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showPinDialog) {
        var pinInput by remember { mutableStateOf(room.pinnedText) }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text(if (isArabic) "تثبيت رسالة في الغرفة" else "Pin Room Announcement") },
            text = {
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { if (it.length <= 200) pinInput = it },
                    placeholder = { Text(if (isArabic) "اكتب إعلان الغرفة..." else "Enter announcement...") },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showPinDialog = false
                    onPinMessage(pinInput)
                }) {
                    Text(if (isArabic) "تثبيت" else "Pin")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            },
        )
    }
}
