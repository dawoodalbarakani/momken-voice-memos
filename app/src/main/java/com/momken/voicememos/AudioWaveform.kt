package com.momken.voicememos

import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.File
import java.nio.ByteOrder
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.ensureActive

internal fun waveformBucketIndex(frameIndex: Long, totalFrames: Long, bucketCount: Int): Int {
    require(totalFrames > 0L)
    require(bucketCount > 0)
    return ((frameIndex.coerceAtLeast(0L) * bucketCount) / totalFrames)
        .toInt()
        .coerceIn(0, bucketCount - 1)
}

internal fun normalizeWaveformPeak(peak: Float): Float =
    kotlin.math.sqrt(peak.coerceIn(0f, 1f)).coerceIn(0.035f, 1f)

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
        val inputSampleRate = inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(1)
        val estimatedFrames = (durationUs * inputSampleRate / 1_000_000L).coerceAtLeast(1L)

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
        var outputSampleRate = inputSampleRate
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
                    outputSampleRate = outputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(1)
                    channelCount = outputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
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
                                    framePeak = maxOf(framePeak, kotlin.math.abs(sample))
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
