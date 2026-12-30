package com.momken.voicememos

import android.Manifest
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import java.io.File
import java.util.Locale
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private var themeMode by mutableStateOf(ThemeMode.SYSTEM)
    private var appLanguage by mutableStateOf("ar")

    override fun attachBaseContext(newBase: Context) {
        val languageTag = newBase.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
            .getString("app_language", "ar") ?: "ar"
        val locale = Locale.forLanguageTag(languageTag)
        Locale.setDefault(locale)
        val configuration = Configuration(newBase.resources.configuration).apply {
            setLocale(locale)
        }
        super.attachBaseContext(newBase.createConfigurationContext(configuration))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        val preferences = getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        themeMode = ThemeMode.fromStorageValue(preferences.getString("appearance_mode", null))
        appLanguage = preferences.getString("app_language", "ar") ?: "ar"
        setContent {
            VoiceMemosTheme(darkTheme = themeMode.resolveDarkTheme(isSystemInDarkTheme())) {
                VoiceMemosApp(
                    themeMode = themeMode,
                    onThemeModeChange = { selected ->
                        themeMode = selected
                        preferences.edit().putString("appearance_mode", selected.storageValue).apply()
                    },
                    appLanguage = appLanguage,
                    onAppLanguageChange = { selected ->
                        if (selected != appLanguage) {
                            appLanguage = selected
                            preferences.edit().putString("app_language", selected).apply()
                            recreate()
                        }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VoiceMemosApp(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    appLanguage: String,
    onAppLanguageChange: (String) -> Unit
) {
    val context = LocalContext.current
    val appPreferences = remember(context) {
        context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
    }
    var showWhatsNew by remember {
        mutableStateOf(
            shouldShowWhatsNew(
                currentVersionCode = BuildConfig.VERSION_CODE,
                lastSeenVersionCode = appPreferences.getInt("whats_new_version", 0)
            )
        )
    }
    val dismissWhatsNew = {
        showWhatsNew = false
        appPreferences.edit().putInt("whats_new_version", BuildConfig.VERSION_CODE).apply()
    }
    val recorderStatus by RecorderState.status.collectAsState()
    val lastSaved by RecorderState.lastSavedPath.collectAsState()
    val recorderError by RecorderState.errorMessage.collectAsState()
    val recordingElapsed by RecorderState.elapsedMillis.collectAsState()
    val waveformSamples by RecorderState.waveformSamples.collectAsState()
    var recordings by remember { mutableStateOf(emptyList<Recording>()) }
    val playbackConnection = remember(context) { PlaybackServiceConnection(context) }
    val servicePlayback by playbackConnection.state.collectAsState()
    val playingPath = servicePlayback.path
    val playbackStatus = servicePlayback.status
    val playbackError = servicePlayback.error
    val playbackPositionMs = servicePlayback.positionMs
    val playbackDurationMs = servicePlayback.durationMs
    val playbackSpeed = servicePlayback.speed
    var isSeeking by remember { mutableStateOf(false) }
    var playbackWaveform by remember { mutableStateOf<List<Float>>(emptyList()) }
    var seekPositionMs by remember { mutableStateOf(0) }
    val isPlaying = playbackStatus == PlaybackStatus.PLAYING
    var searchQuery by remember { mutableStateOf("") }
    var selectedDestination by remember { mutableStateOf("recordings") }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showLibraryActions by remember { mutableStateOf(false) }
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
    var trimWaveform by remember { mutableStateOf<List<Float>>(emptyList()) }
    var isTrimming by remember { mutableStateOf(false) }
    var replaceTarget by remember { mutableStateOf<Recording?>(null) }
    var replaceStartMs by remember { mutableStateOf(0L) }
    var replaceEndMs by remember { mutableStateOf(0L) }
    var replaceError by remember { mutableStateOf<String?>(null) }
    var isReplacing by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<Recording?>(null) }
    var folders by remember { mutableStateOf(emptyList<String>()) }
    var selectedFolder by remember { mutableStateOf<String?>(null) }
    var folderTarget by remember { mutableStateOf<Recording?>(null) }
    var folderNameText by remember { mutableStateOf("") }
    var showCreateFolder by remember { mutableStateOf(false) }
    var folderRenameTarget by remember { mutableStateOf<String?>(null) }
    var folderDeleteTarget by remember { mutableStateOf<String?>(null) }
    var folderError by remember { mutableStateOf<String?>(null) }
    var renameText by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val repository = remember(context) { RecordingRepository(context) }
    val folderRepository = remember(context) { FolderRepository(context) }
    LaunchedEffect(playingPath) {
        playbackWaveform = emptyList()
        val path = playingPath ?: return@LaunchedEffect
        playbackWaveform = runCatching {
            withContext(Dispatchers.IO) {
                loadOrCreateAudioWaveform(
                    audioFile = File(path),
                    cacheDirectory = File(context.cacheDir, "waveforms")
                )
            }
        }.getOrDefault(emptyList())
    }
    LaunchedEffect(trimTarget?.file?.absolutePath) {
        trimWaveform = emptyList()
        val file = trimTarget?.file ?: return@LaunchedEffect
        trimWaveform = runCatching {
            withContext(Dispatchers.IO) {
                loadOrCreateAudioWaveform(
                    audioFile = file,
                    cacheDirectory = File(context.cacheDir, "waveforms")
                )
            }
        }.getOrDefault(emptyList())
    }
    DisposableEffect(playbackConnection) {
        playbackConnection.connect()
        onDispose { playbackConnection.release() }
    }
    val selectedForSharing = shareableRecordings(recordings.filter { it.file.absolutePath in selectedPaths })
    val visibleRecordings = sortRecordings(
        filterRecordings(
            recordings, searchQuery,
            favoritesOnly = selectedTab == "favorites",
            deletedOnly = selectedTab == "trash"
        ),
        sortOrder
    ).filter { selectedFolder == null || folderRepository.folderFor(it.file) == selectedFolder }

    suspend fun refreshLibrary() {
        recordings = withContext(Dispatchers.IO) {
            repository.list().also { library ->
                pruneAudioWaveformCache(
                    cacheDirectory = File(context.cacheDir, "waveforms"),
                    retainedAudioFiles = library.map { it.file }
                )
            }
        }
        folders = withContext(Dispatchers.IO) { folderRepository.listFolders() }
    }

    val permissions = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result[Manifest.permission.RECORD_AUDIO] == true) startRecording(context)
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        val staging = File(context.cacheDir, "backup-restore-" + java.util.UUID.randomUUID().toString())
                        try {
                            val input = context.contentResolver.openInputStream(uri)
                                ?: error("Unable to open selected backup")
                            val staged = input.use { readVoiceMemoBackup(it, staging) }
                            repository.importBackupRecordings(staged, folderRepository)
                        } finally {
                            staging.deleteRecursively()
                        }
                    }
                }
                if (result.isSuccess) {
                    refreshLibrary()
                    Toast.makeText(
                        context,
                        context.getString(R.string.backup_restored, result.getOrThrow()),
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    Toast.makeText(context, R.string.backup_restore_failed, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            val snapshot = recordings.map { recording ->
                BackupRecording(
                    file = recording.file,
                    isFavorite = recording.isFavorite,
                    isDeleted = recording.isDeleted,
                    folderName = folderRepository.folderFor(recording.file)
                )
            }
            scope.launch {
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        val output = context.contentResolver.openOutputStream(uri)
                            ?: error("Unable to open backup destination")
                        output.use { writeVoiceMemoBackup(snapshot, it) }
                    }
                }
                Toast.makeText(
                    context,
                    if (result.isSuccess) R.string.backup_created else R.string.backup_failed,
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    LaunchedEffect(lastSaved) {
        refreshLibrary()
    }

    LaunchedEffect(playingPath, playbackStatus, isSeeking) {
        while (playingPath != null && playbackStatus == PlaybackStatus.PLAYING && !isSeeking) {
            playbackConnection.refreshPosition()
            delay(250)
        }
    }

    fun togglePlayback(recording: Recording) {
        playbackConnection.play(recording.file.absolutePath, recording.title)
    }

    fun seekPlayback(offsetMs: Long) {
        if (playbackStatus.canSeek()) playbackConnection.skip(offsetMs)
    }

    fun cyclePlaybackSpeed() {
        if (playbackStatus == PlaybackStatus.PLAYING) playbackConnection.cycleSpeed()
    }

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
                    .padding(horizontal = MemoSpacing.xLarge)
            ) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(
                            if (selectedDestination == "search") R.string.search_recordings_subtitle
                            else R.string.your_recordings
                        ),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (selectedDestination == "recordings") {
                            IconButton(
                                onClick = { selectedDestination = "search" },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Search,
                                    contentDescription = stringResource(R.string.navigation_search),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        IconButton(
                            onClick = { showSettingsSheet = true },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Filled.Settings,
                                contentDescription = stringResource(R.string.settings),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (selectedDestination == "search") {
                    RecordingSearchField(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it }
                    )
                    Spacer(Modifier.height(8.dp))
                }
                if (selectedDestination == "recordings") {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    LibraryTab(stringResource(R.string.library_all), selectedTab == "all") {
                        selectedTab = "all"
                        isSelectionMode = false
                        selectedPaths = emptySet()
                    }
                    LibraryTab(stringResource(R.string.library_favorites), selectedTab == "favorites") {
                        selectedTab = "favorites"
                        isSelectionMode = false
                        selectedPaths = emptySet()
                    }
                    LibraryTab(stringResource(R.string.library_trash), selectedTab == "trash") {
                        selectedTab = "trash"
                    }
                }
                if (folders.isNotEmpty() || selectedFolder != null) {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = { selectedFolder = null }) { Text(stringResource(R.string.all_folders)) }
                        folders.forEach { folder -> TextButton(onClick = { selectedFolder = folder }) { Text(if (selectedFolder == folder) "✓ $folder" else folder) } }
                    }
                    if (selectedFolder != null) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = {
                                folderRenameTarget = selectedFolder
                                folderNameText = selectedFolder.orEmpty()
                                folderError = null
                            }) { Text(stringResource(R.string.rename_folder)) }
                            TextButton(onClick = { folderDeleteTarget = selectedFolder }) {
                                Text(stringResource(R.string.delete_folder))
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        IconButton(
                            onClick = { showLibraryActions = true },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = stringResource(R.string.library_actions),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        DropdownMenu(
                            expanded = showLibraryActions,
                            onDismissRequest = { showLibraryActions = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.new_folder)) },
                                onClick = {
                                    showLibraryActions = false
                                    showCreateFolder = true
                                    folderNameText = ""
                                    folderError = null
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.backup_recordings)) },
                                onClick = {
                                    showLibraryActions = false
                                    backupLauncher.launch("Momken-Voice-Memos-backup.zip")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.restore_backup)) },
                                onClick = {
                                    showLibraryActions = false
                                    restoreBackupLauncher.launch(
                                        arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")
                                    )
                                }
                            )
                        }
                    }
                }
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
                        RecordingSortMenu(
                            sortOrder = sortOrder,
                            onSortOrderChange = { sortOrder = it }
                        )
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
                            Modifier.align(Alignment.TopCenter).padding(top = 76.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.size(54.dp))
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
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                stringResource(R.string.empty_recordings_hint),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(MemoSpacing.medium)) {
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
                                    onDuplicate = {
                                        scope.launch {
                                            val result = runCatching {
                                                withContext(Dispatchers.IO) { repository.duplicate(item) }
                                            }
                                            if (result.isSuccess) refreshLibrary()
                                            else Toast.makeText(context, R.string.duplicate_recording_failed, Toast.LENGTH_LONG).show()
                                        }
                                    },
                                    onTrim = {
                                        trimTarget = item
                                        trimStartMs = 0f
                                        trimEndMs = item.durationSeconds * 1_000f
                                        trimOutputTitle = "${item.title} (trimmed)"
                                        trimError = null
                                    },
                                    onFolder = { folderTarget = item; folderError = null },
                                    onRename = {
                                        renameTarget = item
                                        renameText = item.title
                                    },
                                    onTrash = {
                                        scope.launch {
                                            withContext(Dispatchers.IO) { folderRepository.moveAssignment(item.file, repository.moveToTrash(item)) }
                                            refreshLibrary()
                                        }
                                    },
                                    onRestore = {
                                        scope.launch {
                                            withContext(Dispatchers.IO) { folderRepository.moveAssignment(item.file, repository.restore(item)) }
                                            refreshLibrary()
                                        }
                                    },
                                    onDelete = { deleteTarget = item }
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = playingPath != null, enter = fadeIn(tween(220)) + expandVertically(), exit = fadeOut(tween(160)) + shrinkVertically()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp)) {
                        val currentTitle = recordings.firstOrNull {
                            it.file.absolutePath == playingPath
                        }?.title ?: playingPath?.substringAfterLast('/')?.substringBeforeLast('.').orEmpty()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.GraphicEq,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    stringResource(R.string.now_playing, currentTitle),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1
                                )
                                Text(
                                    stringResource(if (isPlaying) R.string.playback_playing else R.string.playback_paused),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        if (playbackStatus == PlaybackStatus.PREPARING) {
                            Text(
                                stringResource(R.string.preparing_playback),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 13.sp
                            )
                        }
                        if (playbackStatus.canSeek() && playbackDurationMs > 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    formatDuration((if (isSeeking) seekPositionMs else playbackPositionMs).toInt() / 1_000),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    formatDuration(playbackDurationMs / 1_000),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            PlaybackTimeline(
                                positionMs = if (isSeeking) seekPositionMs.toLong() else playbackPositionMs.toLong(),
                                durationMs = playbackDurationMs.toLong(),
                                waveformSamples = playbackWaveform,
                                enabled = playbackStatus.canSeek(),
                                onPositionChange = { position ->
                                    isSeeking = true
                                    seekPositionMs = position.toInt()
                                },
                                onSeekFinished = {
                                    if (playbackStatus.canSeek()) {
                                        playbackConnection.seekTo(seekPositionMs.toLong())
                                    }
                                    isSeeking = false
                                }
                            )
                            Text(
                                stringResource(R.string.playback_position),
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelSmall
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = { seekPlayback(-15_000L) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(stringResource(R.string.skip_backward))
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    IconButton(
                                        onClick = {
                                            val path = playingPath
                                            if (path != null) {
                                                val title = recordings.firstOrNull { it.file.absolutePath == path }?.title
                                                    ?: path.substringAfterLast('/').substringBeforeLast('.')
                                                playbackConnection.play(path, title)
                                            }
                                        },
                                        modifier = Modifier.size(56.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                            contentDescription = stringResource(if (isPlaying) R.string.pause_playback else R.string.resume_playback),
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                }
                                if (playbackStatus == PlaybackStatus.PLAYING) {
                                    val speedDescription = stringResource(
                                        R.string.playback_speed_accessibility,
                                        playbackSpeed.toString()
                                    )
                                    TextButton(
                                        onClick = { cyclePlaybackSpeed() },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .semantics { contentDescription = speedDescription }
                                    ) {
                                        Text(stringResource(R.string.playback_speed, playbackSpeed.toString()))
                                    }
                                } else {
                                    Spacer(Modifier.size(48.dp))
                                }
                                TextButton(
                                    onClick = { seekPlayback(15_000L) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(stringResource(R.string.skip_forward))
                                }
                            }
                        }
                    }
                    }
                }
                playbackError?.let {
                    Text(
                        stringResource(R.string.playback_failed),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 13.sp
                    )
                }

                when (recorderStatus) {
                    RecorderStatus.RECORDING, RecorderStatus.PAUSED -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                                    ) {
                                        RecordingStatusIndicator(
                                            isRecording = recorderStatus == RecorderStatus.RECORDING
                                        )
                                        Text(
                                            stringResource(
                                                if (recorderStatus == RecorderStatus.RECORDING) R.string.recording_in_progress
                                                else R.string.recording_paused
                                            ),
                                            color = if (recorderStatus == RecorderStatus.RECORDING) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Filled.GraphicEq,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                val elapsedLabel = formatDuration((recordingElapsed / 1000L).toInt())
                                Text(
                                    text = elapsedLabel,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .semantics {
                                            contentDescription = context.getString(
                                                R.string.recording_elapsed_accessibility,
                                                elapsedLabel
                                            )
                                        },
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Medium
                                )
                                RecordingWaveform(
                                    samples = waveformSamples,
                                    isPaused = recorderStatus == RecorderStatus.PAUSED
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                    RecorderStatus.ERROR -> {
                        Text(
                            recorderError ?: stringResource(R.string.recording_failed),
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                    RecorderStatus.IDLE -> Unit
                }

                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (recorderStatus == RecorderStatus.RECORDING ||
                        recorderStatus == RecorderStatus.PAUSED
                    ) {
                        val pauseActionLabel = stringResource(
                            if (recorderStatus == RecorderStatus.RECORDING) R.string.pause_recording
                            else R.string.resume_recording
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(end = 20.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    if (recorderStatus == RecorderStatus.RECORDING) {
                                        controlRecording(context, RecordingService.ACTION_PAUSE)
                                    } else {
                                        controlRecording(context, RecordingService.ACTION_RESUME)
                                    }
                                },
                                modifier = Modifier.size(54.dp)
                            ) {
                                Icon(
                                    imageVector = if (recorderStatus == RecorderStatus.RECORDING) {
                                        Icons.Filled.Pause
                                    } else {
                                        Icons.Filled.PlayArrow
                                    },
                                    contentDescription = pauseActionLabel,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(25.dp)
                                )
                            }
                            Text(
                                text = pauseActionLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    val isRecordingActive = recorderStatus == RecorderStatus.RECORDING || recorderStatus == RecorderStatus.PAUSED
                    val recordButtonColor by animateColorAsState(
                        targetValue = if (isRecordingActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
                        animationSpec = tween(240),
                        label = "record-button-color"
                    )
                    val recordButtonSize by animateDpAsState(
                        targetValue = if (isRecordingActive) 82.dp else 78.dp,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
                        label = "record-button-size"
                    )
                    val recordActionLabel = stringResource(
                        if (isRecordingActive) R.string.stop_recording else R.string.start_recording
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(
                            Modifier.minimumInteractiveComponentSize()
                                .size(recordButtonSize)
                                .background(recordButtonColor, CircleShape)
                                .semantics { contentDescription = recordActionLabel }
                                .clickable(onClickLabel = recordActionLabel, role = Role.Button) {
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
                                    MaterialTheme.colorScheme.surface,
                                    RoundedCornerShape(
                                        if (recorderStatus == RecorderStatus.RECORDING ||
                                            recorderStatus == RecorderStatus.PAUSED
                                        ) 5.dp else 50.dp
                                    )
                                )
                            )
                        }
                        if (isRecordingActive) {
                            Text(
                                text = recordActionLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (recorderStatus == RecorderStatus.IDLE) {
                    Text(
                        text = stringResource(R.string.recording_idle_hint),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                PrimaryNavigationBar(selectedDestination = selectedDestination) { destination ->
                    selectedDestination = destination
                    if (destination == "recordings") searchQuery = ""
                }
            }
        }
        }

        if (showSettingsSheet) {
            SettingsSheet(
                themeMode = themeMode,
                onThemeModeChange = onThemeModeChange,
                appLanguage = appLanguage,
                onAppLanguageChange = onAppLanguageChange,
                onCreateBackup = {
                    showSettingsSheet = false
                    backupLauncher.launch("Momken-Voice-Memos-backup.zip")
                },
                onRestoreBackup = {
                    showSettingsSheet = false
                    restoreBackupLauncher.launch(
                        arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")
                    )
                },
                onDismiss = { showSettingsSheet = false }
            )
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
                                withContext(Dispatchers.IO) {
                                    repository.permanentlyDelete(target)
                                    folderRepository.assign(target.file, null)
                                }
                                refreshLibrary()
                            }
                        }
                    }) { Text(stringResource(R.string.delete_permanently), color = MaterialTheme.colorScheme.primary) }
                },
                dismissButton = {
                    TextButton(onClick = { deleteTarget = null }) { Text(stringResource(R.string.cancel)) }
                }
            )
        }
        if (trimTarget != null) {
            val target = trimTarget
            val durationMs = (target?.durationSeconds ?: 0) * 1_000f
            ModalBottomSheet(
                onDismissRequest = { if (!isTrimming) trimTarget = null }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = MemoSpacing.xLarge)
                        .padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.trim_recording),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        target?.let {
                            Text(
                                text = it.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                    OutlinedTextField(
                        value = trimOutputTitle,
                        onValueChange = { trimOutputTitle = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text(stringResource(R.string.trim_copy_name)) }
                    )
                    TrimWaveformPreview(
                        samples = trimWaveform,
                        startFraction = trimSelectionFractions(trimStartMs, trimEndMs, durationMs).first,
                        endFraction = trimSelectionFractions(trimStartMs, trimEndMs, durationMs).second
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                stringResource(R.string.trim_start, formatDuration((trimStartMs / 1_000f).toInt())),
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.labelLarge
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(
                                    onClick = { trimStartMs = (trimStartMs - 500f).coerceAtLeast(0f) },
                                    enabled = trimStartMs > 0f
                                ) { Text("−0.5s") }
                                TextButton(
                                    onClick = { trimStartMs = (trimStartMs + 500f).coerceAtMost(trimEndMs - 1_000f) },
                                    enabled = trimStartMs < trimEndMs - 1_000f
                                ) { Text("+0.5s") }
                            }
                        }
                        Slider(
                            value = trimStartMs,
                            onValueChange = { trimStartMs = it.coerceAtMost(trimEndMs - 1_000f).coerceAtLeast(0f) },
                            valueRange = 0f..(durationMs - 2_000f).coerceAtLeast(0f)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                stringResource(R.string.trim_end, formatDuration((trimEndMs / 1_000f).toInt())),
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.labelLarge
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(
                                    onClick = { trimEndMs = (trimEndMs - 500f).coerceAtLeast(trimStartMs + 1_000f) },
                                    enabled = trimEndMs > trimStartMs + 1_000f
                                ) { Text("−0.5s") }
                                TextButton(
                                    onClick = { trimEndMs = (trimEndMs + 500f).coerceAtMost(durationMs) },
                                    enabled = trimEndMs < durationMs
                                ) { Text("+0.5s") }
                            }
                        }
                        Slider(
                            value = trimEndMs.coerceIn(1_000f, durationMs.coerceAtLeast(1_000f)),
                            onValueChange = { trimEndMs = it.coerceAtLeast(trimStartMs + 1_000f) },
                            valueRange = (trimStartMs + 1_000f).coerceAtMost(durationMs)..durationMs.coerceAtLeast(trimStartMs + 1_000f)
                        )
                    }
                    trimError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            enabled = !isTrimming,
                            onClick = { trimTarget = null },
                            modifier = Modifier.weight(1f)
                        ) { Text(stringResource(R.string.cancel)) }
                        Button(
                            enabled = !isTrimming && target != null,
                            onClick = {
                                val recording = target ?: return@Button
                                replaceTarget = recording
                                replaceStartMs = trimStartMs.toLong()
                                replaceEndMs = trimEndMs.toLong()
                                replaceError = null
                                trimTarget = null
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text(stringResource(R.string.replace_original)) }
                    }
                    Button(
                        enabled = !isTrimming && target != null,
                        onClick = {
                            val recording = target ?: return@Button
                            val startMs = trimStartMs.toLong()
                            val endMs = trimEndMs.toLong()
                            scope.launch {
                                isTrimming = true
                                trimError = null
                                runCatching {
                                    withContext(Dispatchers.IO) {
                                        repository.trimRecordingCopy(recording, startMs, endMs, trimOutputTitle)
                                    }
                                }.onSuccess {
                                    refreshLibrary()
                                    trimTarget = null
                                }.onFailure {
                                    trimError = context.getString(R.string.trim_failed)
                                }
                                isTrimming = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        Text(stringResource(if (isTrimming) R.string.trimming else R.string.trim_save_copy))
                    }
                }
            }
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
                            Text(it, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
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
        if (showCreateFolder) {
            AlertDialog(
                onDismissRequest = { showCreateFolder = false },
                title = { Text(stringResource(R.string.new_folder)) },
                text = {
                    Column {
                        OutlinedTextField(value = folderNameText, onValueChange = { folderNameText = it; folderError = null }, singleLine = true, label = { Text(stringResource(R.string.folder_name)) })
                        folderError?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        runCatching { folderRepository.createFolder(folderNameText) }
                            .onSuccess { created ->
                                folders = folderRepository.listFolders()
                                selectedFolder = created
                                showCreateFolder = false
                            }
                            .onFailure { folderError = context.getString(R.string.folder_create_failed) }
                    }) { Text(stringResource(R.string.save)) }
                },
                dismissButton = { TextButton(onClick = { showCreateFolder = false }) { Text(stringResource(R.string.cancel)) } }
            )
        }
        folderRenameTarget?.let { oldName ->
            AlertDialog(
                onDismissRequest = { folderRenameTarget = null },
                title = { Text(stringResource(R.string.rename_folder)) },
                text = {
                    Column {
                        OutlinedTextField(value = folderNameText, onValueChange = { folderNameText = it; folderError = null }, singleLine = true, label = { Text(stringResource(R.string.folder_name)) })
                        folderError?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        runCatching { folderRepository.renameFolder(oldName, folderNameText) }
                            .onSuccess { renamed ->
                                folders = folderRepository.listFolders()
                                if (selectedFolder == oldName) selectedFolder = renamed
                                folderRenameTarget = null
                            }
                            .onFailure { folderError = context.getString(R.string.folder_rename_failed) }
                    }) { Text(stringResource(R.string.save)) }
                },
                dismissButton = { TextButton(onClick = { folderRenameTarget = null }) { Text(stringResource(R.string.cancel)) } }
            )
        }
        folderDeleteTarget?.let { folder ->
            AlertDialog(
                onDismissRequest = { folderDeleteTarget = null },
                title = { Text(stringResource(R.string.delete_folder)) },
                text = { Text(stringResource(R.string.delete_folder_message, folder)) },
                confirmButton = {
                    TextButton(onClick = {
                        runCatching { folderRepository.deleteFolder(folder) }
                            .onSuccess {
                                folders = folderRepository.listFolders()
                                if (selectedFolder == folder) selectedFolder = null
                                folderDeleteTarget = null
                            }
                    }) { Text(stringResource(R.string.delete_folder)) }
                },
                dismissButton = { TextButton(onClick = { folderDeleteTarget = null }) { Text(stringResource(R.string.cancel)) } }
            )
        }
        folderTarget?.let { target ->
            AlertDialog(
                onDismissRequest = { folderTarget = null },
                title = { Text(stringResource(R.string.move_to_folder)) },
                text = {
                    Column {
                        TextButton(onClick = { folderRepository.assign(target.file, null); folderTarget = null }) { Text(stringResource(R.string.no_folder)) }
                        folders.forEach { folder ->
                            TextButton(onClick = {
                                runCatching { folderRepository.assign(target.file, folder) }
                                    .onSuccess { folderTarget = null }
                                    .onFailure { folderError = context.getString(R.string.folder_assign_failed) }
                            }) { Text(folder) }
                        }
                        folderError?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
                        if (folders.isEmpty()) Text(stringResource(R.string.create_folder_first))
                    }
                },
                confirmButton = { TextButton(onClick = { folderTarget = null }) { Text(stringResource(R.string.done)) } }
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
                                withContext(Dispatchers.IO) { folderRepository.moveAssignment(target.file, repository.rename(target, renameText)) }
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
    if (showWhatsNew) {
        ModalBottomSheet(
            onDismissRequest = dismissWhatsNew,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            WhatsNewSheetContent(onContinue = dismissWhatsNew)
        }
    }
}

internal fun trimSelectionFractions(
    startMs: Float,
    endMs: Float,
    durationMs: Float
): Pair<Float, Float> {
    val safeDuration = durationMs.coerceAtLeast(1f)
    val start = startMs.coerceIn(0f, safeDuration)
    val end = endMs.coerceIn(start, safeDuration)
    return (start / safeDuration) to (end / safeDuration)
}

@Composable
internal fun TrimWaveformPreview(
    samples: List<Float>,
    startFraction: Float,
    endFraction: Float
) {
    val selectedColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)
    val selectionBackground = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(104.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
    ) {
        val start = startFraction.coerceIn(0f, 1f) * size.width
        val end = endFraction.coerceIn(startFraction.coerceIn(0f, 1f), 1f) * size.width
        drawRect(selectionBackground, topLeft = Offset(start, 0f), size = androidx.compose.ui.geometry.Size((end - start).coerceAtLeast(0f), size.height))
        val count = samples.size.coerceAtLeast(1)
        val slot = size.width / count
        val stroke = (slot * 0.56f).coerceIn(1.dp.toPx(), 4.dp.toPx())
        val center = size.height / 2f
        samples.forEachIndexed { index, amplitude ->
            val x = slot * index + slot / 2f
            val height = (size.height * 0.78f * amplitude.coerceIn(0.035f, 1f)).coerceAtLeast(2.dp.toPx())
            drawRoundRect(
                color = if (x in start..end) selectedColor else inactiveColor,
                topLeft = Offset(x - stroke / 2f, center - height / 2f),
                size = androidx.compose.ui.geometry.Size(stroke, height),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(stroke / 2f)
            )
        }
        listOf(start, end).forEach { x ->
            drawRoundRect(
                color = selectedColor,
                topLeft = Offset(x - 2.dp.toPx(), 0f),
                size = androidx.compose.ui.geometry.Size(4.dp.toPx(), size.height),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx())
            )
        }
    }
}

internal fun playbackProgressFraction(positionMs: Long, durationMs: Long): Float {
    if (durationMs <= 0L) return 0f
    return (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
}

@Composable
internal fun PlaybackTimeline(
    positionMs: Long,
    durationMs: Long,
    waveformSamples: List<Float>,
    enabled: Boolean,
    onPositionChange: (Long) -> Unit,
    onSeekFinished: () -> Unit
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val progressColor = MaterialTheme.colorScheme.primary
    val thumbCenterColor = MaterialTheme.colorScheme.surface
    val tickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.48f)
    val waveformInactive = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.34f)
    val safeDuration = durationMs.coerceAtLeast(1L)
    val progress = playbackProgressFraction(positionMs, safeDuration)
    val timelineDescription = stringResource(
        R.string.playback_timeline_accessibility,
        formatDuration((positionMs.coerceIn(0L, safeDuration) / 1_000L).toInt()),
        formatDuration((safeDuration / 1_000L).toInt())
    )

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .semantics {
                contentDescription = timelineDescription
                progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f)
                setProgress { requested ->
                    if (enabled) {
                        onPositionChange((requested.coerceIn(0f, 1f) * safeDuration).toLong())
                        onSeekFinished()
                        true
                    } else {
                        false
                    }
                }
            }
            .pointerInput(safeDuration, enabled) {
                if (enabled) {
                    detectTapGestures { offset ->
                        onPositionChange(timelinePositionMs(offset.x, size.width.toFloat(), safeDuration))
                        onSeekFinished()
                    }
                }
            }
            .pointerInput(safeDuration, enabled) {
                if (enabled) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            onPositionChange(timelinePositionMs(offset.x, size.width.toFloat(), safeDuration))
                        },
                        onDragEnd = onSeekFinished,
                        onDragCancel = onSeekFinished,
                        onHorizontalDrag = { change, _ ->
                            onPositionChange(timelinePositionMs(change.position.x, size.width.toFloat(), safeDuration))
                        }
                    )
                }
            }
    ) {
        val centerY = size.height / 2f
        val left = 4.dp.toPx()
        val right = size.width - left
        val trackWidth = (right - left).coerceAtLeast(1f)
        val playedX = left + trackWidth * progress
        val trackHeight = 4.dp.toPx()

        if (waveformSamples.isNotEmpty()) {
            val slotWidth = trackWidth / waveformSamples.size
            val barWidth = (slotWidth * 0.66f).coerceAtLeast(1.dp.toPx())
            waveformSamples.forEachIndexed { index, amplitude ->
                val barHeight = (size.height * amplitude.coerceIn(0.035f, 1f)).coerceAtLeast(2.dp.toPx())
                val x = left + slotWidth * index + slotWidth / 2f
                drawRoundRect(
                    color = if (x <= playedX) progressColor else waveformInactive,
                    topLeft = Offset(x - barWidth / 2f, centerY - barHeight / 2f),
                    size = androidx.compose.ui.geometry.Size(barWidth, barHeight),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth / 2f)
                )
            }
        } else {
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(left, centerY - trackHeight / 2f),
                size = androidx.compose.ui.geometry.Size(trackWidth, trackHeight),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(trackHeight / 2f)
            )
            for (tick in 0..20) {
                val x = left + trackWidth * tick / 20f
                val tickHeight = if (tick % 5 == 0) 9.dp.toPx() else 4.dp.toPx()
                drawLine(
                    color = tickColor,
                    start = Offset(x, centerY - tickHeight / 2f),
                    end = Offset(x, centerY + tickHeight / 2f),
                    strokeWidth = 1.dp.toPx()
                )
            }
        }
        drawCircle(
            color = progressColor,
            radius = 7.dp.toPx(),
            center = Offset(playedX.coerceIn(left, right), centerY)
        )
        drawCircle(
            color = thumbCenterColor,
            radius = 3.dp.toPx(),
            center = Offset(playedX.coerceIn(left, right), centerY)
        )
    }
}

@Composable
internal fun LibraryOverviewCard(
    recordingCount: Int,
    totalDuration: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        stringResource(R.string.library_overview_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        stringResource(R.string.library_overview_count, recordingCount),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        stringResource(R.string.library_overview_duration),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        totalDuration,
                        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
internal fun RecordingSortMenu(
    sortOrder: RecordingSortOrder,
    onSortOrderChange: (RecordingSortOrder) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = stringResource(
        when (sortOrder) {
            RecordingSortOrder.NEWEST -> R.string.sort_newest
            RecordingSortOrder.OLDEST -> R.string.sort_oldest
            RecordingSortOrder.NAME_ASC -> R.string.sort_name
            RecordingSortOrder.DURATION_DESC -> R.string.sort_duration
        }
    )
    Box {
        TextButton(
            onClick = { expanded = true },
            modifier = Modifier.minimumInteractiveComponentSize()
        ) {
            Text(selectedLabel, color = MaterialTheme.colorScheme.primary)
            Icon(
                imageVector = Icons.Filled.ArrowDropDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            RecordingSortOrder.values().forEach { option ->
                val label = when (option) {
                    RecordingSortOrder.NEWEST -> R.string.sort_newest
                    RecordingSortOrder.OLDEST -> R.string.sort_oldest
                    RecordingSortOrder.NAME_ASC -> R.string.sort_name
                    RecordingSortOrder.DURATION_DESC -> R.string.sort_duration
                }
                DropdownMenuItem(
                    text = { Text(stringResource(label)) },
                    onClick = {
                        onSortOrderChange(option)
                        expanded = false
                    },
                    leadingIcon = {
                        if (option == sortOrder) {
                            Icon(Icons.Filled.Check, contentDescription = null)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun LibraryTab(label: String, selected: Boolean, onClick: () -> Unit) {
    val foreground by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "tab-foreground"
    )
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = label,
            color = foreground,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(
                    if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    RoundedCornerShape(2.dp)
                )
        )
    }
}

@Composable
private fun RecordingStatusIndicator(isRecording: Boolean) {
    val color = if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
    if (isRecording) {
        val transition = rememberInfiniteTransition(label = "recording-status-pulse")
        val pulse by transition.animateFloat(
            initialValue = 1f,
            targetValue = 0.42f,
            animationSpec = infiniteRepeatable(
                animation = tween(900),
                repeatMode = RepeatMode.Reverse
            ),
            label = "recording-status-alpha"
        )
        Box(
            modifier = Modifier
                .size(9.dp)
                .graphicsLayer { alpha = pulse }
                .background(color, CircleShape)
        )
    } else {
        Box(Modifier.size(9.dp).background(color, CircleShape))
    }
}

@Composable
private fun RecordingWaveform(samples: List<Float>, isPaused: Boolean) {
    val waveformBackground = MaterialTheme.colorScheme.surface
    val waveformColor = MaterialTheme.colorScheme.primary
    val latestSampleColor = if (isPaused) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.tertiary
    val waveformDescription = stringResource(R.string.recording_waveform_description)
    Canvas(
        modifier = Modifier.fillMaxWidth().height(68.dp)
            .background(waveformBackground, RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .semantics { contentDescription = waveformDescription }
    ) {
        val centerY = size.height / 2f
        val count = samples.size.coerceAtLeast(1)
        val slotWidth = size.width / count
        val stroke = (slotWidth * 0.52f).coerceIn(2.dp.toPx(), 5.dp.toPx())
        drawLine(waveformColor.copy(alpha = 0.18f), Offset(0f, centerY), Offset(size.width, centerY), 1.dp.toPx())
        samples.forEachIndexed { index, amplitude ->
            val barHeight = (size.height * amplitude.coerceIn(0.04f, 1f)).coerceAtLeast(3.dp.toPx())
            val x = slotWidth * index + slotWidth / 2f
            drawRoundRect(
                color = if (index == samples.lastIndex) latestSampleColor else waveformColor,
                topLeft = Offset(x - stroke / 2f, centerY - barHeight / 2f),
                size = androidx.compose.ui.geometry.Size(stroke, barHeight),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(stroke / 2f)
            )
        }
        if (samples.isEmpty()) drawLine(waveformColor.copy(alpha = 0.32f), Offset(0f, centerY), Offset(size.width, centerY), 2.dp.toPx())
    }
}

internal enum class RecordingRowIconState { SELECTED, SELECTABLE, PAUSE, PLAY }

internal enum class RecordingRowAction { PLAY, SELECT, DESELECT, DISABLED }

internal enum class RecordingRowPlaybackAction { PLAY, PAUSE, RESUME }

internal fun recordingRowPlaybackAction(isSelected: Boolean, isPlaying: Boolean): RecordingRowPlaybackAction = when {
    isSelected && isPlaying -> RecordingRowPlaybackAction.PAUSE
    isSelected -> RecordingRowPlaybackAction.RESUME
    else -> RecordingRowPlaybackAction.PLAY
}

internal fun recordingRowShowsManagementActions(isDeleted: Boolean, isSelectionMode: Boolean): Boolean =
    isDeleted || !isSelectionMode

internal fun recordingRowUsesPlaybackEmphasis(
    isSelected: Boolean,
    isSelectionMode: Boolean,
    isDeleted: Boolean
): Boolean = isSelected && !isSelectionMode && !isDeleted

internal fun recordingRowAction(isDeleted: Boolean, isSelectionMode: Boolean, isBatchSelected: Boolean): RecordingRowAction = when {
    isDeleted -> RecordingRowAction.DISABLED
    isSelectionMode && isBatchSelected -> RecordingRowAction.DESELECT
    isSelectionMode -> RecordingRowAction.SELECT
    else -> RecordingRowAction.PLAY
}

internal fun recordingRowIconState(
    isSelectionMode: Boolean,
    isDeleted: Boolean,
    isBatchSelected: Boolean,
    isSelected: Boolean,
    isPlaying: Boolean
): RecordingRowIconState = when {
    isSelectionMode && !isDeleted && isBatchSelected -> RecordingRowIconState.SELECTED
    isSelectionMode && !isDeleted -> RecordingRowIconState.SELECTABLE
    isSelected && isPlaying -> RecordingRowIconState.PAUSE
    else -> RecordingRowIconState.PLAY
}

@Composable
private fun RecordingRowLeadingIcon(state: RecordingRowIconState, playbackEmphasized: Boolean) {
    val image = when (state) {
        RecordingRowIconState.SELECTED -> Icons.Filled.Check
        RecordingRowIconState.SELECTABLE -> Icons.Filled.RadioButtonUnchecked
        RecordingRowIconState.PAUSE -> Icons.Filled.Pause
        RecordingRowIconState.PLAY -> Icons.Filled.PlayArrow
    }
    Icon(
        imageVector = image,
        contentDescription = null,
        tint = if (playbackEmphasized) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(22.dp)
    )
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
    onDuplicate: () -> Unit,
    onTrim: () -> Unit,
    onRename: () -> Unit,
    onFolder: () -> Unit,
    onTrash: () -> Unit,
    onRestore: () -> Unit,
    onDelete: () -> Unit
) {
    val rowAction = recordingRowAction(recording.isDeleted, isSelectionMode, isBatchSelected)
    val rowActionLabel = stringResource(
        when (rowAction) {
            RecordingRowAction.PLAY -> when (recordingRowPlaybackAction(isSelected, isPlaying)) {
                RecordingRowPlaybackAction.PLAY -> R.string.play_recording
                RecordingRowPlaybackAction.PAUSE -> R.string.pause_playback
                RecordingRowPlaybackAction.RESUME -> R.string.resume_playback
            }
            RecordingRowAction.SELECT -> R.string.select_recording
            RecordingRowAction.DESELECT -> R.string.deselect_recording
            RecordingRowAction.DISABLED -> R.string.play_recording
        }
    )
    val playbackEmphasized = recordingRowUsesPlaybackEmphasis(
        isSelected = isSelected,
        isSelectionMode = isSelectionMode,
        isDeleted = recording.isDeleted
    )
    val rowContainerColor by animateColorAsState(
        targetValue = when {
            isSelectionMode && !recording.isDeleted && isBatchSelected ->
                MaterialTheme.colorScheme.secondaryContainer
            playbackEmphasized -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
            else -> MaterialTheme.colorScheme.surface
        },
        label = "recording-row-container"
    )
    Surface(
        shape = RoundedCornerShape(0.dp),
        color = rowContainerColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(horizontal = 4.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        enabled = rowAction != RecordingRowAction.DISABLED,
                        onClickLabel = rowActionLabel,
                        role = Role.Button,
                        onClick = onPlay
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(46.dp).background(
                        if (playbackEmphasized) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.secondaryContainer,
                        RoundedCornerShape(15.dp)
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    RecordingRowLeadingIcon(
                        state = recordingRowIconState(
                            isSelectionMode = isSelectionMode,
                            isDeleted = recording.isDeleted,
                            isBatchSelected = isBatchSelected,
                            isSelected = isSelected,
                            isPlaying = isPlaying
                        ),
                        playbackEmphasized = playbackEmphasized
                    )
                }
                Column(Modifier.weight(1f).padding(start = 13.dp), verticalArrangement = Arrangement.Center) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            recording.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (recording.isFavorite && !recording.isDeleted) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        recording.createdAt,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1
                    )
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.Center) {
                    Text(
                        recording.durationLabel,
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        stringResource(R.string.audio_format_m4a),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
            if (recordingRowShowsManagementActions(recording.isDeleted, isSelectionMode)) {
                var actionsExpanded by remember(recording.file.absolutePath) { mutableStateOf(false) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        IconButton(
                            onClick = { actionsExpanded = true },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = stringResource(R.string.recording_actions),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        DropdownMenu(
                            expanded = actionsExpanded,
                            onDismissRequest = { actionsExpanded = false }
                        ) {
                            if (recording.isDeleted) {
                                DropdownMenuItem(text = { Text(stringResource(R.string.restore)) }, onClick = { actionsExpanded = false; onRestore() })
                                DropdownMenuItem(text = { Text(stringResource(R.string.delete_permanently)) }, onClick = { actionsExpanded = false; onDelete() })
                            } else {
                                DropdownMenuItem(text = { Text(stringResource(if (recording.isFavorite) R.string.remove_favorite else R.string.add_favorite)) }, onClick = { actionsExpanded = false; onFavorite() })
                                DropdownMenuItem(text = { Text(stringResource(R.string.share_recording)) }, onClick = { actionsExpanded = false; onShare() })
                                DropdownMenuItem(text = { Text(stringResource(R.string.duplicate_recording)) }, onClick = { actionsExpanded = false; onDuplicate() })
                                if (recording.durationSeconds >= 2) {
                                    DropdownMenuItem(text = { Text(stringResource(R.string.trim_recording)) }, onClick = { actionsExpanded = false; onTrim() })
                                }
                                DropdownMenuItem(text = { Text(stringResource(R.string.move_to_folder)) }, onClick = { actionsExpanded = false; onFolder() })
                                DropdownMenuItem(text = { Text(stringResource(R.string.rename)) }, onClick = { actionsExpanded = false; onRename() })
                                DropdownMenuItem(text = { Text(stringResource(R.string.move_to_trash)) }, onClick = { actionsExpanded = false; onTrash() })
                            }
                        }
                    }
                }
            }
            if (!recording.isDeleted) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .height(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                )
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


@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsSheet(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    appLanguage: String,
    onAppLanguageChange: (String) -> Unit,
    onCreateBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MemoSpacing.xLarge)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.settings),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.settings_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_language),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.settings_language_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    listOf(
                        "ar" to R.string.language_arabic,
                        "en" to R.string.language_english
                    ).forEach { (languageTag, labelResource) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable { onAppLanguageChange(languageTag) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = appLanguage == languageTag,
                                onClick = { onAppLanguageChange(languageTag) }
                            )
                            Text(
                                text = stringResource(labelResource),
                                modifier = Modifier.padding(start = 12.dp),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_appearance),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    ThemeMode.values().forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable { onThemeModeChange(mode) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = themeMode == mode,
                                onClick = { onThemeModeChange(mode) }
                            )
                            Text(
                                text = stringResource(mode.labelResource),
                                modifier = Modifier.padding(start = 12.dp),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_backup),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.settings_backup_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = onCreateBackup,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.backup_recordings))
                        }
                        TextButton(
                            onClick = onRestoreBackup,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.restore_backup))
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
internal fun PrimaryNavigationBar(
    selectedDestination: String,
    onDestinationSelected: (String) -> Unit
) {
    NavigationBar(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
        windowInsets = NavigationBarDefaults.windowInsets
    ) {
        NavigationBarItem(
            selected = selectedDestination == "recordings",
            onClick = { onDestinationSelected("recordings") },
            icon = { Icon(Icons.Filled.LibraryMusic, contentDescription = null) },
            label = { Text(stringResource(R.string.navigation_recordings)) },
            alwaysShowLabel = true
        )
        NavigationBarItem(
            selected = selectedDestination == "search",
            onClick = { onDestinationSelected("search") },
            icon = { Icon(Icons.Filled.Search, contentDescription = null) },
            label = { Text(stringResource(R.string.navigation_search)) },
            alwaysShowLabel = true
        )
    }
}


@Composable
internal fun RecordingSearchField(
    query: String,
    onQueryChange: (String) -> Unit
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        label = { Text(stringResource(R.string.search_recordings)) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.clear_search)
                    )
                }
            }
        }
    )
}


internal fun shouldShowWhatsNew(currentVersionCode: Int, lastSeenVersionCode: Int): Boolean =
    currentVersionCode > lastSeenVersionCode

@Composable
internal fun WhatsNewSheetContent(onContinue: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Mic,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.whats_new_title),
            fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.whats_new_subtitle),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 14.sp
        )
        Spacer(Modifier.height(24.dp))
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            WhatsNewFeature(
                icon = Icons.Filled.GraphicEq,
                title = stringResource(R.string.whats_new_waveform_title),
                description = stringResource(R.string.whats_new_waveform_description)
            )
            WhatsNewFeature(
                icon = Icons.Filled.FolderOpen,
                title = stringResource(R.string.whats_new_library_title),
                description = stringResource(R.string.whats_new_library_description)
            )
            WhatsNewFeature(
                icon = Icons.Filled.Search,
                title = stringResource(R.string.whats_new_search_title),
                description = stringResource(R.string.whats_new_search_description)
            )
        }
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = onContinue,
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            Text(stringResource(R.string.whats_new_continue))
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun WhatsNewFeature(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
        }
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(3.dp))
            Text(description, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
