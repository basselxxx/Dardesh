package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.AppLanguage
import com.example.data.model.VideoCallSession
import com.example.ui.components.DardeshAvatar
import com.example.ui.components.localizedCopy
import com.example.ui.theme.BusyRed
import com.example.ui.theme.DardeshViolet
import com.example.ui.theme.OnlineGreen
import kotlinx.coroutines.delay

@Composable
fun VideoCallScreen(
    call: VideoCallSession,
    currentUserId: String,
    language: AppLanguage,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onEnd: () -> Unit,
    onSwitchCallType: (String) -> Unit,
) {
    BackHandler(onBack = onEnd)

    val context = LocalContext.current
    val copy = localizedCopy(language)
    val isArabic = language == AppLanguage.AR

    val isIncomingRinging = call.status == "ringing" && call.calleeId == currentUserId
    val peerName = if (call.callerId == currentUserId) call.calleeName else call.callerName

    var micMuted by remember { mutableStateOf(false) }
    var cameraEnabled by remember(call.callType) { mutableStateOf(call.callType == "video") }
    var useFrontCamera by remember { mutableStateOf(true) }
    var speakerOn by remember { mutableStateOf(call.callType == "video") }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var audioOnlyFallback by remember { mutableStateOf(false) }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasCameraPermission = results[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        hasAudioPermission = results[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    }

    // Request camera/mic permissions just-in-time only when entering/accepting a call
    LaunchedEffect(call.id, call.callType) {
        if (!isIncomingRinging && !audioOnlyFallback) {
            val needed = buildList {
                if (call.callType == "video" && !hasCameraPermission) add(Manifest.permission.CAMERA)
                if (!hasAudioPermission) add(Manifest.permission.RECORD_AUDIO)
            }
            if (needed.isNotEmpty()) {
                permissionLauncher.launch(needed.toTypedArray())
            }
        }
    }

    // Update speakerphone routing via AudioManager
    DisposableEffect(speakerOn) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        runCatching {
            @Suppress("DEPRECATION")
            audioManager?.isSpeakerphoneOn = speakerOn
        }
        onDispose {
            runCatching {
                @Suppress("DEPRECATION")
                audioManager?.isSpeakerphoneOn = false
            }
        }
    }

    // Active call timer
    LaunchedEffect(call.status) {
        if (call.status == "active") {
            while (true) {
                delay(1000L)
                elapsedSeconds += 1
            }
        } else {
            elapsedSeconds = 0
        }
    }

    val timerText = remember(elapsedSeconds) {
        val mins = elapsedSeconds / 60
        val secs = elapsedSeconds % 60
        "%02d:%02d".format(mins, secs)
    }

    val pulseTransition = rememberInfiniteTransition(label = "call_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulse_scale",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A0A1B), Color(0xFF1A103D), Color(0xFF09091A))
                )
            )
            .safeDrawingPadding(),
    ) {
        // Real CameraX local preview layer when video mode is active & camera granted
        if (!isIncomingRinging && cameraEnabled && hasCameraPermission && !audioOnlyFallback) {
            CameraXPreviewSurface(
                useFrontCamera = useFrontCamera,
                modifier = Modifier.fillMaxSize(),
            )
            // Subtle dark scrim for control readability
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.25f))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top peer header
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    color = Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Text(
                        text = when {
                            isIncomingRinging -> copy.incomingCall
                            call.status == "active" -> "${copy.connected} • $timerText"
                            call.status == "declined" -> if (isArabic) "تم رفض المكالمة" else "Call Declined"
                            call.status == "ended" -> if (isArabic) "انتهت المكالمة" else "Call Ended"
                            else -> copy.calling
                        },
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = peerName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (cameraEnabled && !audioOnlyFallback) copy.videoCall else copy.voiceCall,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.78f),
                )
            }

            // Center visual (Avatar pulse or Permission prompt card)
            if (!isIncomingRinging && cameraEnabled && !hasCameraPermission && !audioOnlyFallback) {
                Surface(
                    color = Color(0xFF181838).copy(alpha = 0.92f),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            Icons.Default.Videocam,
                            contentDescription = null,
                            tint = DardeshViolet,
                            modifier = Modifier.size(40.dp),
                        )
                        Text(
                            text = if (isArabic)
                                "يرجى السماح بالوصول إلى الكاميرا والميكروفون لإجراء مكالمة الفيديو"
                            else
                                "Camera & microphone permissions enable live video calling.",
                            color = Color.White,
                            textAlign = TextAlign.Center,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.CAMERA,
                                            Manifest.permission.RECORD_AUDIO,
                                        )
                                    )
                                },
                                modifier = Modifier.testTag("grant_call_permissions_button"),
                            ) {
                                Text(if (isArabic) "منح الأذونات" else "Grant Access")
                            }
                            OutlinedButton(
                                onClick = {
                                    audioOnlyFallback = true
                                    cameraEnabled = false
                                    onSwitchCallType("audio")
                                },
                                modifier = Modifier.testTag("audio_only_fallback_button"),
                            ) {
                                Text(if (isArabic) "صوت فقط" else "Audio Only", color = Color.White)
                            }
                        }
                    }
                }
            } else if (isIncomingRinging || !cameraEnabled || audioOnlyFallback) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .scale(pulseScale)
                            .border(3.dp, DardeshViolet.copy(alpha = 0.7f), CircleShape)
                            .padding(8.dp),
                    ) {
                        DardeshAvatar(
                            name = peerName,
                            presence = "available",
                            size = 112.dp,
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    if (call.status == "active") {
                        Text(
                            text = if (cameraEnabled) "Live Video Stream Active" else "HD Voice Connected",
                            color = OnlineGreen,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            } else {
                Spacer(Modifier.height(1.dp))
            }

            // Bottom call controls
            if (isIncomingRinging) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = onDecline,
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = BusyRed,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .testTag("decline_call_button"),
                        ) {
                            Icon(Icons.Default.CallEnd, contentDescription = copy.decline, modifier = Modifier.size(30.dp))
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(copy.decline, color = Color.White, style = MaterialTheme.typography.labelMedium)
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = {
                                permissionLauncher.launch(
                                    if (call.callType == "video") {
                                        arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                                    } else {
                                        arrayOf(Manifest.permission.RECORD_AUDIO)
                                    }
                                )
                                onAccept()
                            },
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = OnlineGreen,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .testTag("accept_call_button"),
                        ) {
                            Icon(
                                imageVector = if (call.callType == "video") Icons.Default.Videocam else Icons.Default.Call,
                                contentDescription = copy.accept,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(copy.accept, color = Color.White, style = MaterialTheme.typography.labelMedium)
                    }
                }
            } else {
                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(32.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CallControlButton(
                            icon = if (micMuted) Icons.Default.MicOff else Icons.Default.Mic,
                            label = if (micMuted) "Unmute" else "Mute",
                            active = !micMuted,
                            onClick = { micMuted = !micMuted },
                            testTag = "call_toggle_mic",
                        )

                        CallControlButton(
                            icon = if (cameraEnabled) Icons.Default.Videocam else Icons.Default.VideocamOff,
                            label = if (cameraEnabled) "Cam On" else "Cam Off",
                            active = cameraEnabled,
                            onClick = {
                                val next = !cameraEnabled
                                cameraEnabled = next
                                audioOnlyFallback = !next
                                onSwitchCallType(if (next) "video" else "audio")
                            },
                            testTag = "call_toggle_camera",
                        )

                        if (cameraEnabled && hasCameraPermission) {
                            CallControlButton(
                                icon = Icons.Default.Cameraswitch,
                                label = "Flip",
                                active = true,
                                onClick = { useFrontCamera = !useFrontCamera },
                                testTag = "call_flip_camera",
                            )
                        }

                        CallControlButton(
                            icon = Icons.AutoMirrored.Filled.VolumeUp,
                            label = "Speaker",
                            active = speakerOn,
                            onClick = { speakerOn = !speakerOn },
                            testTag = "call_toggle_speaker",
                        )

                        Button(
                            onClick = onEnd,
                            colors = ButtonDefaults.buttonColors(containerColor = BusyRed, contentColor = Color.White),
                            shape = CircleShape,
                            modifier = Modifier
                                .size(56.dp)
                                .testTag("call_end_button"),
                        ) {
                            Icon(Icons.Default.CallEnd, contentDescription = copy.endCall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CallControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onClick,
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = if (active) Color.White.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.08f),
                contentColor = Color.White,
            ),
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .testTag(testTag),
        ) {
            Icon(icon, contentDescription = label)
        }
    }
}

@Composable
private fun CameraXPreviewSurface(
    useFrontCamera: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember(context) {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    DisposableEffect(lifecycleOwner, useFrontCamera) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        val listener = Runnable {
            runCatching {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val selector = if (useFrontCamera) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview)
            }
        }
        cameraProviderFuture.addListener(listener, executor)
        onDispose {
            runCatching {
                cameraProviderFuture.get().unbindAll()
            }
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier,
    )
}
