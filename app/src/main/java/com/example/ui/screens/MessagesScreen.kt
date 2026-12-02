package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.DmThread
import com.example.data.model.PublicProfile
import com.example.data.model.UiState
import com.example.ui.components.DardeshAvatar
import com.example.ui.components.localizedCopy
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun MessagesScreen(
    currentUserId: String,
    language: AppLanguage,
    dmThreadsState: UiState<List<DmThread>>,
    discoverableUsers: List<PublicProfile>,
    ignoredUids: Set<String>,
    onOpenThread: (otherUid: String, otherName: String) -> Unit,
    onStartCall: (otherUid: String, otherName: String, callType: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val copy = localizedCopy(language)
    val isArabic = language == AppLanguage.AR
    var showNewChatDialog by remember { mutableStateOf(false) }
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showNewChatDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("new_dm_fab"),
            ) {
                Icon(Icons.Default.AddComment, contentDescription = "New Chat")
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            when (dmThreadsState) {
                is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                is UiState.Error -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(dmThreadsState.message, color = MaterialTheme.colorScheme.error)
                }
                is UiState.Success -> {
                    val threads = dmThreadsState.data.filter { thread ->
                        val otherUid = thread.participantUids.firstOrNull { it != currentUserId }
                        otherUid != null && otherUid !in ignoredUids
                    }

                    if (threads.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text("💌", style = MaterialTheme.typography.displayMedium)
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = copy.emptyChats,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(12.dp))
                            TextButton(onClick = { showNewChatDialog = true }) {
                                Text(if (isArabic) "ابدأ محادثة جديدة" else "Start a conversation")
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 760.dp),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(threads, key = { it.id }) { thread ->
                                val otherUid = thread.participantUids.firstOrNull { it != currentUserId }.orEmpty()
                                val profile = discoverableUsers.firstOrNull { it.userId == otherUid }
                                val displayName = profile?.username ?: if (thread.lastSenderId == currentUserId) {
                                    thread.otherUserName.ifBlank { "Friend" }
                                } else {
                                    thread.callerName.ifBlank { thread.otherUserName }.ifBlank { "Friend" }
                                }
                                val timeText = thread.updatedAt?.toDate()?.let { timeFormat.format(it) } ?: ""

                                Card(
                                    onClick = { onOpenThread(otherUid, displayName) },
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("dm_thread_$otherUid"),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        DardeshAvatar(
                                            name = displayName,
                                            gender = profile?.gender ?: "other",
                                            presence = profile?.presence ?: "available",
                                            avatarUrl = profile?.avatarUrl,
                                            size = 48.dp,
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text(
                                                    text = displayName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = timeText,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = thread.lastMessage,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        IconButton(
                                            onClick = { onStartCall(otherUid, displayName, "video") },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("dm_list_video_call_$otherUid"),
                                        ) {
                                            Icon(
                                                Icons.Default.Videocam,
                                                contentDescription = copy.videoCall,
                                                tint = MaterialTheme.colorScheme.primary,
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

    if (showNewChatDialog) {
        var userSearch by remember { mutableStateOf("") }
        val candidates = discoverableUsers.filter {
            it.userId != currentUserId &&
                it.userId !in ignoredUids &&
                (userSearch.isBlank() || it.username.contains(userSearch, ignoreCase = true))
        }
        AlertDialog(
            onDismissRequest = { showNewChatDialog = false },
            title = { Text(if (isArabic) "محادثة أو مكالمة جديدة" else "New Chat or Video Call") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = userSearch,
                        onValueChange = { userSearch = it },
                        placeholder = { Text(if (isArabic) "ابحث عن مستخدم..." else "Search users...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (candidates.isEmpty()) {
                        Text(
                            text = if (isArabic) "لا يوجد مستخدمون متصلون حالياً." else "No discoverable users online right now.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.height(260.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(candidates, key = { it.userId }) { user ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            showNewChatDialog = false
                                            onOpenThread(user.userId, user.username)
                                        }
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    DardeshAvatar(
                                        name = user.username,
                                        gender = user.gender,
                                        presence = user.presence,
                                        avatarUrl = user.avatarUrl,
                                        size = 38.dp,
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(user.username, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                        if (user.country.isNotBlank()) {
                                            Text(
                                                user.country,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            showNewChatDialog = false
                                            onStartCall(user.userId, user.username, "video")
                                        },
                                    ) {
                                        Icon(Icons.Default.Videocam, contentDescription = copy.videoCall, tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(
                                        onClick = {
                                            showNewChatDialog = false
                                            onStartCall(user.userId, user.username, "audio")
                                        },
                                    ) {
                                        Icon(Icons.Default.Call, contentDescription = copy.voiceCall)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNewChatDialog = false }) {
                    Text(if (isArabic) "إغلاق" else "Close")
                }
            },
        )
    }
}
