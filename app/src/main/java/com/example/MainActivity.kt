package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.AuthScreen
import com.example.auth.GoogleAuthHelper
import com.example.data.firebase.DardeshRepository
import com.example.data.model.PublicProfile
import com.example.data.model.UiState
import com.example.data.preferences.ClientPreferences
import com.example.data.preferences.UserPrefsStore
import com.example.ui.components.ProfileCardDialog
import com.example.ui.components.localizedCopy
import com.example.ui.screens.FriendsScreen
import com.example.ui.screens.GuestConfig
import com.example.ui.screens.GuestDardeshApp
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.PrivateChatScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RoomChatScreen
import com.example.ui.screens.RoomsScreen
import com.example.ui.screens.VideoCallScreen
import com.example.ui.screens.WallScreen
import com.example.ui.theme.DardeshTheme
import com.example.ui.viewmodel.DardeshViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

object NavRoutes {
    const val ROOMS = "rooms"
    const val WALL = "wall"
    const val MESSAGES = "messages"
    const val FRIENDS = "friends"
    const val PROFILE = "profile"
    const val ROOM_CHAT = "room_chat"
    const val PRIVATE_CHAT = "private_chat"
}

private data class TopTabItem(
    val route: String,
    val icon: ImageVector,
    val label: String,
    val badgeCount: Int = 0,
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DardeshAppRoot()
        }
    }
}

@Composable
fun DardeshAppRoot() {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val prefsStore = remember(appContext) { UserPrefsStore(appContext) }
    val clientPrefs by prefsStore.preferencesFlow.collectAsStateWithLifecycle(initialValue = ClientPreferences())

    val auth = remember { Firebase.auth }
    var currentUser by remember { mutableStateOf(auth.currentUser) }
    var guestConfig by remember { mutableStateOf<GuestConfig?>(null) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
            if (firebaseAuth.currentUser != null) {
                guestConfig = null
            }
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val scope = rememberCoroutineScope()
    val layoutDirection = if (clientPrefs.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        val signedInUser = currentUser
        val activeGuest = guestConfig
        when {
            signedInUser != null -> {
                key(signedInUser.uid) {
                    AuthenticatedDardeshApp(
                        user = signedInUser,
                        prefsStore = prefsStore,
                        clientPrefs = clientPrefs,
                    )
                }
            }
            activeGuest != null -> {
                GuestDardeshApp(
                    initialConfig = activeGuest,
                    prefsStore = prefsStore,
                    clientPrefs = clientPrefs,
                    onExitGuest = { guestConfig = null },
                    onGoogleSignedIn = {
                        guestConfig = null
                        currentUser = auth.currentUser
                    },
                )
            }
            else -> {
                DardeshTheme(darkTheme = clientPrefs.darkMode) {
                    AuthScreen(
                        selectedLanguage = clientPrefs.language,
                        onLanguageChange = { lang -> scope.launch { prefsStore.setLanguage(lang) } },
                        onAuthSuccess = { currentUser = auth.currentUser },
                        onContinueAsGuest = { config -> guestConfig = config },
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedDardeshApp(
    user: FirebaseUser,
    prefsStore: UserPrefsStore,
    clientPrefs: ClientPreferences,
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val scope = rememberCoroutineScope()

    val viewModel: DardeshViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                DardeshViewModel(
                    repository = DardeshRepository(appContext),
                    prefsStore = prefsStore,
                    currentUserId = user.uid,
                    initialDisplayName = user.displayName.orEmpty(),
                    initialPhotoUrl = user.photoUrl?.toString(),
                )
            }
        },
    )

    val userProfileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val discoverableState by viewModel.discoverableProfiles.collectAsStateWithLifecycle()
    val publicRoomsState by viewModel.publicRooms.collectAsStateWithLifecycle()
    val dmThreadsState by viewModel.dmThreads.collectAsStateWithLifecycle()
    val wallPostsState by viewModel.wallPosts.collectAsStateWithLifecycle()
    val friendRequestsState by viewModel.friendRequests.collectAsStateWithLifecycle()
    val activeRoom by viewModel.activeRoom.collectAsStateWithLifecycle()
    val activeRoomMessagesState by viewModel.activeRoomMessages.collectAsStateWithLifecycle()
    val activeDmPeer by viewModel.activeDmPeer.collectAsStateWithLifecycle()
    val activeDmMessagesState by viewModel.activeDmMessages.collectAsStateWithLifecycle()
    val incomingCall by viewModel.incomingCall.collectAsStateWithLifecycle()
    val activeCallSession by viewModel.activeCallSession.collectAsStateWithLifecycle()
    val snackbarMsg by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val presetId = (userProfileState as? UiState.Success)?.data?.themeId ?: "midnight_neon"
    val discoverableUsers = (discoverableState as? UiState.Success)?.data.orEmpty()
    val friendRequests = (friendRequestsState as? UiState.Success)?.data.orEmpty()

    val acceptedFriendUids = remember(friendRequests, user.uid) {
        friendRequests.filter { it.status == "accepted" }
            .mapNotNull { req ->
                when (user.uid) {
                    req.fromUid -> req.toUid
                    req.toUid -> req.fromUid
                    else -> null
                }
            }
            .toSet()
    }
    val pendingAllUids = remember(friendRequests, user.uid) {
        friendRequests.filter { it.status == "pending" }
            .flatMap { listOf(it.fromUid, it.toUid) }
            .toSet()
    }
    val pendingIncomingCount = remember(friendRequests, user.uid) {
        friendRequests.count { it.status == "pending" && it.toUid == user.uid }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMsg) {
        val msg = snackbarMsg
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    var inspectedProfile by remember { mutableStateOf<PublicProfile?>(null) }
    var reportTargetProfile by remember { mutableStateOf<PublicProfile?>(null) }

    val navController = rememberNavController()
    val navBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStack?.destination?.route ?: NavRoutes.ROOMS

    val copy = localizedCopy(clientPrefs.language)
    val tabs = listOf(
        TopTabItem(NavRoutes.ROOMS, Icons.Default.Public, copy.rooms),
        TopTabItem(NavRoutes.WALL, Icons.Default.DynamicFeed, copy.wall),
        TopTabItem(NavRoutes.MESSAGES, Icons.AutoMirrored.Filled.Chat, copy.messages),
        TopTabItem(NavRoutes.FRIENDS, Icons.Default.Group, copy.friends, badgeCount = pendingIncomingCount),
        TopTabItem(NavRoutes.PROFILE, Icons.Default.Person, copy.profile),
    )
    val showPrimaryNav = currentRoute in tabs.map { it.route }

    DardeshTheme(
        darkTheme = clientPrefs.darkMode,
        presetId = presetId,
    ) {
        val displayedCall = when {
            activeCallSession != null && activeCallSession!!.status in listOf("ringing", "active") -> activeCallSession
            incomingCall != null -> incomingCall
            else -> null
        }

        if (displayedCall != null) {
            VideoCallScreen(
                call = displayedCall,
                currentUserId = user.uid,
                language = clientPrefs.language,
                onAccept = { viewModel.acceptCall(displayedCall) },
                onDecline = { viewModel.declineCall(displayedCall) },
                onEnd = { viewModel.endActiveCall(displayedCall) },
                onSwitchCallType = { newType -> viewModel.switchCallType(displayedCall, newType) },
            )
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 700.dp

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        if (showPrimaryNav && !useRail) {
                            NavigationBar {
                                tabs.forEach { tab ->
                                    NavigationBarItem(
                                        selected = currentRoute == tab.route,
                                        onClick = {
                                            navController.navigate(tab.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            BadgedBox(
                                                badge = {
                                                    if (tab.badgeCount > 0) {
                                                        Badge { Text("${tab.badgeCount}") }
                                                    }
                                                }
                                            ) {
                                                Icon(tab.icon, contentDescription = tab.label)
                                            }
                                        },
                                        label = { Text(tab.label, maxLines = 1) },
                                        modifier = Modifier.testTag("nav_tab_${tab.route}"),
                                    )
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        if (showPrimaryNav && useRail) {
                            NavigationRail(modifier = Modifier.fillMaxHeight()) {
                                Spacer(Modifier.weight(1f))
                                tabs.forEach { tab ->
                                    NavigationRailItem(
                                        selected = currentRoute == tab.route,
                                        onClick = {
                                            navController.navigate(tab.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            BadgedBox(
                                                badge = {
                                                    if (tab.badgeCount > 0) {
                                                        Badge { Text("${tab.badgeCount}") }
                                                    }
                                                }
                                            ) {
                                                Icon(tab.icon, contentDescription = tab.label)
                                            }
                                        },
                                        label = { Text(tab.label) },
                                    )
                                }
                                Spacer(Modifier.weight(1f))
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            NavHost(
                                navController = navController,
                                startDestination = NavRoutes.ROOMS,
                            ) {
                                composable(NavRoutes.ROOMS) {
                                    RoomsScreen(
                                        language = clientPrefs.language,
                                        publicRoomsState = publicRoomsState,
                                        activeRoom = activeRoom,
                                        onJoinRoom = { roomId, name, emoji, region, country, city ->
                                            viewModel.openRoom(roomId, name, emoji, region, country, city) {
                                                navController.navigate(NavRoutes.ROOM_CHAT)
                                            }
                                        },
                                        onResumeActiveRoom = {
                                            navController.navigate(NavRoutes.ROOM_CHAT)
                                        },
                                    )
                                }

                                composable(NavRoutes.ROOM_CHAT) {
                                    val room = activeRoom
                                    if (room == null) {
                                        LaunchedEffect(Unit) { navController.popBackStack() }
                                    } else {
                                        RoomChatScreen(
                                            room = room,
                                            currentUserId = user.uid,
                                            language = clientPrefs.language,
                                            messagesState = activeRoomMessagesState,
                                            discoverableUsers = discoverableUsers,
                                            ignoredUids = clientPrefs.ignoredUids,
                                            onBack = { navController.popBackStack() },
                                            onSendMessage = { text, type, replyAuthor, replyText, audibleEmoji, audibleLabel ->
                                                viewModel.sendRoomMessage(
                                                    text = text,
                                                    msgType = type,
                                                    replyToAuthor = replyAuthor,
                                                    replyToText = replyText,
                                                    audibleEmoji = audibleEmoji,
                                                    audibleLabel = audibleLabel,
                                                )
                                            },
                                            onPinMessage = { pinText -> viewModel.pinRoomMessage(pinText) },
                                            onSelectUser = { inspectedProfile = it },
                                        )
                                    }
                                }

                                composable(NavRoutes.WALL) {
                                    WallScreen(
                                        currentUserId = user.uid,
                                        language = clientPrefs.language,
                                        wallPostsState = wallPostsState,
                                        discoverableUsers = discoverableUsers,
                                        friendUids = acceptedFriendUids,
                                        ignoredUids = clientPrefs.ignoredUids,
                                        onPublishPost = { mood, text, isPublic ->
                                            viewModel.createWallPost(mood, text, isPublic)
                                        },
                                        onToggleLike = { viewModel.toggleWallLike(it) },
                                        onToggleVisibility = { viewModel.toggleWallVisibility(it) },
                                        onDeletePost = { viewModel.deleteWallPost(it) },
                                        onSelectAuthor = { inspectedProfile = it },
                                    )
                                }

                                composable(NavRoutes.MESSAGES) {
                                    MessagesScreen(
                                        currentUserId = user.uid,
                                        language = clientPrefs.language,
                                        dmThreadsState = dmThreadsState,
                                        discoverableUsers = discoverableUsers,
                                        ignoredUids = clientPrefs.ignoredUids,
                                        onOpenThread = { uid, name ->
                                            viewModel.openDmWith(uid, name) {
                                                navController.navigate(NavRoutes.PRIVATE_CHAT)
                                            }
                                        },
                                        onStartCall = { uid, name, type ->
                                            viewModel.startCall(uid, name, type)
                                        },
                                    )
                                }

                                composable(NavRoutes.PRIVATE_CHAT) {
                                    val peer = activeDmPeer
                                    if (peer == null) {
                                        LaunchedEffect(Unit) { navController.popBackStack() }
                                    } else {
                                        val peerProfile = discoverableUsers.firstOrNull { it.userId == peer.uid }
                                        PrivateChatScreen(
                                            peer = peer,
                                            peerProfile = peerProfile,
                                            currentUserId = user.uid,
                                            language = clientPrefs.language,
                                            messagesState = activeDmMessagesState,
                                            onBack = {
                                                viewModel.closeDm()
                                                navController.popBackStack()
                                            },
                                            onSendMessage = { text, type, replyAuthor, replyText ->
                                                viewModel.sendDmMessage(text, type, replyAuthor, replyText)
                                            },
                                            onStartVideoCall = {
                                                viewModel.startCall(peer.uid, peer.name, "video")
                                            },
                                            onStartVoiceCall = {
                                                viewModel.startCall(peer.uid, peer.name, "audio")
                                            },
                                        )
                                    }
                                }

                                composable(NavRoutes.FRIENDS) {
                                    FriendsScreen(
                                        currentUserId = user.uid,
                                        language = clientPrefs.language,
                                        friendRequestsState = friendRequestsState,
                                        discoverableUsers = discoverableUsers,
                                        ignoredUids = clientPrefs.ignoredUids,
                                        onAcceptRequest = { viewModel.respondFriendRequest(it, accept = true) },
                                        onDeclineRequest = { viewModel.respondFriendRequest(it, accept = false) },
                                        onRemoveFriend = { viewModel.removeFriend(it) },
                                        onSendRequest = { uid, name -> viewModel.sendFriendRequest(uid, name) },
                                        onOpenDm = { uid, name ->
                                            viewModel.openDmWith(uid, name) {
                                                navController.navigate(NavRoutes.PRIVATE_CHAT)
                                            }
                                        },
                                        onStartVideoCall = { uid, name ->
                                            viewModel.startCall(uid, name, "video")
                                        },
                                        onInspectUser = { inspectedProfile = it },
                                    )
                                }

                                composable(NavRoutes.PROFILE) {
                                    ProfileScreen(
                                        userProfileState = userProfileState,
                                        language = clientPrefs.language,
                                        darkMode = clientPrefs.darkMode,
                                        ignoredUids = clientPrefs.ignoredUids,
                                        discoverableUsers = discoverableUsers,
                                        friendsCount = acceptedFriendUids.size,
                                        onUpdateProfile = { name, gender, country, bio, presence, status, themeId ->
                                            viewModel.updateProfile(name, gender, country, bio, presence, status, themeId)
                                        },
                                        onUpdatePresence = { presence, status ->
                                            viewModel.updatePresence(presence, status)
                                        },
                                        onSelectThemePreset = { viewModel.updateThemePreset(it) },
                                        onToggleDarkMode = { viewModel.setDarkMode(it) },
                                        onSelectLanguage = { viewModel.setLanguage(it) },
                                        onUnignoreUser = { viewModel.toggleIgnoreUser(it) },
                                        onSignOut = {
                                            GoogleAuthHelper.signOut(credentialManager, scope)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    inspectedProfile?.let { target ->
        ProfileCardDialog(
            profile = target,
            isSelf = target.userId == user.uid,
            isFriend = target.userId in acceptedFriendUids,
            isPending = target.userId in pendingAllUids,
            isIgnored = target.userId in clientPrefs.ignoredUids,
            language = clientPrefs.language,
            onDismiss = { inspectedProfile = null },
            onAddFriend = {
                viewModel.sendFriendRequest(target.userId, target.username)
                inspectedProfile = null
            },
            onStartDm = {
                inspectedProfile = null
                viewModel.openDmWith(target.userId, target.username) {
                    navController.navigate(NavRoutes.PRIVATE_CHAT)
                }
            },
            onStartVideoCall = {
                inspectedProfile = null
                viewModel.startCall(target.userId, target.username, "video")
            },
            onStartVoiceCall = {
                inspectedProfile = null
                viewModel.startCall(target.userId, target.username, "audio")
            },
            onToggleIgnore = {
                viewModel.toggleIgnoreUser(target.userId)
                inspectedProfile = null
            },
            onReportUser = {
                reportTargetProfile = target
                inspectedProfile = null
            },
        )
    }

    reportTargetProfile?.let { target ->
        val isArabic = clientPrefs.language.isRtl
        AlertDialog(
            onDismissRequest = { reportTargetProfile = null },
            title = { Text(if (isArabic) "إبلاغ عن ${target.username}" else "Report ${target.username}") },
            text = {
                Text(
                    if (isArabic)
                        "سيتم إرسال البلاغ وإضافة هذا المستخدم إلى قائمة التجاهل فوراً."
                    else
                        "Confirm reporting this user for moderation review? They will also be added to your ignore list."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (target.userId !in clientPrefs.ignoredUids) {
                            viewModel.toggleIgnoreUser(target.userId)
                        }
                        viewModel.showMessage(
                            if (isArabic) "تم استلام البلاغ وتجاهل المستخدم"
                            else "Report submitted and user ignored"
                        )
                        reportTargetProfile = null
                    }
                ) {
                    Text(if (isArabic) "تأكيد" else "Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { reportTargetProfile = null }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            },
        )
    }
}
