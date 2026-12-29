package com.momken.voicememos

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { VoiceMemosApp() }
    }
}

@Composable
private fun VoiceMemosApp() {
    val context = LocalContext.current
    val recorderStatus by RecorderState.status.collectAsState()
    val lastSaved by RecorderState.lastSavedPath.collectAsState()
    val recorderError by RecorderState.errorMessage.collectAsState()
    var recordings by remember { mutableStateOf(emptyList<Recording>()) }
    var playingPath by remember { mutableStateOf<String?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }

    val permissions = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result[Manifest.permission.RECORD_AUDIO] == true) startRecording(context)
    }

    LaunchedEffect(lastSaved) {
        recordings = withContext(Dispatchers.IO) { RecordingRepository(context).list() }
    }
    DisposableEffect(Unit) {
        onDispose {
            player?.setOnCompletionListener(null)
            player?.release()
            player = null
        }
    }

    fun togglePlayback(recording: Recording) {
        val path = recording.file.absolutePath
        try {
            if (playingPath == path && player != null) {
                if (isPlaying) {
                    player?.pause()
                    isPlaying = false
                } else {
                    player?.start()
                    isPlaying = true
                }
                return
            }

            player?.setOnCompletionListener(null)
            player?.release()
            player = MediaPlayer().apply {
                setDataSource(path)
                setOnCompletionListener {
                    playingPath = null
                    isPlaying = false
                    it.release()
                    player = null
                }
                setOnErrorListener { mediaPlayer, _, _ ->
                    mediaPlayer.release()
                    player = null
                    playingPath = null
                    isPlaying = false
                    true
                }
                prepare()
                start()
            }
            playingPath = path
            isPlaying = true
        } catch (_: Exception) {
            player?.release()
            player = null
            playingPath = null
            isPlaying = false
        }
    }

    MaterialTheme {
        Surface(color = Color(0xFFF7F6F2), modifier = Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().padding(horizontal = 22.dp)) {
                Spacer(Modifier.height(30.dp))
                Text(
                    stringResource(R.string.app_name),
                    fontSize = 30.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF20201F)
                )
                Text(stringResource(R.string.your_recordings), color = Color(0xFF85837E), fontSize = 14.sp)
                Spacer(Modifier.height(28.dp))

                Box(Modifier.fillMaxWidth().weight(1f)) {
                    if (recordings.isEmpty()) {
                        Column(
                            Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("◖)))", fontSize = 42.sp, color = Color(0xFFB6B3AC))
                            Spacer(Modifier.height(10.dp))
                            Text(
                                stringResource(R.string.no_recordings),
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF55534F)
                            )
                            Text(
                                stringResource(R.string.empty_recordings_hint),
                                color = Color(0xFF99968F),
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(recordings, key = { it.file.absolutePath }) { item ->
                                RecordingRow(
                                    item,
                                    playingPath == item.file.absolutePath,
                                    playingPath == item.file.absolutePath && isPlaying
                                ) { togglePlayback(item) }
                            }
                        }
                    }
                }

                when (recorderStatus) {
                    RecorderStatus.RECORDING -> {
                        Text(stringResource(R.string.recording_in_progress), color = Color(0xFFD94841), fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(10.dp))
                    }
                    RecorderStatus.PAUSED -> {
                        Text(stringResource(R.string.recording_paused), color = Color(0xFF85837E), fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(10.dp))
                    }
                    RecorderStatus.ERROR -> {
                        Text(
                            recorderError ?: stringResource(R.string.recording_failed),
                            color = Color(0xFFD94841),
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                    RecorderStatus.IDLE -> Unit
                }

                Row(
                    Modifier.fillMaxWidth().padding(bottom = 30.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (recorderStatus == RecorderStatus.RECORDING ||
                        recorderStatus == RecorderStatus.PAUSED
                    ) {
                        Box(
                            Modifier.padding(end = 20.dp)
                                .size(54.dp)
                                .background(Color(0xFFE8E5DE), CircleShape)
                                .clickable {
                                    if (recorderStatus == RecorderStatus.RECORDING) {
                                        controlRecording(context, RecordingService.ACTION_PAUSE)
                                    } else {
                                        controlRecording(context, RecordingService.ACTION_RESUME)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if (recorderStatus == RecorderStatus.RECORDING) "Ⅱ" else "▶",
                                color = Color(0xFF292825),
                                fontSize = 21.sp
                            )
                        }
                    }

                    Box(
                        Modifier.size(78.dp)
                            .background(Color(0xFFE84B45), CircleShape)
                            .clickable {
                                when (recorderStatus) {
                                    RecorderStatus.RECORDING, RecorderStatus.PAUSED ->
                                        controlRecording(context, RecordingService.ACTION_STOP)
                                    else -> {
                                        if (ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.RECORD_AUDIO
                                            ) == PackageManager.PERMISSION_GRANTED
                                        ) {
                                            startRecording(context)
                                        } else {
                                            permissions.launch(
                                                if (Build.VERSION.SDK_INT >= 33) {
                                                    arrayOf(
                                                        Manifest.permission.RECORD_AUDIO,
                                                        Manifest.permission.POST_NOTIFICATIONS
                                                    )
                                                } else {
                                                    arrayOf(Manifest.permission.RECORD_AUDIO)
                                                }
                                            )
                                        }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            Modifier.size(
                                if (recorderStatus == RecorderStatus.RECORDING ||
                                    recorderStatus == RecorderStatus.PAUSED
                                ) 25.dp else 30.dp
                            ).background(
                                Color.White,
                                RoundedCornerShape(
                                    if (recorderStatus == RecorderStatus.RECORDING ||
                                        recorderStatus == RecorderStatus.PAUSED
                                    ) 5.dp else 50.dp
                                )
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecordingRow(
    recording: Recording,
    isSelected: Boolean,
    isPlaying: Boolean,
    onPlay: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onPlay)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(42.dp).background(Color(0xFFFCE9E7), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (isSelected && isPlaying) "Ⅱ" else "▶",
                    color = Color(0xFFD94841),
                    fontSize = 16.sp
                )
            }
            Column(Modifier.weight(1f).padding(start = 13.dp)) {
                Text(recording.title, fontWeight = FontWeight.Medium, color = Color(0xFF292825))
                Text(
                    recording.createdAt,
                    color = Color(0xFF99968F),
                    fontSize = 12.sp
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(recording.durationLabel, color = Color(0xFF6F6C66), fontSize = 12.sp)
                Text(stringResource(R.string.audio_format_m4a), color = Color(0xFF99968F), fontSize = 10.sp)
            }
        }
    }
}

private fun startRecording(context: Context) {
    val intent = Intent(context, RecordingService::class.java)
        .setAction(RecordingService.ACTION_START)
    ContextCompat.startForegroundService(context, intent)
}

private fun controlRecording(context: Context, action: String) {
    context.startService(Intent(context, RecordingService::class.java).setAction(action))
}
