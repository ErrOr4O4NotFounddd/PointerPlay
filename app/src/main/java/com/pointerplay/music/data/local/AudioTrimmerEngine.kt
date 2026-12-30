package com.pointerplay.music.data.local

import android.content.ContentValues
import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.MediaScannerConnection
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import com.pointerplay.music.data.model.AudioTrack
import com.pointerplay.music.ui.util.hasLegacyWriteStoragePermission
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

enum class TrimDestination {
    MUSIC,
    TONE_TARGETS
}

sealed interface RenderTempResult {
    data class Success(
        val tempFile: File,
        val durationMs: Long,
        val usedLosslessPath: Boolean
    ) : RenderTempResult

    data class Error(val message: String) : RenderTempResult
}

sealed interface TrimResult {
    data class Success(
        val savedUri: Uri,
        val displayName: String,
        val durationMs: Long,
        val usedLosslessPath: Boolean,
        val toneReport: ToneApplyReport? = null
    ) : TrimResult

    data object NeedsWriteSettings : TrimResult
    data object NeedsLegacyWritePermission : TrimResult
    data class Error(val message: String) : TrimResult
}

/**
 * Pure native Android audio waveform analyzer and trimmer (ZERO FFmpeg).
 *
 * - Fast Lossless Path: AAC/M4A streams inside MP4/M4A containers via MediaExtractor + MediaMuxer.
 * - Universal Transcode Path: MP3, WAV, FLAC, OGG, OPUS, AMR, etc. decoded via MediaCodec,
 *   sample-accurately sliced to [startMs, endMs], encoded to AAC-LC 192 kbps, and muxed to .m4a.
 */
class AudioTrimmerEngine(
    context: Context
) {
    private val appContext = context.applicationContext
    private val contentResolver = appContext.contentResolver
    private val fileManager = AudioFileManager(appContext)

    suspend fun extractWaveform(
        track: AudioTrack,
        barCount: Int = DEFAULT_BAR_COUNT
    ): List<Float> = withContext(Dispatchers.IO) {
        val count = barCount.coerceIn(24, 120)
        var extractor: MediaExtractor? = null
        var decoder: MediaCodec? = null
        var pfd: android.os.ParcelFileDescriptor? = null

        try {
            val ext = MediaExtractor()
            extractor = ext
            pfd = openExtractorDataSource(ext, track.contentUri)

            val trackIndex = findAudioTrackIndex(ext)
            if (trackIndex < 0) return@withContext fallbackWaveform(track.id, track.duration, count)

            ext.selectTrack(trackIndex)
            val inputFormat = ext.getTrackFormat(trackIndex)
            val mime = inputFormat.getString(MediaFormat.KEY_MIME)
                ?: return@withContext fallbackWaveform(track.id, track.duration, count)
            val durationUs = if (inputFormat.containsKey(MediaFormat.KEY_DURATION)) {
                inputFormat.getLong(MediaFormat.KEY_DURATION)
            } else {
                track.duration * 1_000L
            }
            if (durationUs <= 0L) return@withContext fallbackWaveform(track.id, track.duration, count)

            val codec = MediaCodec.createDecoderByType(mime)
            decoder = codec
            codec.configure(inputFormat, null, null, 0)
            codec.start()

            val amplitudes = FloatArray(count)
            val info = MediaCodec.BufferInfo()
            var pcmEncoding = AudioFormat.ENCODING_PCM_16BIT

            for (i in 0 until count) {
                currentCoroutineContext().ensureActive()
                val windowStartUs = (durationUs * i.toLong()) / count.toLong()
                ext.seekTo(windowStartUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                codec.flush()

                var sumSq = 0.0
                var sampleCount = 0L
                var sawInputEos = false
                var attempts = 0
                var decodedBuffers = 0

                while (attempts < 10 && decodedBuffers < 3) {
                    attempts++
                    if (!sawInputEos) {
                        val inIdx = codec.dequeueInputBuffer(WAVEFORM_TIMEOUT_US)
                        if (inIdx >= 0) {
                            val inBuf = codec.getInputBuffer(inIdx)
                            if (inBuf != null) {
                                inBuf.clear()
                                val read = ext.readSampleData(inBuf, 0)
                                if (read < 0) {
                                    codec.queueInputBuffer(
                                        inIdx, 0, 0, 0L,
                                        MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                    )
                                    sawInputEos = true
                                } else {
                                    val pts = ext.sampleTime.coerceAtLeast(0L)
                                    codec.queueInputBuffer(inIdx, 0, read, pts, 0)
                                    ext.advance()
                                }
                            }
                        }
                    }

                    val outIdx = codec.dequeueOutputBuffer(info, WAVEFORM_TIMEOUT_US)
                    when {
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            val fmt = codec.outputFormat
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                                fmt.containsKey(MediaFormat.KEY_PCM_ENCODING)
                            ) {
                                pcmEncoding = fmt.getInteger(MediaFormat.KEY_PCM_ENCODING)
                            }
                        }
                        outIdx >= 0 -> {
                            val outBuf = codec.getOutputBuffer(outIdx)
                            if (outBuf != null && info.size > 0) {
                                outBuf.position(info.offset)
                                outBuf.limit(info.offset + info.size)
                                val stats = accumulateRms(outBuf, pcmEncoding)
                                sumSq += stats.sumSquares
                                sampleCount += stats.sampleCount
                                decodedBuffers++
                            }
                            val isEos = (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                            codec.releaseOutputBuffer(outIdx, false)
                            if (isEos) break
                        }
                    }
                }

                amplitudes[i] = if (sampleCount > 0L) {
                    sqrt(sumSq / sampleCount.toDouble()).toFloat()
                } else {
                    0f
                }
            }

            normalizeWaveform(amplitudes, track.id, track.duration)
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (_: Exception) {
            fallbackWaveform(track.id, track.duration, count)
        } finally {
            runCatching { decoder?.stop() }
            runCatching { decoder?.release() }
            runCatching { extractor?.release() }
            runCatching { pfd?.close() }
        }
    }

    /**
     * Renders one or more sorted, non-overlapping kept ranges [keptRangesUs] into a verified
     * temporary .m4a file inside cacheDir/trimmer so callers can safely replace the original
     * file or publish to tone folders only after encoding succeeds.
     */
    suspend fun renderRangesToTempFile(
        track: AudioTrack,
        keptRangesUs: List<LongRange>,
        onProgress: (Float) -> Unit
    ): RenderTempResult = withContext(Dispatchers.IO) {
        val cleanedRanges = normalizeRangesUs(keptRangesUs)
        val totalDurationUs = cleanedRanges.sumOf { (it.last - it.first).coerceAtLeast(0L) }
        if (cleanedRanges.isEmpty() || totalDurationUs < MIN_TRIM_DURATION_MS * 1_000L) {
            return@withContext RenderTempResult.Error("Keep at least 1.0 second of audio.")
        }

        val tempDir = File(appContext.cacheDir, "trimmer").apply {
            if (!exists()) mkdirs()
        }
        val tempOutputFile = File(tempDir, "edited_${System.currentTimeMillis()}.m4a")

        return@withContext try {
            onProgress(0.02f)
            var usedLossless = false

            // Fast lossless copy only for single continuous AAC/M4A range.
            if (cleanedRanges.size == 1 && isLikelyMp4AacContainer(track)) {
                val single = cleanedRanges.first()
                usedLossless = tryLosslessAacTrim(
                    sourceUri = track.contentUri,
                    outputFile = tempOutputFile,
                    startUs = single.first,
                    endUs = single.last,
                    onProgress = { p -> onProgress((0.02f + p * 0.94f).coerceIn(0f, 0.96f)) }
                )
                if (!usedLossless && tempOutputFile.exists()) {
                    tempOutputFile.delete()
                }
            }

            if (!usedLossless) {
                stitchRangesToAacM4a(
                    sourceUri = track.contentUri,
                    outputFile = tempOutputFile,
                    keptRangesUs = cleanedRanges,
                    onProgress = { p -> onProgress((0.02f + p * 0.94f).coerceIn(0f, 0.96f)) }
                )
            }

            if (!tempOutputFile.exists() || tempOutputFile.length() < 256L) {
                runCatching { tempOutputFile.delete() }
                return@withContext RenderTempResult.Error("Edited audio output was empty.")
            }

            onProgress(0.98f)
            RenderTempResult.Success(
                tempFile = tempOutputFile,
                durationMs = (totalDurationUs / 1_000L).coerceAtLeast(MIN_TRIM_DURATION_MS),
                usedLosslessPath = usedLossless
            )
        } catch (ce: kotlinx.coroutines.CancellationException) {
            runCatching { if (tempOutputFile.exists()) tempOutputFile.delete() }
            throw ce
        } catch (e: Exception) {
            runCatching { if (tempOutputFile.exists()) tempOutputFile.delete() }
            RenderTempResult.Error(e.localizedMessage ?: "Failed to render edited audio.")
        }
    }

    suspend fun trimAudioSegments(
        track: AudioTrack,
        keptRangesUs: List<LongRange>,
        rawOutputBaseName: String,
        destination: TrimDestination,
        toneTargets: Set<ToneTarget> = emptySet(),
        onProgress: (Float) -> Unit
    ): TrimResult = withContext(Dispatchers.IO) {
        if (destination == TrimDestination.TONE_TARGETS) {
            if (toneTargets.isEmpty()) {
                return@withContext TrimResult.Error("Select at least one tone target.")
            }
            if (!Settings.System.canWrite(appContext)) {
                return@withContext TrimResult.NeedsWriteSettings
            }
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && !hasLegacyWriteStoragePermission(appContext)) {
            return@withContext TrimResult.NeedsLegacyWritePermission
        }

        val sanitizedBase = fileManager.sanitizeFileName(rawOutputBaseName)
            .ifBlank { "${fileManager.sanitizeFileName(track.title)}_tone" }
            .ifBlank { "PointerPlay_tone" }

        val render = renderRangesToTempFile(
            track = track,
            keptRangesUs = keptRangesUs,
            onProgress = { p -> onProgress((p * 0.88f).coerceIn(0f, 0.88f)) }
        )
        val rendered = when (render) {
            is RenderTempResult.Success -> render
            is RenderTempResult.Error -> return@withContext TrimResult.Error(render.message)
        }

        try {
            onProgress(0.92f)
            if (destination == TrimDestination.MUSIC) {
                val publishResult = publishFileToFolder(
                    tempFile = rendered.tempFile,
                    baseName = sanitizedBase,
                    sourceTrack = track,
                    durationMs = rendered.durationMs,
                    parentDir = Environment.DIRECTORY_MUSIC,
                    subfolder = AudioFileManager.MUSIC_SUBFOLDER,
                    albumLabel = sourceTrackAlbumOrFallback(track),
                    isMusic = true,
                    isRingtone = false,
                    isAlarm = false,
                    isNotification = false
                ) ?: return@withContext TrimResult.Error("Couldn't save edited audio to device storage.")

                onProgress(1f)
                return@withContext TrimResult.Success(
                    savedUri = publishResult.uri,
                    displayName = publishResult.displayName,
                    durationMs = rendered.durationMs,
                    usedLosslessPath = rendered.usedLosslessPath,
                    toneReport = null
                )
            }

            val needsRingtone = ToneTarget.SIM1_RINGTONE in toneTargets ||
                ToneTarget.SIM2_RINGTONE in toneTargets ||
                ToneTarget.WHATSAPP_NOTIFICATION in toneTargets
            val needsAlarm = ToneTarget.ALARM in toneTargets
            val needsNotif = ToneTarget.WHATSAPP_NOTIFICATION in toneTargets

            val ringtonePublished = if (needsRingtone) {
                publishFileToFolder(
                    tempFile = rendered.tempFile,
                    baseName = sanitizedBase,
                    sourceTrack = track,
                    durationMs = rendered.durationMs,
                    parentDir = Environment.DIRECTORY_RINGTONES,
                    subfolder = AudioFileManager.RINGTONE_SUBFOLDER,
                    albumLabel = "PointerPlay Ringtones",
                    isMusic = false,
                    isRingtone = true,
                    isAlarm = false,
                    isNotification = false
                )
            } else {
                null
            }

            val alarmPublished = if (needsAlarm) {
                publishFileToFolder(
                    tempFile = rendered.tempFile,
                    baseName = sanitizedBase,
                    sourceTrack = track,
                    durationMs = rendered.durationMs,
                    parentDir = Environment.DIRECTORY_ALARMS,
                    subfolder = AudioFileManager.ALARM_SUBFOLDER,
                    albumLabel = "PointerPlay Alarms",
                    isMusic = false,
                    isRingtone = false,
                    isAlarm = true,
                    isNotification = false
                )
            } else {
                null
            }

            val notifPublished = if (needsNotif) {
                publishFileToFolder(
                    tempFile = rendered.tempFile,
                    baseName = sanitizedBase,
                    sourceTrack = track,
                    durationMs = rendered.durationMs,
                    parentDir = Environment.DIRECTORY_NOTIFICATIONS,
                    subfolder = AudioFileManager.NOTIFICATION_SUBFOLDER,
                    albumLabel = "PointerPlay Notifications",
                    isMusic = false,
                    isRingtone = false,
                    isAlarm = false,
                    isNotification = true
                )
            } else {
                null
            }

            val primaryPublished = ringtonePublished ?: alarmPublished ?: notifPublished
                ?: return@withContext TrimResult.Error("Couldn't save custom tone to device storage.")

            val report = fileManager.applyPreparedToneUris(
                targets = toneTargets,
                ringtoneUri = ringtonePublished?.uri,
                alarmUri = alarmPublished?.uri,
                notificationUri = notifPublished?.uri
            )

            onProgress(1f)
            TrimResult.Success(
                savedUri = primaryPublished.uri,
                displayName = primaryPublished.displayName,
                durationMs = rendered.durationMs,
                usedLosslessPath = rendered.usedLosslessPath,
                toneReport = report
            )
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (e: Exception) {
            TrimResult.Error(e.localizedMessage ?: "Failed to save edited audio.")
        } finally {
            runCatching {
                if (rendered.tempFile.exists()) rendered.tempFile.delete()
            }
        }
    }

    suspend fun trimAudio(
        track: AudioTrack,
        startMs: Long,
        endMs: Long,
        rawOutputBaseName: String,
        destination: TrimDestination,
        toneTargets: Set<ToneTarget> = emptySet(),
        onProgress: (Float) -> Unit
    ): TrimResult {
        val safeStartUs = startMs.coerceAtLeast(0L) * 1_000L
        val safeEndUs = endMs.coerceAtLeast(startMs + MIN_TRIM_DURATION_MS) * 1_000L
        return trimAudioSegments(
            track = track,
            keptRangesUs = listOf(safeStartUs..safeEndUs),
            rawOutputBaseName = rawOutputBaseName,
            destination = destination,
            toneTargets = toneTargets,
            onProgress = onProgress
        )
    }

    private fun normalizeRangesUs(ranges: List<LongRange>): List<LongRange> {
        val valid = ranges
            .filter { it.last > it.first }
            .sortedBy { it.first }
        if (valid.isEmpty()) return emptyList()
        val merged = mutableListOf<LongRange>()
        var current = valid.first().first.coerceAtLeast(0L)..valid.first().last
        for (i in 1 until valid.size) {
            val nextStart = valid[i].first.coerceAtLeast(0L)
            val nextEnd = valid[i].last
            if (nextStart <= current.last + 1_000L) {
                current = current.first..maxOf(current.last, nextEnd)
            } else {
                merged.add(current)
                current = nextStart..nextEnd
            }
        }
        merged.add(current)
        return merged
    }

    private fun sourceTrackAlbumOrFallback(track: AudioTrack): String =
        track.album.ifBlank { "PointerPlay" }

    private fun isLikelyMp4AacContainer(track: AudioTrack): Boolean {
        val ext = fileManager.splitFileName(track).extensionWithDot.lowercase(Locale.US)
        return ext == ".m4a" || ext == ".mp4" || ext == ".3gp" || ext == ".mp4a"
    }

    private suspend fun tryLosslessAacTrim(
        sourceUri: Uri,
        outputFile: File,
        startUs: Long,
        endUs: Long,
        onProgress: (Float) -> Unit
    ): Boolean {
        var extractor: MediaExtractor? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var pfd: android.os.ParcelFileDescriptor? = null

        return try {
            val ext = MediaExtractor()
            extractor = ext
            pfd = openExtractorDataSource(ext, sourceUri)

            val trackIndex = findAudioTrackIndex(ext)
            if (trackIndex < 0) return false
            ext.selectTrack(trackIndex)

            val format = ext.getTrackFormat(trackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return false
            if (!mime.equals(MediaFormat.MIMETYPE_AUDIO_AAC, ignoreCase = true)) {
                return false
            }
            if (!format.containsKey("csd-0")) {
                return false
            }

            val m = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            muxer = m
            val outTrackIndex = m.addTrack(format)
            m.start()
            muxerStarted = true

            val maxInputSize = if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE).coerceIn(16 * 1024, 1024 * 1024)
            } else {
                256 * 1024
            }
            val buffer = ByteBuffer.allocate(maxInputSize)
            val bufferInfo = MediaCodec.BufferInfo()
            val windowUs = (endUs - startUs).coerceAtLeast(1_000L)

            ext.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
            var basePtsUs = -1L
            var lastWrittenPtsUs = -1L
            var samplesWritten = 0
            var lastProgress = -1f

            while (true) {
                currentCoroutineContext().ensureActive()
                buffer.clear()
                val sampleSize = ext.readSampleData(buffer, 0)
                if (sampleSize < 0) break

                val sampleTimeUs = ext.sampleTime
                if (sampleTimeUs > endUs) break

                if (sampleTimeUs >= startUs) {
                    if (basePtsUs < 0L) {
                        basePtsUs = sampleTimeUs
                    }
                    var relPtsUs = (sampleTimeUs - basePtsUs).coerceAtLeast(0L)
                    if (relPtsUs <= lastWrittenPtsUs) {
                        relPtsUs = lastWrittenPtsUs + 1L
                    }
                    bufferInfo.offset = 0
                    bufferInfo.size = sampleSize
                    bufferInfo.presentationTimeUs = relPtsUs
                    bufferInfo.flags = if ((ext.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                        MediaCodec.BUFFER_FLAG_KEY_FRAME
                    } else {
                        0
                    }
                    m.writeSampleData(outTrackIndex, buffer, bufferInfo)
                    lastWrittenPtsUs = relPtsUs
                    samplesWritten++

                    val progress = ((sampleTimeUs - startUs).toFloat() / windowUs.toFloat()).coerceIn(0f, 1f)
                    if (progress - lastProgress >= 0.02f || progress >= 1f) {
                        lastProgress = progress
                        onProgress(progress)
                    }
                }
                ext.advance()
            }

            samplesWritten > 0 && outputFile.exists() && outputFile.length() > 256L
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (_: Exception) {
            false
        } finally {
            if (muxerStarted) {
                runCatching { muxer?.stop() }
            }
            runCatching { muxer?.release() }
            runCatching { extractor?.release() }
            runCatching { pfd?.close() }
        }
    }

    private suspend fun stitchRangesToAacM4a(
        sourceUri: Uri,
        outputFile: File,
        keptRangesUs: List<LongRange>,
        onProgress: (Float) -> Unit
    ) {
        var extractor: MediaExtractor? = null
        var decoder: MediaCodec? = null
        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var muxerTrackIndex = -1
        var pfd: android.os.ParcelFileDescriptor? = null

        try {
            val ext = MediaExtractor()
            extractor = ext
            pfd = openExtractorDataSource(ext, sourceUri)

            val trackIndex = findAudioTrackIndex(ext)
            require(trackIndex >= 0) { "No supported audio stream found in this file." }
            ext.selectTrack(trackIndex)

            val inputFormat = ext.getTrackFormat(trackIndex)
            val mime = inputFormat.getString(MediaFormat.KEY_MIME)
                ?: error("Unsupported audio MIME type.")

            val dec = MediaCodec.createDecoderByType(mime)
            decoder = dec
            dec.configure(inputFormat, null, null, 0)
            dec.start()

            val m = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            muxer = m

            var srcSampleRate = if (inputFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8_000)
            } else {
                44_100
            }
            var srcChannels = if (inputFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            } else {
                2
            }
            var pcmEncoding = AudioFormat.ENCODING_PCM_16BIT

            var encodeSampleRate = chooseSupportedSampleRate(srcSampleRate)
            var encodeChannels = srcChannels.coerceIn(1, 2)
            var totalEncodedFrames = 0L
            val pcmQueue = PcmByteFifo()

            fun ensureEncoderStarted() {
                if (encoder != null) return
                encodeSampleRate = chooseSupportedSampleRate(srcSampleRate)
                encodeChannels = srcChannels.coerceIn(1, 2)
                val bitrate = if (encodeChannels == 1) 128_000 else 192_000
                val encFormat = MediaFormat.createAudioFormat(
                    MediaFormat.MIMETYPE_AUDIO_AAC,
                    encodeSampleRate,
                    encodeChannels
                ).apply {
                    setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                    setInteger(MediaFormat.KEY_BIT_RATE, bitrate)
                    setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 32 * 1024)
                }
                val enc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
                enc.configure(encFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                enc.start()
                encoder = enc
            }

            val decInfo = MediaCodec.BufferInfo()
            val encInfo = MediaCodec.BufferInfo()
            var encoderInputDone = false
            var encoderDone = false

            fun drainEncoder(endOfStream: Boolean) {
                val enc = encoder ?: return
                if (endOfStream && !encoderInputDone) {
                    while (!encoderInputDone) {
                        val inIdx = enc.dequeueInputBuffer(CODEC_TIMEOUT_US)
                        if (inIdx >= 0) {
                            val ptsUs = (totalEncodedFrames * 1_000_000L) / encodeSampleRate.toLong()
                            enc.queueInputBuffer(
                                inIdx, 0, 0, ptsUs,
                                MediaCodec.BUFFER_FLAG_END_OF_STREAM
                            )
                            encoderInputDone = true
                        }
                    }
                }

                var eosWaitLoops = 0
                while (true) {
                    val outIdx = enc.dequeueOutputBuffer(encInfo, if (endOfStream) CODEC_TIMEOUT_US else 0L)
                    when {
                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) return
                            eosWaitLoops++
                            if (eosWaitLoops > MAX_EOS_DRAIN_RETRIES) {
                                encoderDone = true
                                return
                            }
                        }
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (!muxerStarted) {
                                muxerTrackIndex = m.addTrack(enc.outputFormat)
                                m.start()
                                muxerStarted = true
                            }
                        }
                        outIdx >= 0 -> {
                            val outBuf = enc.getOutputBuffer(outIdx)
                            if ((encInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                                encInfo.size = 0
                            }
                            if (encInfo.size > 0 && muxerStarted && outBuf != null) {
                                outBuf.position(encInfo.offset)
                                outBuf.limit(encInfo.offset + encInfo.size)
                                m.writeSampleData(muxerTrackIndex, outBuf, encInfo)
                            }
                            val eos = (encInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                            enc.releaseOutputBuffer(outIdx, false)
                            if (eos) {
                                encoderDone = true
                                return
                            }
                        }
                    }
                }
            }

            fun feedEncoderFromQueue(waitTimeoutUs: Long = 0L) {
                val enc = encoder ?: return
                val bytesPerFrame = encodeChannels * 2
                while (pcmQueue.size >= bytesPerFrame && !encoderInputDone) {
                    val inIdx = enc.dequeueInputBuffer(waitTimeoutUs)
                    if (inIdx < 0) break
                    val inBuf = enc.getInputBuffer(inIdx) ?: break
                    inBuf.clear()
                    val capacityFrames = inBuf.remaining() / bytesPerFrame
                    val availableFrames = pcmQueue.size / bytesPerFrame
                    val framesToWrite = minOf(capacityFrames, availableFrames)
                    if (framesToWrite <= 0) break
                    val bytesToWrite = framesToWrite * bytesPerFrame
                    val chunk = pcmQueue.readBytes(bytesToWrite)
                    inBuf.put(chunk)
                    val ptsUs = (totalEncodedFrames * 1_000_000L) / encodeSampleRate.toLong()
                    enc.queueInputBuffer(inIdx, 0, bytesToWrite, ptsUs, 0)
                    totalEncodedFrames += framesToWrite.toLong()
                }
            }

            val totalKeptUs = keptRangesUs.sumOf { (it.last - it.first).coerceAtLeast(1L) }.coerceAtLeast(1L)
            var completedUs = 0L
            var lastReportedProgress = -1f

            // Decode each kept segment sequentially, applying ~12ms fade ramps at cut boundaries.
            for ((rangeIndex, range) in keptRangesUs.withIndex()) {
                val startUs = range.first
                val endUs = range.last
                val rangeDurationUs = (endUs - startUs).coerceAtLeast(1L)
                val applyFadeIn = rangeIndex > 0 || startUs > 0L
                val applyFadeOut = rangeIndex < keptRangesUs.lastIndex

                if (rangeIndex > 0) {
                    dec.flush()
                }
                ext.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)

                var extractorRangeDone = false
                var decoderRangeDone = false
                var lastDecodedEndUs = startUs
                var rangePushedFrames = 0L
                var idleOutputLoops = 0

                while (!decoderRangeDone) {
                    currentCoroutineContext().ensureActive()

                    if (!extractorRangeDone) {
                        val inIdx = dec.dequeueInputBuffer(CODEC_TIMEOUT_US)
                        if (inIdx >= 0) {
                            val inBuf = dec.getInputBuffer(inIdx)
                            if (inBuf != null) {
                                inBuf.clear()
                                val sampleSize = ext.readSampleData(inBuf, 0)
                                val sampleTimeUs = ext.sampleTime
                                if (sampleSize < 0 || sampleTimeUs > endUs + END_DECODE_MARGIN_US) {
                                    dec.queueInputBuffer(
                                        inIdx, 0, 0, 0L,
                                        MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                    )
                                    extractorRangeDone = true
                                } else {
                                    dec.queueInputBuffer(
                                        inIdx, 0, sampleSize,
                                        sampleTimeUs.coerceAtLeast(0L), 0
                                    )
                                    ext.advance()
                                }
                            }
                        }
                    }

                    val outIdx = dec.dequeueOutputBuffer(decInfo, CODEC_TIMEOUT_US)
                    when {
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            idleOutputLoops = 0
                            val outFmt = dec.outputFormat
                            if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                                srcSampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8_000)
                            }
                            if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                                srcChannels = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                            }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                                outFmt.containsKey(MediaFormat.KEY_PCM_ENCODING)
                            ) {
                                pcmEncoding = outFmt.getInteger(MediaFormat.KEY_PCM_ENCODING)
                            }
                            ensureEncoderStarted()
                        }
                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (extractorRangeDone) {
                                idleOutputLoops++
                                if (idleOutputLoops > 80) {
                                    decoderRangeDone = true
                                }
                            }
                        }
                        outIdx >= 0 -> {
                            idleOutputLoops = 0
                            val outBuf = dec.getOutputBuffer(outIdx)
                            if (outBuf != null && decInfo.size > 0) {
                                ensureEncoderStarted()
                                outBuf.position(decInfo.offset)
                                outBuf.limit(decInfo.offset + decInfo.size)
                                val bufferPtsUs = decInfo.presentationTimeUs.coerceAtLeast(0L)
                                val pcmShorts = decodeBufferToPcm16(outBuf, pcmEncoding)
                                val totalFrames = pcmShorts.size / srcChannels.coerceAtLeast(1)
                                if (totalFrames > 0) {
                                    val frameDurUs = 1_000_000.0 / srcSampleRate.toDouble()
                                    val bufferEndUs = bufferPtsUs + (totalFrames * frameDurUs).toLong()
                                    lastDecodedEndUs = bufferEndUs

                                    if (bufferEndUs > startUs && bufferPtsUs < endUs) {
                                        val startFrame = if (bufferPtsUs < startUs) {
                                            (((startUs - bufferPtsUs) * srcSampleRate.toLong()) / 1_000_000L)
                                                .toInt()
                                                .coerceIn(0, totalFrames)
                                        } else {
                                            0
                                        }
                                        val endFrame = if (bufferEndUs > endUs) {
                                            (((endUs - bufferPtsUs) * srcSampleRate.toLong()) / 1_000_000L)
                                                .toInt()
                                                .coerceIn(startFrame, totalFrames)
                                        } else {
                                            totalFrames
                                        }

                                        if (endFrame > startFrame) {
                                            val normalized = normalizeChannelsAndSampleRate(
                                                src = pcmShorts,
                                                srcChannels = srcChannels,
                                                srcSampleRate = srcSampleRate,
                                                startFrame = startFrame,
                                                endFrame = endFrame,
                                                dstChannels = encodeChannels,
                                                dstSampleRate = encodeSampleRate
                                            )
                                            if (applyFadeIn || applyFadeOut) {
                                                val estRangeFrames = ((rangeDurationUs * encodeSampleRate.toLong()) / 1_000_000L)
                                                    .coerceAtLeast(1L)
                                                val fadeFrames = ((STITCH_FADE_MS * encodeSampleRate) / 1_000L)
                                                    .toInt()
                                                    .coerceIn(1, (estRangeFrames / 4L).toInt().coerceAtLeast(1))
                                                applyBoundaryFadeRamp(
                                                    samples = normalized,
                                                    channels = encodeChannels,
                                                    rangeFrameOffset = rangePushedFrames,
                                                    estimatedTotalRangeFrames = estRangeFrames,
                                                    fadeFrames = fadeFrames,
                                                    fadeIn = applyFadeIn,
                                                    fadeOut = applyFadeOut
                                                )
                                            }
                                            rangePushedFrames += (normalized.size / encodeChannels).toLong()
                                            pcmQueue.writeShortsLe(normalized)
                                        }
                                    }

                                    val curInRangeUs = (bufferEndUs - startUs).coerceIn(0L, rangeDurationUs)
                                    val progress = ((completedUs + curInRangeUs).toFloat() / totalKeptUs.toFloat())
                                        .coerceIn(0f, 1f)
                                    if (progress - lastReportedProgress >= 0.02f) {
                                        lastReportedProgress = progress
                                        onProgress(progress)
                                    }
                                }
                            }

                            val isEos = (decInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                            dec.releaseOutputBuffer(outIdx, false)
                            if (isEos || lastDecodedEndUs > endUs + END_DECODE_MARGIN_US) {
                                decoderRangeDone = true
                            }
                        }
                    }

                    if (encoder != null) {
                        feedEncoderFromQueue()
                        drainEncoder(endOfStream = false)
                    }
                }

                completedUs += rangeDurationUs
            }

            // Flush remaining PCM frames into AAC encoder & finalize muxer.
            ensureEncoderStarted()
            var drainSafety = 0
            while (pcmQueue.size >= encodeChannels * 2 && drainSafety < 400) {
                drainSafety++
                feedEncoderFromQueue(waitTimeoutUs = CODEC_TIMEOUT_US)
                drainEncoder(endOfStream = false)
            }
            while (!encoderDone) {
                drainEncoder(endOfStream = true)
            }

            onProgress(1f)
            check(muxerStarted && outputFile.exists() && outputFile.length() > 256L) {
                "Failed to encode stitched AAC stream."
            }
        } finally {
            if (muxerStarted) {
                runCatching { muxer?.stop() }
            }
            runCatching { muxer?.release() }
            runCatching { encoder?.stop() }
            runCatching { encoder?.release() }
            runCatching { decoder?.stop() }
            runCatching { decoder?.release() }
            runCatching { extractor?.release() }
            runCatching { pfd?.close() }
        }
    }

    private fun applyBoundaryFadeRamp(
        samples: ShortArray,
        channels: Int,
        rangeFrameOffset: Long,
        estimatedTotalRangeFrames: Long,
        fadeFrames: Int,
        fadeIn: Boolean,
        fadeOut: Boolean
    ) {
        val frames = samples.size / channels.coerceAtLeast(1)
        for (f in 0 until frames) {
            val pos = rangeFrameOffset + f
            var gain = 1f
            if (fadeIn && pos < fadeFrames) {
                gain = minOf(gain, pos.toFloat() / fadeFrames.toFloat())
            }
            if (fadeOut) {
                val remaining = estimatedTotalRangeFrames - pos
                if (remaining < fadeFrames) {
                    gain = minOf(gain, (remaining.coerceAtLeast(0L).toFloat() / fadeFrames.toFloat()))
                }
            }
            if (gain < 0.999f) {
                val base = f * channels
                for (c in 0 until channels) {
                    samples[base + c] = (samples[base + c] * gain).roundToInt().coerceIn(-32768, 32767).toShort()
                }
            }
        }
    }

    private data class PublishedFile(
        val uri: Uri,
        val displayName: String
    )

    private suspend fun publishFileToFolder(
        tempFile: File,
        baseName: String,
        sourceTrack: AudioTrack,
        durationMs: Long,
        parentDir: String,
        subfolder: String,
        albumLabel: String,
        isMusic: Boolean,
        isRingtone: Boolean,
        isAlarm: Boolean,
        isNotification: Boolean
    ): PublishedFile? {
        val uniqueBase = resolveUniqueBaseName(baseName, parentDir, subfolder)
        val displayName = "$uniqueBase.m4a"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Audio.Media.TITLE, uniqueBase)
                put(MediaStore.Audio.Media.ARTIST, sourceTrack.artist)
                put(MediaStore.Audio.Media.ALBUM, albumLabel)
                put(MediaStore.Audio.Media.MIME_TYPE, "audio/mp4")
                put(MediaStore.Audio.Media.DURATION, durationMs)
                put(MediaStore.Audio.Media.RELATIVE_PATH, "$parentDir/$subfolder")
                put(MediaStore.Audio.Media.IS_MUSIC, if (isMusic) 1 else 0)
                put(MediaStore.Audio.Media.IS_RINGTONE, if (isRingtone) 1 else 0)
                put(MediaStore.Audio.Media.IS_ALARM, if (isAlarm) 1 else 0)
                put(MediaStore.Audio.Media.IS_NOTIFICATION, if (isNotification) 1 else 0)
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }
            val inserted = contentResolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
                ?: return null
            return try {
                FileInputStream(tempFile).use { input ->
                    contentResolver.openOutputStream(inserted)?.use { output ->
                        input.copyTo(output, bufferSize = 32 * 1024)
                    } ?: error("Cannot open MediaStore output stream.")
                }
                val doneValues = ContentValues().apply {
                    put(MediaStore.Audio.Media.IS_PENDING, 0)
                }
                contentResolver.update(inserted, doneValues, null, null)
                PublishedFile(uri = inserted, displayName = displayName)
            } catch (_: Exception) {
                runCatching { contentResolver.delete(inserted, null, null) }
                null
            }
        } else {
            @Suppress("DEPRECATION")
            val targetDir = File(
                Environment.getExternalStoragePublicDirectory(parentDir),
                subfolder
            ).apply {
                if (!exists()) mkdirs()
            }
            val targetFile = File(targetDir, displayName)
            FileInputStream(tempFile).use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output, bufferSize = 32 * 1024)
                    output.flush()
                }
            }
            val scannedUri = suspendCancellableCoroutine<Uri?> { cont ->
                MediaScannerConnection.scanFile(
                    appContext,
                    arrayOf(targetFile.absolutePath),
                    arrayOf("audio/mp4")
                ) { _, uri ->
                    if (cont.isActive) cont.resume(uri)
                }
            }
            val finalUri = scannedUri ?: run {
                val values = ContentValues().apply {
                    put(MediaStore.Audio.Media.DISPLAY_NAME, displayName)
                    put(MediaStore.Audio.Media.TITLE, uniqueBase)
                    put(MediaStore.Audio.Media.ARTIST, sourceTrack.artist)
                    put(MediaStore.Audio.Media.ALBUM, albumLabel)
                    put(MediaStore.Audio.Media.MIME_TYPE, "audio/mp4")
                    put(MediaStore.Audio.Media.DURATION, durationMs)
                    @Suppress("DEPRECATION")
                    put(MediaStore.Audio.Media.DATA, targetFile.absolutePath)
                    put(MediaStore.Audio.Media.IS_MUSIC, if (isMusic) 1 else 0)
                    put(MediaStore.Audio.Media.IS_RINGTONE, if (isRingtone) 1 else 0)
                    put(MediaStore.Audio.Media.IS_ALARM, if (isAlarm) 1 else 0)
                    put(MediaStore.Audio.Media.IS_NOTIFICATION, if (isNotification) 1 else 0)
                }
                contentResolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
            } ?: return null

            runCatching {
                val meta = ContentValues().apply {
                    put(MediaStore.Audio.Media.TITLE, uniqueBase)
                    put(MediaStore.Audio.Media.ARTIST, sourceTrack.artist)
                    put(MediaStore.Audio.Media.ALBUM, albumLabel)
                    put(MediaStore.Audio.Media.IS_MUSIC, if (isMusic) 1 else 0)
                    put(MediaStore.Audio.Media.IS_RINGTONE, if (isRingtone) 1 else 0)
                    put(MediaStore.Audio.Media.IS_ALARM, if (isAlarm) 1 else 0)
                    put(MediaStore.Audio.Media.IS_NOTIFICATION, if (isNotification) 1 else 0)
                }
                contentResolver.update(finalUri, meta, null, null)
            }
            return PublishedFile(uri = finalUri, displayName = displayName)
        }
    }

    private fun resolveUniqueBaseName(
        baseName: String,
        parentDir: String,
        subfolder: String
    ): String {
        var candidate = baseName
        var counter = 1
        while (counter <= 99 && fileNameExists(candidate, parentDir, subfolder)) {
            candidate = "${baseName}_$counter"
            counter++
        }
        return candidate
    }

    private fun fileNameExists(baseName: String, parentDir: String, subfolder: String): Boolean {
        val displayName = "$baseName.m4a"
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                contentResolver.query(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    arrayOf(MediaStore.Audio.Media._ID),
                    "${MediaStore.Audio.Media.RELATIVE_PATH} = ? AND ${MediaStore.Audio.Media.DISPLAY_NAME} = ?",
                    arrayOf("$parentDir/$subfolder/", displayName),
                    null
                )?.use { it.moveToFirst() } ?: false
            } else {
                @Suppress("DEPRECATION")
                File(Environment.getExternalStoragePublicDirectory(parentDir), "$subfolder/$displayName").exists()
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun openExtractorDataSource(
        extractor: MediaExtractor,
        uri: Uri
    ): android.os.ParcelFileDescriptor? {
        return try {
            extractor.setDataSource(appContext, uri, null)
            null
        } catch (_: Exception) {
            val fd = contentResolver.openFileDescriptor(uri, "r")
                ?: error("Cannot open audio file for reading.")
            extractor.setDataSource(fd.fileDescriptor)
            fd
        }
    }

    private fun findAudioTrackIndex(extractor: MediaExtractor): Int {
        for (i in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(i)
            val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
            if (mime.startsWith("audio/")) return i
        }
        return -1
    }

    private fun chooseSupportedSampleRate(sampleRate: Int): Int {
        return SUPPORTED_AAC_SAMPLE_RATES.minByOrNull { abs(it - sampleRate) } ?: 44_100
    }

    private fun decodeBufferToPcm16(buffer: ByteBuffer, pcmEncoding: Int): ShortArray {
        val dup = buffer.slice().order(ByteOrder.LITTLE_ENDIAN)
        return when (pcmEncoding) {
            AudioFormat.ENCODING_PCM_FLOAT -> {
                val count = dup.remaining() / 4
                val floats = dup.asFloatBuffer()
                ShortArray(count) { i ->
                    (floats.get(i).coerceIn(-1f, 1f) * 32767f).roundToInt().toShort()
                }
            }
            AudioFormat.ENCODING_PCM_8BIT -> {
                val count = dup.remaining()
                ShortArray(count) {
                    val unsigned = dup.get().toInt() and 0xFF
                    ((unsigned - 128) shl 8).toShort()
                }
            }
            else -> {
                val count = dup.remaining() / 2
                val shorts = dup.asShortBuffer()
                ShortArray(count) { i -> shorts.get(i) }
            }
        }
    }

    private fun normalizeChannelsAndSampleRate(
        src: ShortArray,
        srcChannels: Int,
        srcSampleRate: Int,
        startFrame: Int,
        endFrame: Int,
        dstChannels: Int,
        dstSampleRate: Int
    ): ShortArray {
        val frameCount = (endFrame - startFrame).coerceAtLeast(0)
        if (frameCount == 0) return ShortArray(0)

        // Step 1: Channel conversion (mono/stereo/surround -> 1 or 2 channels).
        val channelAdjusted = if (srcChannels == dstChannels) {
            val out = ShortArray(frameCount * dstChannels)
            System.arraycopy(src, startFrame * srcChannels, out, 0, out.size)
            out
        } else {
            val out = ShortArray(frameCount * dstChannels)
            for (f in 0 until frameCount) {
                val srcBase = (startFrame + f) * srcChannels
                if (dstChannels == 1) {
                    var sum = 0
                    for (c in 0 until srcChannels) {
                        sum += src[srcBase + c].toInt()
                    }
                    out[f] = (sum / srcChannels.coerceAtLeast(1)).coerceIn(-32768, 32767).toShort()
                } else {
                    val left = src[srcBase].toInt()
                    val right = if (srcChannels >= 2) src[srcBase + 1].toInt() else left
                    if (srcChannels > 2) {
                        var extraSum = 0
                        for (c in 2 until srcChannels) extraSum += src[srcBase + c].toInt()
                        val extraAvg = extraSum / (srcChannels - 2)
                        out[f * 2] = ((left * 0.7f + extraAvg * 0.3f).roundToInt()).coerceIn(-32768, 32767).toShort()
                        out[f * 2 + 1] = ((right * 0.7f + extraAvg * 0.3f).roundToInt()).coerceIn(-32768, 32767).toShort()
                    } else {
                        out[f * 2] = left.toShort()
                        out[f * 2 + 1] = right.toShort()
                    }
                }
            }
            out
        }

        // Step 2: Fast linear resampling only when source sample rate is unsupported by AAC encoder.
        if (srcSampleRate == dstSampleRate || srcSampleRate <= 0 || dstSampleRate <= 0) {
            return channelAdjusted
        }
        val ratio = srcSampleRate.toDouble() / dstSampleRate.toDouble()
        val outFrames = (frameCount.toDouble() / ratio).roundToInt().coerceAtLeast(1)
        val resampled = ShortArray(outFrames * dstChannels)
        for (i in 0 until outFrames) {
            val srcPos = i * ratio
            val idx0 = floor(srcPos).toInt().coerceIn(0, frameCount - 1)
            val idx1 = (idx0 + 1).coerceAtMost(frameCount - 1)
            val frac = (srcPos - idx0).toFloat()
            for (c in 0 until dstChannels) {
                val s0 = channelAdjusted[idx0 * dstChannels + c].toFloat()
                val s1 = channelAdjusted[idx1 * dstChannels + c].toFloat()
                resampled[i * dstChannels + c] = (s0 + (s1 - s0) * frac)
                    .roundToInt()
                    .coerceIn(-32768, 32767)
                    .toShort()
            }
        }
        return resampled
    }

    private data class RmsStats(val sumSquares: Double, val sampleCount: Long)

    private fun accumulateRms(buffer: ByteBuffer, pcmEncoding: Int): RmsStats {
        val dup = buffer.slice().order(ByteOrder.LITTLE_ENDIAN)
        var sumSq = 0.0
        var count = 0L
        when (pcmEncoding) {
            AudioFormat.ENCODING_PCM_FLOAT -> {
                val floats = dup.asFloatBuffer()
                val limit = floats.remaining()
                var i = 0
                while (i < limit) {
                    val sample = floats.get(i).toDouble().coerceIn(-1.0, 1.0)
                    sumSq += sample * sample
                    count++
                    i += 2
                }
            }
            AudioFormat.ENCODING_PCM_8BIT -> {
                val limit = dup.remaining()
                var i = 0
                while (i < limit) {
                    val sample = ((dup.get(i).toInt() and 0xFF) - 128) / 128.0
                    sumSq += sample * sample
                    count++
                    i += 2
                }
            }
            else -> {
                val shorts = dup.asShortBuffer()
                val limit = shorts.remaining()
                var i = 0
                while (i < limit) {
                    val sample = shorts.get(i).toDouble() / 32768.0
                    sumSq += sample * sample
                    count++
                    i += 2
                }
            }
        }
        return RmsStats(sumSquares = sumSq, sampleCount = count)
    }

    private fun normalizeWaveform(raw: FloatArray, trackId: Long, durationMs: Long): List<Float> {
        val sorted = raw.filter { it > 0f }.sorted()
        if (sorted.isEmpty()) {
            return fallbackWaveform(trackId, durationMs, raw.size)
        }
        val refIndex = ((sorted.size - 1) * 0.94f).roundToInt().coerceIn(0, sorted.lastIndex)
        val peak = sorted[refIndex].coerceAtLeast(0.001f)
        return raw.map { amp ->
            val ratio = (amp / peak).coerceIn(0f, 1f)
            // Soft dynamic curve keeps quiet intros visible and chorus peaks energetic.
            (0.14f + 0.86f * sqrt(ratio)).coerceIn(0.14f, 1f)
        }
    }

    private fun fallbackWaveform(trackId: Long, durationMs: Long, count: Int): List<Float> {
        val rng = Random(trackId xor (durationMs shl 7))
        return List(count) { idx ->
            val t = idx.toFloat() / count.coerceAtLeast(1).toFloat()
            val env = sin(t * Math.PI).toFloat().coerceIn(0.25f, 1f)
            val jitter = 0.35f + rng.nextFloat() * 0.65f
            (0.16f + 0.80f * env * jitter).coerceIn(0.16f, 0.96f)
        }
    }

    private class PcmByteFifo(initialCapacity: Int = 64 * 1024) {
        private var data = ByteArray(initialCapacity)
        private var head = 0
        private var tail = 0

        val size: Int get() = tail - head

        fun writeShortsLe(samples: ShortArray) {
            if (samples.isEmpty()) return
            val bytesNeeded = samples.size * 2
            ensureCapacity(bytesNeeded)
            for (s in samples) {
                val v = s.toInt()
                data[tail++] = (v and 0xFF).toByte()
                data[tail++] = ((v ushr 8) and 0xFF).toByte()
            }
        }

        fun readBytes(count: Int): ByteArray {
            val take = count.coerceIn(0, size)
            val out = ByteArray(take)
            System.arraycopy(data, head, out, 0, take)
            head += take
            if (head == tail) {
                head = 0
                tail = 0
            }
            return out
        }

        private fun ensureCapacity(extra: Int) {
            val currentSize = size
            if (tail + extra <= data.size) return
            if (currentSize + extra <= data.size) {
                System.arraycopy(data, head, data, 0, currentSize)
                head = 0
                tail = currentSize
                return
            }
            var newCap = data.size.coerceAtLeast(1024)
            while (newCap < currentSize + extra) {
                newCap *= 2
            }
            val grown = ByteArray(newCap)
            System.arraycopy(data, head, grown, 0, currentSize)
            data = grown
            head = 0
            tail = currentSize
        }
    }

    companion object {
        const val DEFAULT_BAR_COUNT = 72
        const val MIN_TRIM_DURATION_MS = 1_000L
        private const val WAVEFORM_TIMEOUT_US = 8_000L
        private const val CODEC_TIMEOUT_US = 10_000L
        private const val END_DECODE_MARGIN_US = 250_000L
        private const val MAX_EOS_DRAIN_RETRIES = 400
        private const val STITCH_FADE_MS = 12L
        private val SUPPORTED_AAC_SAMPLE_RATES = intArrayOf(
            8_000, 11_025, 12_000, 16_000, 22_050, 24_000, 32_000, 44_100, 48_000
        )
    }
}
