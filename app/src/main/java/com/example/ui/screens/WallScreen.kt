package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.PublicProfile
import com.example.data.model.UiState
import com.example.data.model.WallPost
import com.example.ui.components.DardeshAvatar
import com.example.ui.components.localizedCopy
import com.example.ui.theme.BusyRed
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun WallScreen(
    currentUserId: String,
    language: AppLanguage,
    wallPostsState: UiState<List<WallPost>>,
    discoverableUsers: List<PublicProfile>,
    friendUids: Set<String>,
    ignoredUids: Set<String>,
    onPublishPost: (mood: String, text: String, isPublic: Boolean) -> Unit,
    onToggleLike: (WallPost) -> Unit,
    onToggleVisibility: (WallPost) -> Unit,
    onDeletePost: (String) -> Unit,
    onSelectAuthor: (PublicProfile) -> Unit,
    modifier: Modifier = Modifier,
) {
    val copy = localizedCopy(language)
    val isArabic = language == AppLanguage.AR

    var selectedTab by remember { mutableIntStateOf(0) }
    var postText by remember { mutableStateOf("") }
    var selectedMood by remember { mutableStateOf("😊") }
    var isPublicPost by remember { mutableStateOf(true) }

    val moods = listOf("😊", "🎉", "☕", "🌙", "🎵", "💡", "🔥")
    val dateFormat = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
        ) {
            val tabTitles = listOf(
                if (isArabic) "العام" else "Public",
                if (isArabic) "الأصدقاء" else "Friends",
                if (isArabic) "حائطي" else "My Wall",
            )
            TabRow(selectedTabIndex = selectedTab) {
                tabTitles.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(title, maxLines = 1) },
                        modifier = Modifier.testTag("wall_tab_$idx"),
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Composer card
                item(key = "wall_composer") {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedTextField(
                                value = postText,
                                onValueChange = { if (it.length <= 800) postText = it },
                                placeholder = {
                                    Text(if (isArabic) "بماذا تفكر اليوم؟" else "What's on your mind?")
                                },
                                minLines = 2,
                                maxLines = 4,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("wall_post_input"),
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                moods.forEach { mood ->
                                    FilterChip(
                                        selected = selectedMood == mood,
                                        onClick = { selectedMood = mood },
                                        label = { Text(mood) },
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                FilterChip(
                                    selected = !isPublicPost,
                                    onClick = { isPublicPost = !isPublicPost },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (isPublicPost) Icons.Default.Public else Icons.Default.Group,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    label = {
                                        Text(if (isPublicPost) copy.publicVisibility else copy.friendsOnly)
                                    },
                                    modifier = Modifier.testTag("wall_visibility_chip"),
                                )

                                Button(
                                    onClick = {
                                        val clean = postText.trim()
                                        if (clean.isNotEmpty()) {
                                            onPublishPost(selectedMood, clean, isPublicPost)
                                            postText = ""
                                        }
                                    },
                                    enabled = postText.isNotBlank(),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("wall_publish_button"),
                                ) {
                                    Text(copy.postToWall)
                                }
                            }
                        }
                    }
                }

                when (wallPostsState) {
                    is UiState.Loading -> item {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    is UiState.Error -> item {
                        Text(wallPostsState.message, color = MaterialTheme.colorScheme.error)
                    }
                    is UiState.Success -> {
                        val filtered = wallPostsState.data
                            .filterNot { it.authorId in ignoredUids }
                            .filter { post ->
                                when (selectedTab) {
                                    0 -> post.isPublic
                                    1 -> post.authorId == currentUserId || post.authorId in friendUids || !post.isPublic
                                    else -> post.authorId == currentUserId
                                }
                            }

                        if (filtered.isEmpty()) {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = copy.emptyWall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(24.dp),
                                    )
                                }
                            }
                        } else {
                            items(filtered, key = { it.id.ifBlank { it.hashCode().toString() } }) { post ->
                                val isMine = post.authorId == currentUserId
                                val isLiked = currentUserId in post.likedByUids
                                val authorProfile = discoverableUsers.firstOrNull { it.userId == post.authorId }
                                    ?: PublicProfile(
                                        id = post.authorId,
                                        userId = post.authorId,
                                        username = post.authorName,
                                        gender = post.authorGender,
                                        country = post.authorCountry,
                                    )
                                val timeText = post.createdAt?.toDate()?.let { dateFormat.format(it) } ?: ""

                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            DardeshAvatar(
                                                name = post.authorName,
                                                gender = post.authorGender,
                                                presence = authorProfile.presence,
                                                avatarUrl = authorProfile.avatarUrl,
                                                size = 42.dp,
                                                modifier = Modifier.clickable { onSelectAuthor(authorProfile) },
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = post.authorName,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.clickable { onSelectAuthor(authorProfile) },
                                                    )
                                                    if (post.mood.isNotBlank()) {
                                                        Spacer(Modifier.width(6.dp))
                                                        Text(post.mood)
                                                    }
                                                }
                                                Text(
                                                    text = buildString {
                                                        append(timeText)
                                                        if (post.authorCountry.isNotBlank()) append(" • ${post.authorCountry}")
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            Surface(
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = if (isMine) Modifier.clickable { onToggleVisibility(post) } else Modifier,
                                            ) {
                                                Text(
                                                    text = if (post.isPublic) "🌐" else "👥",
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                )
                                            }
                                        }

                                        Spacer(Modifier.height(10.dp))
                                        Text(
                                            text = post.text,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )

                                        Spacer(Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            TextButton(
                                                onClick = { onToggleLike(post) },
                                                modifier = Modifier.testTag("wall_like_${post.id}"),
                                            ) {
                                                Icon(
                                                    imageVector = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                                    contentDescription = "Like",
                                                    tint = if (isLiked) BusyRed else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text("${post.likeCount}")
                                            }

                                            if (isMine) {
                                                IconButton(
                                                    onClick = { onDeletePost(post.id) },
                                                    modifier = Modifier.testTag("wall_delete_${post.id}"),
                                                ) {
                                                    Icon(
                                                        Icons.Default.Delete,
                                                        contentDescription = "Delete post",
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
}
