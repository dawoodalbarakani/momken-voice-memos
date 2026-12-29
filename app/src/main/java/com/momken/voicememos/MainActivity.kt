package com.momken.voicememos

import android.Manifest
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
    val recordingElapsed by RecorderState.elapsedMillis.collectAsState()
    val waveformSamples by RecorderState.waveformSamples.collectAsState()
    var recordings by remember { mutableStateOf(emptyList<Recording>()) }
    var playingPath by remember { mutableStateOf<String?>(null) }
    var playbackStatus by remember { mutableStateOf(PlaybackStatus.IDLE) }
    var playbackError by remember { mutableStateOf<String?>(null) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var playbackPositionMs by remember { mutableStateOf(0) }
    var playbackDurationMs by remember { mutableStateOf(0) }
    var playbackSpeed by remember { mutableStateOf(1.0f) }
    var isSeeking by remember { mutableStateOf(false) }
    val isPlaying = playbackStatus == PlaybackStatus.PLAYING
    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf("all") }
    var sortOrder by remember { mutableStateOf(RecordingSortOrder.NEWEST) }
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedPaths by remember { mutableStateOf(emptySet<String>()) }
    var renameTarget by remember { mutableStateOf<Recording?>(null) }
    var trimTarget by remember { mutableStateOf<Recording?>(null) }
    var trimStartMs by remember { mutableStateOf(0f) }
    var trimEndMs by remember { mutableStateOf(0f) }
    var trimOutputTitle by remember { mutableStateOf("") }
    var trimError by remember { mutableStateOf<String?>(null) }
    var isTrimming by remember { mutableStateOf(false) }
    var replaceTarget by remember { mutableStateOf<Recording?>(null) }
    var replaceStartMs by remember { mutableStateOf(0L) }
    var replaceEndMs by remember { mutableStateOf(0L) }
    var replaceError by remember { mutableStateOf<String?>(null) }
    var isReplacing by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<Recording?>(null) }
    var renameText by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val repository = remember(context) { RecordingRepository(context) }
    val audioFocus = remember(context) {
        PlaybackAudioFocus(
            context = context,
            isPlaying = { playbackStatus == PlaybackStatus.PLAYING },
            onPause = {
                if (playbackStatus == PlaybackStatus.PLAYING) {
                    runCatching {
                        player?.pause()
                        playbackStatus = PlaybackStatus.PAUSED
                    }.onFailure {
                        releaseMediaPlayer(player)
                        player = null
                        playingPath = null
                        playbackStatus = PlaybackStatus.ERROR
                        playbackError = context.getString(R.string.playback_failed)
                    }
                }
            },
            onResume = {
                if (playbackStatus == PlaybackStatus.PAUSED) {
                    runCatching {
                        player?.start()
                        playbackStatus = PlaybackStatus.PLAYING
                    }.onFailure {
                        releaseMediaPlayer(player)
                        player = null
                        playingPath = null
                        playbackStatus = PlaybackStatus.ERROR
                        playbackError = context.getString(R.string.playback_failed)
                    }
                }
            }
        )
    }
    DisposableEffect(audioFocus) {
        onDispose { audioFocus.release() }
    }
    val selectedForSharing = shareableRecordings(recordings.filter { it.file.absolutePath in selectedPaths })
    val visibleRecordings = sortRecordings(
        filterRecordings(
            recordings, searchQuery,
            favoritesOnly = selectedTab == "favorites",
            deletedOnly = selectedTab == "trash"
        ),
        sortOrder
    )

    suspend fun refreshLibrary() {
        recordings = withContext(Dispatchers.IO) { repository.list() }
    }

    val permissions = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result[Manifest.permission.RECORD_AUDIO] == true) startRecording(context)
    }

    LaunchedEffect(lastSaved) {
        refreshLibrary()
    }

    LaunchedEffect(playingPath, playbackStatus, isSeeking) {
        while (playingPath != null && playbackStatus == PlaybackStatus.PLAYING && !isSeeking) {
            val activePlayer = player
            if (activePlayer != null) {
                runCatching {
                    playbackPositionMs = activePlayer.currentPosition
                    playbackDurationMs = activePlayer.duration
                }
            }
            delay(250)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            releaseMediaPlayer(player)
            player = null
        }
    }

    fun togglePlayback(recording: Recording) {
        val path = recording.file.absolutePath
        if (playingPath == path) {
            when (playbackStatus) {
                PlaybackStatus.PREPARING -> return
                PlaybackStatus.PLAYING -> runCatching {
                    audioFocus.abandon()
                    player?.pause()
                    playbackStatus = PlaybackStatus.PAUSED
                }.onFailure {
                    audioFocus.abandon()
                    releaseMediaPlayer(player)
                    player = null
                    playingPath = null
                    playbackError = context.getString(R.string.playback_failed)
                    playbackStatus = PlaybackStatus.ERROR
                }
                PlaybackStatus.PAUSED, PlaybackStatus.READY -> runCatching {
                    check(audioFocus.request()) { context.getString(R.string.playback_audio_focus_failed) }
                    player?.start()
                    playbackStatus = PlaybackStatus.PLAYING
                    playbackError = null
                }.onFailure { error ->
                    audioFocus.abandon()
                    releaseMediaPlayer(player)
                    player = null
                    playingPath = null
                    playbackError = error.message ?: context.getString(R.string.playback_failed)
                    playbackStatus = PlaybackStatus.ERROR
                }
                PlaybackStatus.IDLE, PlaybackStatus.ERROR -> Unit
            }
            return
        }

        audioFocus.abandon()
        releaseMediaPlayer(player)
        player = null
        playingPath = path
        playbackStatus = PlaybackStatus.PREPARING
        playbackError = null
        playbackPositionMs = 0
        playbackDurationMs = 0
        playbackSpeed = 1.0f

        val newPlayer = MediaPlayer()
        player = newPlayer
        try {
            newPlayer.setDataSource(path)
            newPlayer.setOnPreparedListener { preparedPlayer ->
                if (player !== preparedPlayer) return@setOnPreparedListener
                playbackDurationMs = preparedPlayer.duration.coerceAtLeast(0)
                playbackPositionMs = 0
                runCatching {
                    check(audioFocus.request()) { context.getString(R.string.playback_audio_focus_failed) }
                    preparedPlayer.start()
                    playbackStatus = PlaybackStatus.PLAYING
                }.onFailure { error ->
                    audioFocus.abandon()
                    releaseMediaPlayer(preparedPlayer)
                    player = null
                    playingPath = null
                    playbackStatus = PlaybackStatus.ERROR
                    playbackError = error.message ?: context.getString(R.string.playback_failed)
                }
            }
            newPlayer.setOnCompletionListener { completedPlayer ->
                if (player === completedPlayer) {
                    audioFocus.abandon()
                    releaseMediaPlayer(completedPlayer)
                    player = null
                    playingPath = null
                    playbackStatus = PlaybackStatus.IDLE
                    playbackPositionMs = 0
                    playbackDurationMs = 0
                }
            }
            newPlayer.setOnErrorListener { failedPlayer, _, _ ->
                if (player === failedPlayer) {
                    audioFocus.abandon()
                    releaseMediaPlayer(failedPlayer)
                    player = null
                    playingPath = null
                    playbackStatus = PlaybackStatus.ERROR
                    playbackPositionMs = 0
                    playbackDurationMs = 0
                    playbackError = context.getString(R.string.playback_failed)
                }
                true
            }
            newPlayer.prepareAsync()
        } catch (_: Exception) {
            audioFocus.abandon()
            if (player === newPlayer) {
                runCatching { newPlayer.release() }
                player = null
            }
            playingPath = null
            playbackStatus = PlaybackStatus.ERROR
            playbackPositionMs = 0
            playbackDurationMs = 0
            playbackError = context.getString(R.string.playback_failed)
        }
    }


    fun seekPlayback(offsetMs: Long) {
        if (!playbackStatus.canSeek()) return
        val activePlayer = player ?: return
        runCatching {
            val target = skipPosition(activePlayer.currentPosition, activePlayer.duration, offsetMs)
            activePlayer.seekTo(target)
            playbackPositionMs = target
        }.onFailure {
            audioFocus.abandon()
            releaseMediaPlayer(activePlayer)
            player = null
            playingPath = null
            playbackStatus = PlaybackStatus.ERROR
            playbackError = context.getString(R.string.playback_failed)
        }
    }

    fun cyclePlaybackSpeed() {
        if (playbackStatus != PlaybackStatus.PLAYING) return
        val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
        val nextSpeed = speeds[(speeds.indexOf(playbackSpeed).coerceAtLeast(0) + 1) % speeds.size]
        val activePlayer = player ?: return
        runCatching {
            activePlayer.setPlaybackParams(PlaybackParams().setSpeed(nextSpeed))
            playbackSpeed = nextSpeed
        }.onFailure {
            playbackError = context.getString(R.string.playback_speed_failed)
        }
    }

    val latestSessionCallbacks = rememberUpdatedState(
        PlaybackSessionCallbacks(
            onPlay = {
                recordings.firstOrNull { it.file.absolutePath == playingPath }?.let { recording ->
                    if (playbackStatus != PlaybackStatus.PLAYING) togglePlayback(recording)
                }
            },
            onPause = {
                recordings.firstOrNull { it.file.absolutePath == playingPath }?.let { recording ->
                    if (playbackStatus == PlaybackStatus.PLAYING) togglePlayback(recording)
                }
            },
            onStop = {
                audioFocus.abandon()
                releaseMediaPlayer(player)
                player = null
                playingPath = null
                playbackStatus = PlaybackStatus.IDLE
                playbackPositionMs = 0
                playbackDurationMs = 0
            },
            onSeekTo = { requestedPosition ->
                val activePlayer = player
                if (activePlayer != null && playbackStatus.canSeek()) {
                    val target = requestedPosition.coerceIn(0L, playbackDurationMs.toLong()).toInt()
                    runCatching {
                        activePlayer.seekTo(target)
                        playbackPositionMs = target
                    }
                }
            },
            onRewind = { seekPlayback(-15_000L) },
            onFastForward = { seekPlayback(15_000L) }
        )
    )
    val playbackSession = remember(context) { PlaybackSessionController(context) }
    SideEffect {
        playbackSession.setCallbacks(latestSessionCallbacks.value)
    }
    LaunchedEffect(
        playbackSession,
        playingPath,
        playbackStatus,
        playbackPositionMs,
        playbackDurationMs,
        playbackSpeed,
        recordings
    ) {
        val currentTitle = recordings.firstOrNull {
            it.file.absolutePath == playingPath
        }?.title
        playbackSession.update(
            title = currentTitle,
            durationMs = playbackDurationMs.toLong(),
            positionMs = playbackPositionMs.toLong(),
            status = playbackStatus,
            speed = playbackSpeed
        )
    }
    DisposableEffect(playbackSession) {
        onDispose { playbackSession.release() }
    }

    MaterialTheme {
        Surface(color = Color(0xFFF7F6F2), modifier = Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().padding(horizontal = 22.dp)) {
                Spacer(Modifier.height(24.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(stringResource(R.string.app_name), fontSize = 28.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF20201F))
                        Text(stringResource(R.string.your_recordings), color = Color(0xFF85837E), fontSize = 14.sp)
                    }
                    Box(Modifier.size(44.dp).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
                        Text("M", color = Color(0xFFD94841), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    }
                }
                Spacer(Modifier.height(20.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(stringResource(R.string.search_recordings)) }
                )
                Row(Modifier.fillMaxWidth().background(Color(0xFFECEAE5), RoundedCornerShape(16.dp)).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    LibraryTab(stringResource(R.string.library_all), selectedTab == "all", Modifier.weight(1f)) { selectedTab = "all"; isSelectionMode = false; selectedPaths = emptySet() }
                    LibraryTab(stringResource(R.string.library_favorites), selectedTab == "favorites", Modifier.weight(1f)) { selectedTab = "favorites"; isSelectionMode = false; selectedPaths = emptySet() }
                    LibraryTab(stringResource(R.string.library_trash), selectedTab == "trash", Modifier.weight(1f)) { selectedTab = "trash" }
                }
                Column(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = {
                            isSelectionMode = !isSelectionMode
                            selectedPaths = emptySet()
                        }) {
                            Text(stringResource(if (isSelectionMode) R.string.cancel_selection else R.string.select_recordings))
                        }
                        TextButton(onClick = {
                            val orders = RecordingSortOrder.values()
                            sortOrder = orders[(orders.indexOf(sortOrder) + 1) % orders.size]
                        }) {
                            Text(
                                stringResource(
                                    when (sortOrder) {
                                        RecordingSortOrder.NEWEST -> R.string.sort_newest
                                        RecordingSortOrder.OLDEST -> R.string.sort_oldest
                                        RecordingSortOrder.NAME_ASC -> R.string.sort_name
                                        RecordingSortOrder.DURATION_DESC -> R.string.sort_duration
                                    }
                                )
                            )
                        }
                    }
                    if (isSelectionMode && selectedForSharing.isNotEmpty()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = {
                                shareRecordings(context, selectedForSharing)
                                isSelectionMode = false
                                selectedPaths = emptySet()
                            }) {
                                Text(stringResource(R.string.share_selected, selectedForSharing.size))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))

                Box(Modifier.fillMaxWidth().weight(1f).animateContentSize()) {
                    if (visibleRecordings.isEmpty()) {
                        Column(
                            Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("◖)))", fontSize = 42.sp, color = Color(0xFFB6B3AC))
                            Spacer(Modifier.height(10.dp))
                            Text(
                                stringResource(
                                    when {
                                        searchQuery.isNotBlank() -> R.string.no_matching_recordings
                                        selectedTab == "favorites" -> R.string.no_favorite_recordings
                                        selectedTab == "trash" -> R.string.no_deleted_recordings
                                        recordings.isEmpty() -> R.string.no_recordings
                                        else -> R.string.no_matching_recordings
                                    }
                                ),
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
                            items(visibleRecordings, key = { it.file.absolutePath }) { item ->
                                RecordingRow(
                                    item,
                                    playingPath == item.file.absolutePath,
                                    playingPath == item.file.absolutePath && isPlaying,
                                    onPlay = {
                                        if (isSelectionMode && !item.isDeleted) {
                                            val path = item.file.absolutePath
                                            selectedPaths = if (path in selectedPaths) selectedPaths - path else selectedPaths + path
                                        } else if (!item.isDeleted) {
                                            togglePlayback(item)
                                        }
                                    },
                                    isSelectionMode = isSelectionMode,
                                    isBatchSelected = item.file.absolutePath in selectedPaths,
                                    onFavorite = {
                                        scope.launch {
                                            withContext(Dispatchers.IO) { repository.setFavorite(item, !item.isFavorite) }
                                            refreshLibrary()
                                        }
                                    },
                                    onShare = { shareRecording(context, item) },
                                    onTrim = {
                                        trimTarget = item
                                        trimStartMs = 0f
                                        trimEndMs = item.durationSeconds * 1_000f
                                        trimOutputTitle = "${item.title} (trimmed)"
                                        trimError = null
                                    },
                                    onRename = {
                                        renameTarget = item
                                        renameText = item.title
                                    },
                                    onTrash = {
                                        scope.launch {
                                            withContext(Dispatchers.IO) { repository.moveToTrash(item) }
                                            refreshLibrary()
                                        }
                                    },
                                    onRestore = {
                                        scope.launch {
                                            withContext(Dispatchers.IO) { repository.restore(item) }
                                            refreshLibrary()
                                        }
                                    },
                                    onDelete = { deleteTarget = item }
                                )
                            }
                        }
                    }
                }

                if (playingPath != null) {
                    Column(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                        val currentTitle = recordings.firstOrNull {
                            it.file.absolutePath == playingPath
                        }?.title ?: playingPath?.substringAfterLast('/')?.substringBeforeLast('.').orEmpty()
                        Text(
                            stringResource(R.string.now_playing, currentTitle),
                            color = Color(0xFF292825),
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            maxLines = 1
                        )
                        if (playbackStatus == PlaybackStatus.PREPARING) {
                            Text(
                                stringResource(R.string.preparing_playback),
                                color = Color(0xFF6F6C66),
                                fontSize = 13.sp
                            )
                        }
                        if (playbackStatus.canSeek() && playbackDurationMs > 0) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(stringResource(R.string.playback_position), color = Color(0xFF6F6C66), fontSize = 12.sp)
                                Text(
                                    "${formatDuration(playbackPositionMs / 1000)} / ${formatDuration(playbackDurationMs / 1000)}",
                                    color = Color(0xFF6F6C66),
                                    fontSize = 12.sp
                                )
                            }
                            Slider(
                                value = playbackPositionMs.coerceIn(0, playbackDurationMs).toFloat(),
                                onValueChange = {
                                    if (playbackStatus.canSeek()) {
                                        isSeeking = true
                                        playbackPositionMs = it.toInt()
                                    }
                                },
                                onValueChangeFinished = {
                                    if (playbackStatus.canSeek()) {
                                        runCatching { player?.seekTo(playbackPositionMs) }
                                    }
                                    isSeeking = false
                                },
                                valueRange = 0f..playbackDurationMs.toFloat()
                            )
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = { seekPlayback(-15_000L) }) {
                                    Text(stringResource(R.string.skip_backward))
                                }
                                if (playbackStatus == PlaybackStatus.PLAYING) {
                                    TextButton(onClick = { cyclePlaybackSpeed() }) {
                                        Text(stringResource(R.string.playback_speed, playbackSpeed.toString()))
                                    }
                                }
                                TextButton(onClick = { seekPlayback(15_000L) }) {
                                    Text(stringResource(R.string.skip_forward))
                                }
                            }
                        }
                    }
                }
                playbackError?.let { message ->
                    Text(
                        message,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        color = Color(0xFFD94841),
                        fontSize = 13.sp
                    )
                }

                when (recorderStatus) {
                    RecorderStatus.RECORDING, RecorderStatus.PAUSED -> {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                stringResource(
                                    if (recorderStatus == RecorderStatus.RECORDING) R.string.recording_in_progress
                                    else R.string.recording_paused
                                ),
                                color = if (recorderStatus == RecorderStatus.RECORDING) Color(0xFFD94841) else Color(0xFF85837E),
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                formatDuration((recordingElapsed / 1000L).toInt()),
                                color = Color(0xFF292825),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        RecordingWaveform(samples = waveformSamples)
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

                    val recordButtonColor by animateColorAsState(
                        targetValue = if (recorderStatus == RecorderStatus.RECORDING || recorderStatus == RecorderStatus.PAUSED) Color(0xFF292825) else Color(0xFFE84B45),
                        label = "record-button-color"
                    )
                    Box(
                        Modifier.minimumInteractiveComponentSize()
                            .size(78.dp)
                            .background(recordButtonColor, CircleShape)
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

        if (deleteTarget != null) {
            AlertDialog(
                onDismissRequest = { deleteTarget = null },
                title = { Text(stringResource(R.string.confirm_delete_title)) },
                text = { Text(stringResource(R.string.confirm_delete_message)) },
                confirmButton = {
                    TextButton(onClick = {
                        val target = deleteTarget
                        deleteTarget = null
                        if (target != null) scope.launch {
                            runCatching {
                                withContext(Dispatchers.IO) { repository.permanentlyDelete(target) }
                                refreshLibrary()
                            }
                        }
                    }) { Text(stringResource(R.string.delete_permanently), color = Color(0xFFD94841)) }
                },
                dismissButton = {
                    TextButton(onClick = { deleteTarget = null }) { Text(stringResource(R.string.cancel)) }
                }
            )
        }
        if (trimTarget != null) {
            val target = trimTarget
            val durationMs = (target?.durationSeconds ?: 0) * 1_000f
            AlertDialog(
                onDismissRequest = { if (!isTrimming) trimTarget = null },
                title = { Text(stringResource(R.string.trim_recording)) },
                text = {
                    Column {
                        OutlinedTextField(
                            value = trimOutputTitle,
                            onValueChange = { trimOutputTitle = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text(stringResource(R.string.trim_copy_name)) }
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            stringResource(R.string.trim_start, formatDuration((trimStartMs / 1_000f).toInt())),
                            color = Color(0xFF55534F)
                        )
                        Slider(
                            value = trimStartMs,
                            onValueChange = { trimStartMs = it.coerceAtMost(trimEndMs - 1_000f).coerceAtLeast(0f) },
                            valueRange = 0f..(durationMs - 2_000f).coerceAtLeast(0f)
                        )
                        Text(
                            stringResource(R.string.trim_end, formatDuration((trimEndMs / 1_000f).toInt())),
                            color = Color(0xFF55534F)
                        )
                        Slider(
                            value = trimEndMs.coerceIn(1_000f, durationMs.coerceAtLeast(1_000f)),
                            onValueChange = { trimEndMs = it.coerceAtLeast(trimStartMs + 1_000f) },
                            valueRange = (trimStartMs + 1_000f).coerceAtMost(durationMs)..durationMs.coerceAtLeast(trimStartMs + 1_000f)
                        )
                        trimError?.let {
                            Text(it, color = Color(0xFFD94841), fontSize = 13.sp)
                        }
                    }
                },
                confirmButton = {
                    Column(horizontalAlignment = Alignment.End) {
                        TextButton(
                            enabled = !isTrimming && target != null,
                            onClick = {
                                replaceTarget = target
                                replaceStartMs = trimStartMs.toLong()
                                replaceEndMs = trimEndMs.toLong()
                                replaceError = null
                                trimTarget = null
                            }
                        ) {
                            Text(stringResource(R.string.replace_original))
                        }
                        TextButton(
                            enabled = !isTrimming && target != null,
                            onClick = {
                                val recording = target ?: return@TextButton
                                val start = trimStartMs.toLong()
                                val end = trimEndMs.toLong()
                                scope.launch {
                                    isTrimming = true
                                    trimError = null
                                    runCatching {
                                        withContext(Dispatchers.IO) {
                                            repository.trimRecordingCopy(recording, start, end, trimOutputTitle)
                                        }
                                    }.onSuccess {
                                        refreshLibrary()
                                        trimTarget = null
                                    }.onFailure {
                                        trimError = context.getString(R.string.trim_failed)
                                    }
                                    isTrimming = false
                                }
                            }
                        ) {
                            Text(stringResource(if (isTrimming) R.string.trimming else R.string.trim_save_copy))
                        }
                    }
                },
                dismissButton = {
                    TextButton(enabled = !isTrimming, onClick = { trimTarget = null }) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            )
        }
        if (replaceTarget != null) {
            val target = replaceTarget
            AlertDialog(
                onDismissRequest = { if (!isReplacing) replaceTarget = null },
                title = { Text(stringResource(R.string.replace_confirmation_title)) },
                text = {
                    Column {
                        Text(stringResource(R.string.replace_confirmation_message))
                        replaceError?.let {
                            Spacer(Modifier.height(8.dp))
                            Text(it, color = Color(0xFFD94841), fontSize = 13.sp)
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = !isReplacing && target != null,
                        onClick = {
                            val recording = target ?: return@TextButton
                            scope.launch {
                                isReplacing = true
                                replaceError = null
                                runCatching {
                                    withContext(Dispatchers.IO) {
                                        repository.replaceRecordingWithTrimmedCopy(recording, replaceStartMs, replaceEndMs)
                                    }
                                }.onSuccess {
                                    refreshLibrary()
                                    replaceTarget = null
                                }.onFailure {
                                    replaceError = it.message ?: context.getString(R.string.replace_failed)
                                }
                                isReplacing = false
                            }
                        }
                    ) {
                        Text(stringResource(if (isReplacing) R.string.replacing else R.string.replace_confirm_action))
                    }
                },
                dismissButton = {
                    TextButton(enabled = !isReplacing, onClick = { replaceTarget = null }) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            )
        }
        if (renameTarget != null) {
            AlertDialog(
                onDismissRequest = { renameTarget = null },
                title = { Text(stringResource(R.string.rename_recording)) },
                text = {
                    OutlinedTextField(
                        value = renameText,
                        onValueChange = { renameText = it },
                        singleLine = true,
                        label = { Text(stringResource(R.string.recording_name)) }
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        val target = renameTarget
                        if (target != null) {
                            scope.launch {
                                withContext(Dispatchers.IO) { repository.rename(target, renameText) }
                                refreshLibrary()
                            }
                        }
                        renameTarget = null
                    }) { Text(stringResource(R.string.save)) }
                },
                dismissButton = {
                    TextButton(onClick = { renameTarget = null }) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            )
        }
    }
}


@Composable
private fun LibraryTab(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val background by animateColorAsState(if (selected) Color.White else Color.Transparent, label = "tab-background")
    val foreground by animateColorAsState(if (selected) Color(0xFF292825) else Color(0xFF77746E), label = "tab-foreground")
    Surface(
        modifier = modifier.minimumInteractiveComponentSize().selectable(selected = selected, role = Role.Tab, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = background,
        shadowElevation = if (selected) 1.dp else 0.dp
    ) {
        Box(Modifier.padding(vertical = 10.dp, horizontal = 6.dp), contentAlignment = Alignment.Center) {
            Text(label, color = foreground, fontSize = 13.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
        }
    }
}

@Composable
private fun RecordingWaveform(samples: List<Float>) {
    Canvas(
        modifier = Modifier.fillMaxWidth().height(44.dp)
            .background(Color(0xFFFCE9E7), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp)
    ) {
        val count = samples.size.coerceAtLeast(1)
        val slotWidth = size.width / count
        val stroke = (slotWidth * 0.48f).coerceAtLeast(2f)
        samples.forEachIndexed { index, amplitude ->
            val barHeight = (size.height * amplitude.coerceIn(0.04f, 1f)).coerceAtLeast(3f)
            val x = slotWidth * index + slotWidth / 2f
            drawLine(
                color = Color(0xFFD94841),
                start = Offset(x, (size.height - barHeight) / 2f),
                end = Offset(x, (size.height + barHeight) / 2f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun RecordingRow(
    recording: Recording,
    isSelected: Boolean,
    isPlaying: Boolean,
    isSelectionMode: Boolean,
    isBatchSelected: Boolean,
    onPlay: () -> Unit,
    onFavorite: () -> Unit,
    onShare: () -> Unit,
    onTrim: () -> Unit,
    onRename: () -> Unit,
    onTrash: () -> Unit,
    onRestore: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isSelectionMode && !recording.isDeleted && isBatchSelected) {
            Color(0xFFFFF0EE)
        } else {
            Color.White
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        onClickLabel = stringResource(
                            if (isSelectionMode && !recording.isDeleted) R.string.select_recording
                            else R.string.play_recording
                        ),
                        role = Role.Button,
                        onClick = onPlay
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(42.dp).background(Color(0xFFFCE9E7), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        when {
                            isSelectionMode && !recording.isDeleted && isBatchSelected -> "✓"
                            isSelectionMode && !recording.isDeleted -> "○"
                            isSelected && isPlaying -> "Ⅱ"
                            else -> "▶"
                        },
                        color = Color(0xFFD94841),
                        fontSize = 16.sp
                    )
                }
                Column(Modifier.weight(1f).padding(start = 13.dp)) {
                    Text(recording.title, fontWeight = FontWeight.Medium, color = Color(0xFF292825))
                    Text(recording.createdAt, color = Color(0xFF99968F), fontSize = 12.sp)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(recording.durationLabel, color = Color(0xFF6F6C66), fontSize = 12.sp)
                    Text(stringResource(R.string.audio_format_m4a), color = Color(0xFF99968F), fontSize = 10.sp)
                }
            }
            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            ) {
                if (recording.isDeleted) {
                    TextButton(onClick = onRestore) { Text(stringResource(R.string.restore)) }
                    TextButton(onClick = onDelete) { Text(stringResource(R.string.delete_permanently)) }
                } else {
                    TextButton(onClick = onFavorite) {
                        Text(stringResource(if (recording.isFavorite) R.string.remove_favorite else R.string.add_favorite))
                    }
                    TextButton(onClick = onShare) { Text(stringResource(R.string.share_recording)) }
                    if (recording.durationSeconds >= 2) {
                        TextButton(onClick = onTrim) { Text(stringResource(R.string.trim_recording)) }
                    }
                    TextButton(onClick = onRename) { Text(stringResource(R.string.rename)) }
                    TextButton(onClick = onTrash) { Text(stringResource(R.string.move_to_trash)) }
                }
            }
        }
    }
}

private fun shareRecording(context: Context, recording: Recording) {
    shareRecordings(context, listOf(recording))
}

private fun shareRecordings(context: Context, recordings: List<Recording>) {
    val shareable = shareableRecordings(recordings)
    if (shareable.isEmpty()) {
        Toast.makeText(context, R.string.share_failed, Toast.LENGTH_SHORT).show()
        return
    }
    runCatching {
        val uris = shareable.map { recording ->
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                recording.file
            )
        }
        val shareIntent = Intent(
            if (uris.size == 1) Intent.ACTION_SEND else Intent.ACTION_SEND_MULTIPLE
        ).apply {
            type = "audio/mp4"
            if (uris.size == 1) {
                putExtra(Intent.EXTRA_STREAM, uris.first())
            } else {
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            }
            val clip = ClipData.newUri(context.contentResolver, shareable.first().title, uris.first())
            uris.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
            clipData = clip
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(shareIntent, context.getString(R.string.share_recording))
        )
    }.onFailure {
        Toast.makeText(context, R.string.share_failed, Toast.LENGTH_SHORT).show()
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
