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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { VoiceMemosApp() }
    }
}

@Composable
private fun VoiceMemosApp() {
    val context = LocalContext.current
    val recording by RecorderState.isRecording.collectAsState()
    val lastSaved by RecorderState.lastSavedPath.collectAsState()
    var recordings by remember { mutableStateOf(RecordingRepository(context).list()) }
    var playingPath by remember { mutableStateOf<String?>(null) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result[Manifest.permission.RECORD_AUDIO] == true) startRecording(context)
    }

    LaunchedEffect(lastSaved) { recordings = RecordingRepository(context).list() }
    DisposableEffect(Unit) { onDispose { player?.release() } }

    MaterialTheme {
        Surface(color = Color(0xFFF7F6F2), modifier = Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().padding(horizontal = 22.dp)) {
                Spacer(Modifier.height(30.dp))
                Text("Voice Memos", fontSize = 30.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF20201F))
                Text("Your recordings", color = Color(0xFF85837E), fontSize = 14.sp)
                Spacer(Modifier.height(28.dp))
                Box(Modifier.fillMaxWidth().weight(1f)) {
                    if (recordings.isEmpty()) {
                        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("◖)))", fontSize = 42.sp, color = Color(0xFFB6B3AC))
                            Spacer(Modifier.height(10.dp))
                            Text("No Recordings", fontWeight = FontWeight.Medium, color = Color(0xFF55534F))
                            Text("Your voice memos will appear here", color = Color(0xFF99968F), fontSize = 13.sp)
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(recordings, key = { it.file.absolutePath }) { item ->
                                RecordingRow(item, playingPath == item.file.absolutePath) {
                                    try {
                                        player?.release()
                                        player = MediaPlayer().apply {
                                            setDataSource(item.file.absolutePath)
                                            prepare()
                                            start()
                                            setOnCompletionListener { playingPath = null; it.release(); player = null }
                                        }
                                        playingPath = item.file.absolutePath
                                    } catch (_: Exception) { playingPath = null }
                                }
                            }
                        }
                    }
                }
                if (recording) {
                    Text("●  Recording in progress", color = Color(0xFFD94841), fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(12.dp))
                }
                Box(Modifier.fillMaxWidth().padding(bottom = 30.dp), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier.size(78.dp).background(Color(0xFFE84B45), CircleShape).clickable {
                            if (recording) stopRecording(context)
                            else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) startRecording(context)
                            else permissions.launch(if (Build.VERSION.SDK_INT >= 33) arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.POST_NOTIFICATIONS) else arrayOf(Manifest.permission.RECORD_AUDIO))
                        }, contentAlignment = Alignment.Center
                    ) {
                        Box(Modifier.size(if (recording) 25.dp else 30.dp).background(Color.White, RoundedCornerShape(if (recording) 5.dp else 50.dp)))
                    }
                }
            }
        }
    }
}

@Composable
private fun RecordingRow(recording: Recording, isPlaying: Boolean, onPlay: () -> Unit) {
    Surface(shape = RoundedCornerShape(16.dp), color = Color.White, modifier = Modifier.fillMaxWidth().clickable(onClick = onPlay)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).background(Color(0xFFFCE9E7), CircleShape), contentAlignment = Alignment.Center) {
                Text(if (isPlaying) "Ⅱ" else "▶", color = Color(0xFFD94841), fontSize = 16.sp)
            }
            Column(Modifier.weight(1f).padding(start = 13.dp)) {
                Text(recording.title, fontWeight = FontWeight.Medium, color = Color(0xFF292825))
                Text(recording.createdAt, color = Color(0xFF99968F), fontSize = 12.sp)
            }
            Text("M4A", color = Color(0xFF99968F), fontSize = 11.sp)
        }
    }
}

private fun startRecording(context: Context) {
    val intent = Intent(context, RecordingService::class.java).setAction(RecordingService.ACTION_START)
    ContextCompat.startForegroundService(context, intent)
}

private fun stopRecording(context: Context) {
    context.startService(Intent(context, RecordingService::class.java).setAction(RecordingService.ACTION_STOP))
}
