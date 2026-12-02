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
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.model.FriendRequest
import com.example.data.model.PublicProfile
import com.example.data.model.UiState
import com.example.ui.components.DardeshAvatar
import com.example.ui.components.localizedCopy
import com.example.ui.components.presenceLabel
import com.example.ui.theme.BusyRed
import com.example.ui.theme.OnlineGreen

@Composable
fun FriendsScreen(
    currentUserId: String,
    language: AppLanguage,
    friendRequestsState: UiState<List<FriendRequest>>,
    discoverableUsers: List<PublicProfile>,
    ignoredUids: Set<String>,
    onAcceptRequest: (String) -> Unit,
    onDeclineRequest: (String) -> Unit,
    onRemoveFriend: (String) -> Unit,
    onSendRequest: (toUid: String, toName: String) -> Unit,
    onOpenDm: (uid: String, name: String) -> Unit,
    onStartVideoCall: (uid: String, name: String) -> Unit,
    onInspectUser: (PublicProfile) -> Unit,
    modifier: Modifier = Modifier,
) {
    val copy = localizedCopy(language)
    val isArabic = language == AppLanguage.AR

    var selectedTab by remember { mutableIntStateOf(0) }
    var showDiscoverDialog by remember { mutableStateOf(false) }

    val requests = (friendRequestsState as? UiState.Success)?.data.orEmpty()
    val acceptedRequests = remember(requests) { requests.filter { it.status == "accepted" } }
    val incomingPending = remember(requests, currentUserId) {
        requests.filter { it.status == "pending" && it.toUid == currentUserId }
    }
    val outgoingPending = remember(requests, currentUserId) {
        requests.filter { it.status == "pending" && it.fromUid == currentUserId }
    }

    val friendItems = remember(acceptedRequests, discoverableUsers, currentUserId, ignoredUids) {
        acceptedRequests.mapNotNull { req ->
            val otherUid = if (req.fromUid == currentUserId) req.toUid else req.fromUid
            if (otherUid in ignoredUids) return@mapNotNull null
            val otherName = if (req.fromUid == currentUserId) req.toName else req.fromName
            val profile = discoverableUsers.firstOrNull { it.userId == otherUid }
                ?: PublicProfile(id = otherUid, userId = otherUid, username = otherName)
            req to profile
        }
    }

    val onlineFriends = remember(friendItems) {
        friendItems.filter { (_, profile) -> profile.presence != "invisible" }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showDiscoverDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("discover_friends_fab"),
            ) {
                Icon(Icons.Default.PersonAdd, contentDescription = copy.addFriend)
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
            ) {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text(if (isArabic) "الكل (${friendItems.size})" else "All (${friendItems.size})") },
                        modifier = Modifier.testTag("friends_tab_all"),
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text(if (isArabic) "متصل (${onlineFriends.size})" else "Online (${onlineFriends.size})") },
                        modifier = Modifier.testTag("friends_tab_online"),
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(if (isArabic) "الطلبات" else "Pending")
                                if (incomingPending.isNotEmpty()) {
                                    Badge {
                                        Text("${incomingPending.size}")
                                    }
                                }
                            }
                        },
                        modifier = Modifier.testTag("friends_tab_pending"),
                    )
                }

                when (friendRequestsState) {
                    is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    is UiState.Error -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(friendRequestsState.message, color = MaterialTheme.colorScheme.error)
                    }
                    is UiState.Success -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (selectedTab == 2) {
                                if (incomingPending.isEmpty() && outgoingPending.isEmpty()) {
                                    item {
                                        EmptyFriendsNotice(text = if (isArabic) "لا توجد طلبات صداقة معلّقة" else "No pending friend requests")
                                    }
                                } else {
                                    items(incomingPending, key = { "in_${it.id}" }) { req ->
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                            shape = RoundedCornerShape(16.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                DardeshAvatar(
                                                    name = req.fromName,
                                                    gender = req.fromGender,
                                                    presence = "available",
                                                    size = 44.dp,
                                                )
                                                Spacer(Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(req.fromName, fontWeight = FontWeight.Bold)
                                                    Text(
                                                        text = if (isArabic) "أرسل لك طلب صداقة" else "Sent you a friend request",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { onAcceptRequest(req.id) },
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("accept_friend_${req.id}"),
                                                ) {
                                                    Icon(Icons.Default.Check, contentDescription = copy.accept, tint = OnlineGreen)
                                                }
                                                IconButton(
                                                    onClick = { onDeclineRequest(req.id) },
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("decline_friend_${req.id}"),
                                                ) {
                                                    Icon(Icons.Default.Close, contentDescription = copy.decline, tint = BusyRed)
                                                }
                                            }
                                        }
                                    }
                                    items(outgoingPending, key = { "out_${it.id}" }) { req ->
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                            shape = RoundedCornerShape(16.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                DardeshAvatar(name = req.toName, presence = null, size = 42.dp)
                                                Spacer(Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(req.toName, fontWeight = FontWeight.Bold)
                                                    Text(
                                                        text = if (isArabic) "بانتظار الموافقة..." else "Awaiting approval...",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                                TextButton(onClick = { onRemoveFriend(req.id) }) {
                                                    Text(if (isArabic) "إلغاء" else "Cancel")
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                val displayed = if (selectedTab == 1) onlineFriends else friendItems
                                if (displayed.isEmpty()) {
                                    item {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            EmptyFriendsNotice(text = copy.emptyFriends)
                                            Spacer(Modifier.height(10.dp))
                                            OutlinedButton(onClick = { showDiscoverDialog = true }) {
                                                Icon(Icons.Default.PersonAdd, contentDescription = null)
                                                Spacer(Modifier.width(8.dp))
                                                Text(if (isArabic) "اكتشف أصدقاء" else "Discover People")
                                            }
                                        }
                                    }
                                } else {
                                    items(displayed, key = { (req, _) -> req.id }) { (req, profile) ->
                                        Card(
                                            onClick = { onInspectUser(profile) },
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                            shape = RoundedCornerShape(16.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                DardeshAvatar(
                                                    name = profile.username,
                                                    gender = profile.gender,
                                                    presence = profile.presence,
                                                    avatarUrl = profile.avatarUrl,
                                                    size = 46.dp,
                                                )
                                                Spacer(Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = profile.username,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Text(
                                                        text = presenceLabel(profile.presence, isArabic),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { onStartVideoCall(profile.userId, profile.username) },
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("friend_video_${profile.userId}"),
                                                ) {
                                                    Icon(
                                                        Icons.Default.Videocam,
                                                        contentDescription = copy.videoCall,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { onOpenDm(profile.userId, profile.username) },
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("friend_dm_${profile.userId}"),
                                                ) {
                                                    Icon(Icons.AutoMirrored.Filled.Message, contentDescription = copy.messages)
                                                }
                                                IconButton(
                                                    onClick = { onRemoveFriend(req.id) },
                                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                                ) {
                                                    Icon(
                                                        Icons.Default.PersonRemove,
                                                        contentDescription = "Remove Friend",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
        }
    }

    if (showDiscoverDialog) {
        var search by remember { mutableStateOf("") }
        val connectedUids = remember(requests, currentUserId) {
            requests.filter { it.status == "accepted" || it.status == "pending" }
                .flatMap { listOf(it.fromUid, it.toUid) }
                .toSet()
        }
        val candidates = discoverableUsers.filter {
            it.userId != currentUserId &&
                it.userId !in ignoredUids &&
                it.userId !in connectedUids &&
                (search.isBlank() || it.username.contains(search, ignoreCase = true))
        }

        AlertDialog(
            onDismissRequest = { showDiscoverDialog = false },
            title = { Text(if (isArabic) "اكتشف أعضاء دردش" else "Discover Dardesh Members") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text(if (isArabic) "ابحث بالاسم..." else "Search by username...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (candidates.isEmpty()) {
                        Text(
                            text = if (isArabic) "لا يوجد أعضاء جدد متاحون حالياً." else "No new discoverable members right now.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.height(260.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(candidates, key = { it.userId }) { user ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            showDiscoverDialog = false
                                            onInspectUser(user)
                                        }
                                        .padding(vertical = 4.dp),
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
                                    Button(
                                        onClick = { onSendRequest(user.userId, user.username) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    ) {
                                        Text(copy.addFriend)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDiscoverDialog = false }) {
                    Text(if (isArabic) "إغلاق" else "Close")
                }
            },
        )
    }
}

@Composable
private fun EmptyFriendsNotice(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
