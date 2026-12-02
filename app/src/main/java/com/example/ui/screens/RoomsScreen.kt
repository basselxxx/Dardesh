package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.ChatRoom
import com.example.data.model.UiState
import com.example.data.model.WorldDirectory
import com.example.ui.components.localizedCopy
import com.example.ui.theme.OnlineGreen

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoomsScreen(
    language: AppLanguage,
    publicRoomsState: UiState<List<ChatRoom>>,
    activeRoom: ChatRoom?,
    onJoinRoom: (roomId: String, name: String, emoji: String, region: String, country: String, city: String) -> Unit,
    onResumeActiveRoom: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val copy = localizedCopy(language)
    val isArabic = language == AppLanguage.AR

    var searchQuery by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }
    val expandedRegions = remember { mutableStateMapOf("arab_world" to true) }
    val expandedCountries = remember { mutableStateMapOf<String, Boolean>() }

    val firestoreRooms = (publicRoomsState as? UiState.Success)?.data.orEmpty()
    val firestoreRoomCounts = remember(firestoreRooms) {
        firestoreRooms.associateBy({ it.id }, { it.activeCount.toInt() })
    }

    val query = searchQuery.trim().lowercase()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("create_room_fab"),
            ) {
                Icon(Icons.Default.Add, contentDescription = copy.createRoom)
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Active room resume banner
                if (activeRoom != null) {
                    item(key = "active_room_banner") {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onResumeActiveRoom)
                                .testTag("resume_active_room_banner"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(activeRoom.emoji, style = MaterialTheme.typography.titleLarge)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isArabic) "الغرفة المفتوحة حالياً" else "Active Room",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = activeRoom.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Return to room",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }

                // Search bar
                item(key = "search_bar") {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(copy.searchRooms) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = copy.searchRooms) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rooms_search_input"),
                    )
                }

                // Popular Rooms horizontal strip
                if (query.isBlank()) {
                    item(key = "popular_header") {
                        Text(
                            text = "🔥 ${copy.popularRooms}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    item(key = "popular_carousel") {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(WorldDirectory.popularCountries, key = { it.code }) { country ->
                                val liveExtra = firestoreRoomCounts[country.roomIdForMain()] ?: 0
                                val count = country.onlineBaseline + liveExtra
                                Card(
                                    onClick = {
                                        onJoinRoom(
                                            country.roomIdForMain(),
                                            "${country.displayName(isArabic)} Lobby",
                                            country.flag,
                                            "",
                                            country.nameEn,
                                            "",
                                        )
                                    },
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier
                                        .width(156.dp)
                                        .testTag("popular_room_${country.code}"),
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(country.flag, style = MaterialTheme.typography.headlineSmall)
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(OnlineGreen)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = count.toString(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(10.dp))
                                        Text(
                                            text = country.displayName(isArabic),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = if (isArabic) "${country.cities.size} مدن" else "${country.cities.size} cities",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Community Created Rooms from Firestore
                val communityRooms = firestoreRooms.filter { room ->
                    !room.id.startsWith("country_") && !room.id.startsWith("city_") &&
                        (query.isBlank() || room.name.lowercase().contains(query))
                }
                if (communityRooms.isNotEmpty()) {
                    item(key = "community_header") {
                        Text(
                            text = if (isArabic) "✨ غرف الأعضاء" else "✨ Community Rooms",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    items(communityRooms, key = { "custom_${it.id}" }) { room ->
                        Card(
                            onClick = {
                                onJoinRoom(room.id, room.name, room.emoji, room.region, room.country, room.city)
                            },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("community_room_${room.id}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(room.emoji, style = MaterialTheme.typography.headlineSmall)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = room.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    if (room.creatorName.isNotBlank()) {
                                        Text(
                                            text = if (isArabic) "بواسطة ${room.creatorName}" else "By ${room.creatorName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Text(
                                    text = "👥 ${room.activeCount}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = OnlineGreen,
                                )
                            }
                        }
                    }
                }

                // World Regions Directory
                item(key = "world_header") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Public,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isArabic) "تصفح غرف العالم" else "World Directory",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                WorldDirectory.regions.forEach { region ->
                    val matchingCountries = region.countries.filter { country ->
                        if (query.isBlank()) true
                        else {
                            country.nameEn.lowercase().contains(query) ||
                                country.nameAr.contains(query) ||
                                country.cities.any {
                                    it.nameEn.lowercase().contains(query) || it.nameAr.contains(query)
                                }
                        }
                    }

                    if (matchingCountries.isNotEmpty()) {
                        item(key = "region_${region.id}") {
                            val isRegionExpanded = query.isNotBlank() || (expandedRegions[region.id] == true)
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .clickable {
                                                expandedRegions[region.id] = !(expandedRegions[region.id] ?: false)
                                            }
                                            .padding(horizontal = 16.dp, vertical = 14.dp)
                                            .testTag("region_header_${region.id}"),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(region.emoji, style = MaterialTheme.typography.titleLarge)
                                        Spacer(Modifier.width(12.dp))
                                        Text(
                                            text = region.displayName(isArabic),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = "${matchingCountries.size}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Icon(
                                            imageVector = if (isRegionExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = "Toggle region",
                                        )
                                    }

                                    AnimatedVisibility(visible = isRegionExpanded) {
                                        Column(
                                            modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            matchingCountries.forEach { country ->
                                                val isCountryExpanded = query.isNotBlank() || (expandedCountries[country.code] == true)
                                                Surface(
                                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                                    shape = RoundedCornerShape(14.dp),
                                                    modifier = Modifier.fillMaxWidth(),
                                                ) {
                                                    Column {
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .minimumInteractiveComponentSize()
                                                                .clickable {
                                                                    expandedCountries[country.code] = !isCountryExpanded
                                                                }
                                                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                                                .testTag("country_row_${country.code}"),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                        ) {
                                                            Text(country.flag, style = MaterialTheme.typography.titleLarge)
                                                            Spacer(Modifier.width(10.dp))
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(
                                                                    text = country.displayName(isArabic),
                                                                    style = MaterialTheme.typography.bodyLarge,
                                                                    fontWeight = FontWeight.SemiBold,
                                                                )
                                                                Text(
                                                                    text = "${country.onlineBaseline} ${if (isArabic) "متصل" else "online"}",
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    color = OnlineGreen,
                                                                )
                                                            }
                                                            TextButton(
                                                                onClick = {
                                                                    onJoinRoom(
                                                                        country.roomIdForMain(),
                                                                        "${country.displayName(isArabic)} Lobby",
                                                                        country.flag,
                                                                        region.nameEn,
                                                                        country.nameEn,
                                                                        "",
                                                                    )
                                                                },
                                                                modifier = Modifier.testTag("join_country_${country.code}"),
                                                            ) {
                                                                Text(if (isArabic) "دخول" else "Join")
                                                            }
                                                        }

                                                        AnimatedVisibility(visible = isCountryExpanded) {
                                                            FlowRow(
                                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                                                modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                                                            ) {
                                                                country.cities.forEach { city ->
                                                                    val cityName = if (isArabic) city.nameAr else city.nameEn
                                                                    AssistChip(
                                                                        onClick = {
                                                                            onJoinRoom(
                                                                                "city_${city.id}",
                                                                                "$cityName (${country.displayName(isArabic)})",
                                                                                country.flag,
                                                                                region.nameEn,
                                                                                country.nameEn,
                                                                                city.nameEn,
                                                                            )
                                                                        },
                                                                        leadingIcon = {
                                                                            Icon(
                                                                                Icons.Default.LocationCity,
                                                                                contentDescription = null,
                                                                                modifier = Modifier.size(16.dp),
                                                                            )
                                                                        },
                                                                        label = {
                                                                            Text("$cityName • ${city.activeBaseline}")
                                                                        },
                                                                        modifier = Modifier.testTag("join_city_${city.id}"),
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

                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (showCreateDialog) {
        CreateRoomDialog(
            isArabic = isArabic,
            onDismiss = { showCreateDialog = false },
            onCreate = { roomName, emoji ->
                showCreateDialog = false
                val slug = roomName.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
                    .ifBlank { "room_${System.currentTimeMillis()}" }
                onJoinRoom(
                    "custom_${slug}_${System.currentTimeMillis() % 10000}",
                    roomName,
                    emoji,
                    "Custom",
                    "",
                    "",
                )
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateRoomDialog(
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onCreate: (name: String, emoji: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf("💬") }
    val emojiOptions = listOf("💬", "☕", "🎮", "🎵", "🌙", "⚽", "💻", "🎨")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isArabic) "إنشاء غرفة جديدة" else "Create Custom Room") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 50) name = it },
                    label = { Text(if (isArabic) "اسم الغرفة" else "Room Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_room_name_input"),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    emojiOptions.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (emoji == item) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { emoji = item },
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(item, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.trim().isNotEmpty()) onCreate(name.trim(), emoji) },
                enabled = name.trim().isNotEmpty(),
                modifier = Modifier.testTag("confirm_create_room_button"),
            ) {
                Text(if (isArabic) "إنشاء ودخول" else "Create & Join")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إلغاء" else "Cancel")
            }
        },
    )
}
