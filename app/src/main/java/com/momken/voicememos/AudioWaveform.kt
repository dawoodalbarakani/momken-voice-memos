package com.momken.voicememos

import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.nio.ByteOrder
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.ensureActive

internal data class WaveformCacheEntry(val fileName: String, val lastModified: Long)

internal fun waveformCacheNamesToEvict(
    entries: List<WaveformCacheEntry>,
    retainedFileNames: Set<String>,
    maxEntries: Int
): Set<String> {
    require(maxEntries >= 0)
    val retained = entries.filter { it.fileName in retainedFileNames }
        .sortedWith(compareBy<WaveformCacheEntry> { it.lastModified }.thenBy { it.fileName })
    val excessCount = (retained.size - maxEntries).coerceAtLeast(0)
    return entries.filter { it.fileName !in retainedFileNames }.map { it.fileName }.toSet() +
        retained.take(excessCount).map { it.fileName }
}

/** Removes orphaned envelopes after recordings are renamed, trashed, restored, or deleted. */
internal fun pruneAudioWaveformCache(
    cacheDirectory: File,
    retainedAudioFiles: List<File>,
    maxEntries: Int = MAX_WAVEFORM_CACHE_ENTRIES
) {
    if (!cacheDirectory.isDirectory) return
    val retainedNames = retainedAudioFiles.mapNotNull { file ->
        runCatching { waveformCacheFileName(file.canonicalPath) }.getOrNull()
    }.toSet()
    val cacheFiles = cacheDirectory.listFiles().orEmpty()
    val waveformFiles = cacheFiles.filter { it.isFile && it.extension == "wave" }
    val entries = waveformFiles.map { WaveformCacheEntry(it.name, it.lastModified()) }
    val evicted = waveformCacheNamesToEvict(entries, retainedNames, maxEntries)
    waveformFiles.filter { it.name in evicted }.forEach { it.delete() }
    val staleTemporaryFiles = cacheFiles.filter {
        it.isFile && it.name.endsWith(".wave.tmp") &&
            System.currentTimeMillis() - it.lastModified() > STALE_WAVEFORM_TEMP_AGE_MS
    }
    staleTemporaryFiles.forEach { it.delete() }
}

internal data class WaveformCacheIdentity(
    val canonicalPath: String,
    val fileLength: Long,
    val lastModified: Long,
    val bucketCount: Int
) {
    fun matches(path: String, length: Long, modified: Long, buckets: Int): Boolean =
        canonicalPath == path && fileLength == length &&
            lastModified == modified && bucketCount == buckets
}

internal fun waveformBucketIndex(frameIndex: Long, totalFrames: Long, bucketCount: Int): Int {
    require(totalFrames > 0L)
    require(bucketCount > 0)
    return ((frameIndex.coerceAtLeast(0L) * bucketCount) / totalFrames)
        .toInt()
        .coerceIn(0, bucketCount - 1)
}

internal fun waveformEstimatedFrameCount(durationUs: Long, sampleRate: Int): Long {
    require(sampleRate > 0)
    return (durationUs.coerceAtLeast(1L) * sampleRate / 1_000_000L).coerceAtLeast(1L)
}

internal fun normalizeWaveformPeak(peak: Float): Float {
    if (!peak.isFinite()) return 0.035f
    return kotlin.math.sqrt(peak.coerceIn(0f, 1f)).coerceIn(0.035f, 1f)
}

/**
 * Reuses an envelope only when the canonical audio path, file size, modification time,
 * and requested resolution still match. Cache writes are committed by rename so a
 * process interruption cannot leave a partially written cache that looks valid.
 */
internal suspend fun loadOrCreateAudioWaveform(
    audioFile: File,
    cacheDirectory: File,
    bucketCount: Int = 180
): List<Float> {
    require(audioFile.isFile && audioFile.canRead()) { "Audio file is not readable" }
    require(bucketCount in 32..512) { "Waveform bucket count must be between 32 and 512" }

    val identity = WaveformCacheIdentity(
        canonicalPath = audioFile.canonicalPath,
        fileLength = audioFile.length(),
        lastModified = audioFile.lastModified(),
        bucketCount = bucketCount
    )
    if (!cacheDirectory.exists()) cacheDirectory.mkdirs()
    val cacheFile = File(cacheDirectory, waveformCacheFileName(identity.canonicalPath))
    readWaveformCache(cacheFile, identity)?.let { return it }

    val samples = extractAudioWaveform(audioFile, bucketCount)
    // Do not persist an envelope if the source changed while it was being decoded.
    if (identity.matches(
            audioFile.canonicalPath, audioFile.length(), audioFile.lastModified(), bucketCount
        )
    ) {
        writeWaveformCache(cacheFile, identity, samples)
    }
    return samples
}

internal fun waveformCacheFileName(canonicalPath: String): String {
    val digest = MessageDigest.getInstance("SHA-256")
        .digest(canonicalPath.toByteArray(Charsets.UTF_8))
    return digest.joinToString(separator = "") { byte -> "%02x".format(byte) } + ".wave"
}

private fun readWaveformCache(file: File, identity: WaveformCacheIdentity): List<Float>? =
    runCatching {
        DataInputStream(BufferedInputStream(FileInputStream(file))).use { input ->
            if (input.readInt() != WAVEFORM_CACHE_MAGIC) return null
            if (input.readInt() != WAVEFORM_CACHE_VERSION) return null
            val cachedIdentity = WaveformCacheIdentity(
                canonicalPath = input.readUTF(),
                fileLength = input.readLong(),
                lastModified = input.readLong(),
                bucketCount = input.readInt()
            )
            if (!cachedIdentity.matches(
                    identity.canonicalPath, identity.fileLength,
                    identity.lastModified, identity.bucketCount
                )
            ) return null
            val count = input.readInt()
            if (count != identity.bucketCount) return null
            List(count) {
                input.readFloat().also { value ->
                    if (!value.isFinite() || value !in 0f..1f) error("Invalid waveform cache value")
                }
            }.takeIf { input.read() == -1 }
        }
    }.getOrNull()

internal fun replaceWaveformCacheFile(temporary: File, destination: File): Boolean {
    val atomicMove = runCatching {
        Files.move(
            temporary.toPath(),
            destination.toPath(),
            StandardCopyOption.ATOMIC_MOVE,
            StandardCopyOption.REPLACE_EXISTING
        )
    }
    if (atomicMove.isSuccess) return true

    // Some file systems do not support atomic moves; retain replace semantics as a fallback.
    return runCatching {
        Files.move(temporary.toPath(), destination.toPath(), StandardCopyOption.REPLACE_EXISTING)
    }.isSuccess
}

private fun writeWaveformCache(file: File, identity: WaveformCacheIdentity, samples: List<Float>) {
    if (samples.size != identity.bucketCount || samples.any { !it.isFinite() || it !in 0f..1f }) return
    var temporary: File? = null
    try {
        temporary = File.createTempFile("${file.nameWithoutExtension}-", ".wave.tmp", file.parentFile)
        DataOutputStream(BufferedOutputStream(FileOutputStream(temporary))).use { output ->
            output.writeInt(WAVEFORM_CACHE_MAGIC)
            output.writeInt(WAVEFORM_CACHE_VERSION)
            output.writeUTF(identity.canonicalPath)
            output.writeLong(identity.fileLength)
            output.writeLong(identity.lastModified)
            output.writeInt(identity.bucketCount)
            output.writeInt(samples.size)
            samples.forEach(output::writeFloat)
            output.flush()
        }
        replaceWaveformCacheFile(temporary, file)
    } catch (_: Exception) {
        // Waveform caching is opportunistic; a cache write must never interrupt playback.
    } finally {
        temporary?.takeIf { it.exists() }?.delete()
    }
}

private const val MAX_WAVEFORM_CACHE_ENTRIES = 128
private const val STALE_WAVEFORM_TEMP_AGE_MS = 24L * 60L * 60L * 1000L
private const val WAVEFORM_CACHE_MAGIC = 0x57415645
private const val WAVEFORM_CACHE_VERSION = 1

/**
 * Decodes the selected audio track to PCM and reduces it to a bounded peak envelope.
 * No decoded audio is retained after each codec output buffer has been processed.
 */
internal suspend fun extractAudioWaveform(file: File, bucketCount: Int = 180): List<Float> {
    require(file.isFile && file.canRead()) { "Audio file is not readable" }
    require(bucketCount in 32..512) { "Waveform bucket count must be between 32 and 512" }

    val extractor = MediaExtractor()
    var codec: MediaCodec? = null
    var codecStarted = false
    try {
        extractor.setDataSource(file.absolutePath)
        val trackIndex = (0 until extractor.trackCount).firstOrNull { index ->
            extractor.getTrackFormat(index).getString(MediaFormat.KEY_MIME)
                ?.startsWith("audio/") == true
        } ?: return emptyList()
        val inputFormat = extractor.getTrackFormat(trackIndex)
        val mime = inputFormat.getString(MediaFormat.KEY_MIME) ?: return emptyList()
        val durationUs = inputFormat.getLong(MediaFormat.KEY_DURATION).coerceAtLeast(1L)
        var outputSampleRate = inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(1)
        var estimatedFrames = waveformEstimatedFrameCount(durationUs, outputSampleRate)

        extractor.selectTrack(trackIndex)
        codec = MediaCodec.createDecoderByType(mime)
        codec.configure(inputFormat, null, null, 0)
        codec.start()
        codecStarted = true

        val peaks = FloatArray(bucketCount)
        val info = MediaCodec.BufferInfo()
        var inputEnded = false
        var outputEnded = false
        var frameCursor = 0L
        var channelCount = inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
        var pcmEncoding = AudioFormat.ENCODING_PCM_16BIT

        while (!outputEnded) {
            coroutineContext.ensureActive()
            if (!inputEnded) {
                val inputIndex = codec.dequeueInputBuffer(CODEC_TIMEOUT_US)
                if (inputIndex >= 0) {
                    val inputBuffer = codec.getInputBuffer(inputIndex)
                        ?: error("Decoder input buffer is unavailable")
                    inputBuffer.clear()
                    val sampleSize = extractor.readSampleData(inputBuffer, 0)
                    if (sampleSize < 0) {
                        codec.queueInputBuffer(
                            inputIndex, 0, 0, 0L,
                            MediaCodec.BUFFER_FLAG_END_OF_STREAM
                        )
                        inputEnded = true
                    } else {
                        codec.queueInputBuffer(
                            inputIndex, 0, sampleSize,
                            extractor.sampleTime.coerceAtLeast(0L), 0
                        )
                        extractor.advance()
                    }
                }
            }

            when (val outputIndex = codec.dequeueOutputBuffer(info, CODEC_TIMEOUT_US)) {
                MediaCodec.INFO_TRY_AGAIN_LATER -> Unit
                MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    val outputFormat = codec.outputFormat
                    channelCount = outputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                    if (outputFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                        outputSampleRate = outputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(1)
                        estimatedFrames = waveformEstimatedFrameCount(durationUs, outputSampleRate)
                    }
                    pcmEncoding = if (outputFormat.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                        outputFormat.getInteger(MediaFormat.KEY_PCM_ENCODING)
                    } else {
                        AudioFormat.ENCODING_PCM_16BIT
                    }
                }
                MediaCodec.INFO_OUTPUT_BUFFERS_CHANGED -> Unit
                else -> if (outputIndex >= 0) {
                    try {
                        if (info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) {
                            val output = codec.getOutputBuffer(outputIndex)
                                ?: error("Decoder output buffer is unavailable")
                            output.position(info.offset)
                            output.limit(info.offset + info.size)
                            val pcm = output.slice().order(ByteOrder.nativeOrder())
                            val bytesPerSample = when (pcmEncoding) {
                                AudioFormat.ENCODING_PCM_16BIT -> 2
                                AudioFormat.ENCODING_PCM_FLOAT -> 4
                                else -> error("Unsupported decoded PCM encoding: $pcmEncoding")
                            }
                            val samplesPerFrame = channelCount
                            val framesInBuffer = pcm.remaining() / (bytesPerSample * samplesPerFrame)
                            repeat(framesInBuffer) {
                                var framePeak = 0f
                                repeat(samplesPerFrame) {
                                    val sample = when (pcmEncoding) {
                                        AudioFormat.ENCODING_PCM_FLOAT -> pcm.float
                                        else -> pcm.short / 32768f
                                    }
                                    if (sample.isFinite()) {
                                        framePeak = maxOf(framePeak, kotlin.math.abs(sample))
                                    }
                                }
                                val bucket = waveformBucketIndex(frameCursor, estimatedFrames, bucketCount)
                                peaks[bucket] = maxOf(peaks[bucket], framePeak.coerceIn(0f, 1f))
                                frameCursor++
                            }
                        }
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                            outputEnded = true
                        }
                    } finally {
                        codec.releaseOutputBuffer(outputIndex, false)
                    }
                }
            }
        }

        // Keep silence distinguishable from missing waveform data while preserving quiet transients.
        return peaks.map(::normalizeWaveformPeak)
    } finally {
        if (codecStarted) runCatching { codec?.stop() }
        runCatching { codec?.release() }
        runCatching { extractor.release() }
    }
}

private const val CODEC_TIMEOUT_US = 10_000L
