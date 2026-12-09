package com.example.ui.auth

import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.auth.GoogleSignInButton
import com.example.ui.motion.LenisEasing
import com.example.ui.motion.LenisTransitions
import com.example.ui.motion.lenisEntrance
import com.example.ui.motion.lenisTween
import com.example.ui.motion.rememberLenisFlingBehavior
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.EmberRed
import com.example.ui.theme.MistWhite
import com.example.ui.theme.OnyxBlack
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.SlateText
import com.example.ui.theme.SteelBorder

private const val TAG = "VideoAuthScreen"

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isVideoPaused by remember { mutableStateOf(false) }

    val pulseTransition = rememberInfiniteTransition(label = "login_pulse")
    val beaconAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = lenisTween(durationMillis = 1500, easing = LenisEasing.ExpoInOut),
            repeatMode = RepeatMode.Reverse
        ),
        label = "beacon_alpha"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PitchBlack)
    ) {
        // Poster fallback underneath for instant first-frame visual
        Image(
            painter = painterResource(id = R.drawable.img_crimson_login_art),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Full-bleed looping MP4 background video
        LoopingBackgroundVideo(
            rawResId = R.raw.login_bg_loop,
            isPaused = isVideoPaused,
            modifier = Modifier.fillMaxSize()
        )

        // Cinematic Black / Grey / Crimson vignette overlay for crisp foreground readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to PitchBlack.copy(alpha = 0.78f),
                            0.35f to PitchBlack.copy(alpha = 0.28f),
                            0.62f to OnyxBlack.copy(alpha = 0.72f),
                            1.0f to PitchBlack.copy(alpha = 0.96f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .verticalScroll(
                    state = rememberScrollState(),
                    flingBehavior = rememberLenisFlingBehavior()
                )
                .padding(horizontal = 22.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Brand & Video Control Bar
            Row(
                modifier = Modifier.fillMaxWidth().lenisEntrance(delayMs = 40),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = CrimsonContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.65f))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_kryxsa_logo),
                            contentDescription = "Kryxsa logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp))
                        )
                    }
                    Column {
                        Text(
                            text = "KRYXSA",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MistWhite
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(CrimsonRed.copy(alpha = beaconAlpha))
                            )
                            Text(
                                text = stringResource(R.string.tagline).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = EmberRed
                            )
                        }
                    }
                }

                Surface(
                    color = CharcoalCard.copy(alpha = 0.78f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, SteelBorder)
                ) {
                    IconButton(
                        onClick = { isVideoPaused = !isVideoPaused },
                        modifier = Modifier.size(48.dp).testTag("video_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isVideoPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = if (isVideoPaused) "Play background video" else "Pause background video",
                            tint = MistWhite
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(140.dp))

            // Bottom Glassmorphic Black/Grey/Red Sign-In Card
            Surface(
                color = CharcoalSurface.copy(alpha = 0.90f),
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(1.dp, SteelBorder),
                modifier = Modifier.fillMaxWidth().lenisEntrance(delayMs = 140)
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "OWN YOUR RITUAL.\nSPEAK FLUENTLY.",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MistWhite
                        )
                        Text(
                            text = "Sync daily routines, streak-driven calendars, and smart language drills across devices.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SlateText
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AuthFeatureChip(
                            icon = Icons.Default.LocalFireDepartment,
                            label = "Streaks",
                            modifier = Modifier.weight(1f)
                        )
                        AuthFeatureChip(
                            icon = Icons.Default.CalendarMonth,
                            label = "Milestones",
                            modifier = Modifier.weight(1f)
                        )
                        AuthFeatureChip(
                            icon = Icons.Default.Bolt,
                            label = "Routines",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    AnimatedVisibility(
                        visible = errorMessage != null,
                        enter = LenisTransitions.panelEnter(),
                        exit = LenisTransitions.panelExit()
                    ) {
                        Surface(
                            color = CoralContainer,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, CoralAlert.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = CoralAlert,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    GoogleSignInButton(
                        onAuthSuccess = {
                            errorMessage = null
                            onAuthSuccess()
                        },
                        onAuthError = { msg ->
                            errorMessage = msg
                        }
                    )

                    Text(
                        text = "Secured by Google Sign-In · Cloud Firestore Sync",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateText,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthFeatureChip(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = CharcoalCard,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, SteelBorder),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = CrimsonRed,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MistWhite
            )
        }
    }
}

@Composable
private fun LoopingBackgroundVideo(
    rawResId: Int,
    isPaused: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var isVideoReady by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, mediaPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            val mp = mediaPlayer ?: return@LifecycleEventObserver
            runCatching {
                when (event) {
                    Lifecycle.Event.ON_PAUSE -> if (mp.isPlaying) mp.pause()
                    Lifecycle.Event.ON_RESUME -> if (!isPaused && isVideoReady && !mp.isPlaying) mp.start()
                    else -> Unit
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(isPaused, mediaPlayer, isVideoReady) {
        val mp = mediaPlayer
        if (mp != null && isVideoReady) {
            runCatching {
                if (isPaused && mp.isPlaying) {
                    mp.pause()
                } else if (!isPaused && !mp.isPlaying) {
                    mp.start()
                }
            }
        }
        onDispose {}
    }

    AndroidView(
        factory = { ctx ->
            TextureView(ctx).apply {
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    private var surface: Surface? = null

                    override fun onSurfaceTextureAvailable(
                        surfaceTexture: SurfaceTexture,
                        width: Int,
                        height: Int
                    ) {
                        val s = Surface(surfaceTexture)
                        surface = s
                        try {
                            val uri = Uri.parse("android.resource://${context.packageName}/$rawResId")
                            val mp = MediaPlayer().apply {
                                setDataSource(context, uri)
                                setSurface(s)
                                isLooping = true
                                setVolume(0f, 0f)
                                setVideoScalingMode(MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING)
                                setOnPreparedListener { prepared ->
                                    isVideoReady = true
                                    if (!isPaused) {
                                        prepared.start()
                                    }
                                }
                                setOnErrorListener { _, what, extra ->
                                    Log.w(TAG, "MediaPlayer error ($what, $extra); showing poster fallback")
                                    true
                                }
                                prepareAsync()
                            }
                            mediaPlayer = mp
                        } catch (e: Exception) {
                            Log.w(TAG, "Video playback unavailable; showing poster fallback", e)
                        }
                    }

                    override fun onSurfaceTextureSizeChanged(
                        surfaceTexture: SurfaceTexture,
                        width: Int,
                        height: Int
                    ) = Unit

                    override fun onSurfaceTextureDestroyed(surfaceTexture: SurfaceTexture): Boolean {
                        isVideoReady = false
                        mediaPlayer?.let { mp ->
                            runCatching {
                                if (mp.isPlaying) mp.stop()
                                mp.release()
                            }
                        }
                        mediaPlayer = null
                        surface?.release()
                        surface = null
                        return true
                    }

                    override fun onSurfaceTextureUpdated(surfaceTexture: SurfaceTexture) = Unit
                }
            }
        },
        modifier = modifier.alpha(if (isVideoReady) 1f else 0f)
    )
}
