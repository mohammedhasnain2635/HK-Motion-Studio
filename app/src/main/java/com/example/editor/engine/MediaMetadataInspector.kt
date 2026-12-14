package com.example.editor.engine

import android.content.Context
import android.content.Intent
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import kotlin.math.abs
import kotlin.math.sin

data class InspectedMedia(
    val accessibleUri: String,
    val title: String,
    val isVideo: Boolean,
    val durationMs: Long,
    val hasAudio: Boolean,
    val width: Int,
    val height: Int,
    val waveformPeaks: List<Float>
)

data class BuiltInAudioTrack(
    val id: String,
    val title: String,
    val subtitle: String,
    val bpm: Int,
    val durationMs: Long,
    val uriString: String,
    val waveform: List<Float>,
    val category: String = "Beats"
)

object MediaMetadataInspector {

    suspend fun inspectAndPersistUri(context: Context, uri: Uri, forceImage: Boolean = false): InspectedMedia =
        withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            val accessibleUri = ensureAccessibleUri(context, uri)
            val parsedUri = Uri.parse(accessibleUri)

            val mimeType = runCatching { resolver.getType(parsedUri) }.getOrNull().orEmpty()
            val displayName = resolveDisplayName(context, parsedUri)

            if (forceImage || mimeType.startsWith("image/")) {
                return@withContext InspectedMedia(
                    accessibleUri = accessibleUri,
                    title = displayName.ifBlank { "Photo" },
                    isVideo = false,
                    durationMs = 4000L,
                    hasAudio = false,
                    width = 1080,
                    height = 1920,
                    waveformPeaks = emptyList()
                )
            }

            val retriever = MediaMetadataRetriever()
            var durationMs = 5000L
            var hasVideo = !mimeType.startsWith("audio/")
            var hasAudio = mimeType.startsWith("audio/")
            var width = 1080
            var height = 1920

            try {
                retriever.setDataSource(context, parsedUri)
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull()?.coerceAtLeast(500L) ?: 5000L
                val vFlag = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO)
                val aFlag = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)
                if (vFlag != null) hasVideo = vFlag.equals("yes", ignoreCase = true)
                if (aFlag != null) hasAudio = aFlag.equals("yes", ignoreCase = true)
                width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 1080
                height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 1920
            } catch (_: Exception) {
                // Keep sensible defaults if OEM retriever fails
            } finally {
                runCatching { retriever.release() }
            }

            val peaks = if (hasAudio) {
                extractWaveformPeaks(context, parsedUri, bars = 64)
            } else {
                emptyList()
            }

            InspectedMedia(
                accessibleUri = accessibleUri,
                title = displayName.ifBlank { if (hasVideo) "Video Clip" else "Audio Track" },
                isVideo = hasVideo,
                durationMs = durationMs,
                hasAudio = hasAudio,
                width = width,
                height = height,
                waveformPeaks = peaks
            )
        }

    private fun ensureAccessibleUri(context: Context, uri: Uri): String {
        if (uri.scheme == "file") return uri.toString()
        try {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
            return uri.toString()
        } catch (_: SecurityException) {
            // Photo Picker URIs on some OS versions cannot take persistable permissions;
            // copy safely into app-private media cache so offline projects never break across restarts.
            return copyToAppMediaCache(context, uri) ?: uri.toString()
        } catch (_: Exception) {
            return uri.toString()
        }
    }

    private fun copyToAppMediaCache(context: Context, uri: Uri): String? {
        return runCatching {
            val cacheDir = File(context.filesDir, "imported_media").apply { mkdirs() }
            val ext = context.contentResolver.getType(uri)?.substringAfter("/")?.substringBefore(";") ?: "bin"
            val dest = File(cacheDir, "media_${UUID.randomUUID()}.$ext")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output, bufferSize = 65536)
                }
            }
            Uri.fromFile(dest).toString()
        }.getOrNull()
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        if (uri.scheme == "file") return File(uri.path.orEmpty()).nameWithoutExtension
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) return cursor.getString(idx).substringBeforeLast(".")
                }
            }
        }
        return uri.lastPathSegment?.substringBeforeLast(".") ?: "Media"
    }

    suspend fun extractWaveformPeaks(context: Context, uri: Uri, bars: Int = 64): List<Float> =
        withContext(Dispatchers.IO) {
            val extractor = MediaExtractor()
            val rawAmplitudes = mutableListOf<Float>()
            var codec: MediaCodec? = null
            try {
                extractor.setDataSource(context, uri, null)
                var audioTrackIndex = -1
                var format: MediaFormat? = null
                for (i in 0 until extractor.trackCount) {
                    val f = extractor.getTrackFormat(i)
                    val mime = f.getString(MediaFormat.KEY_MIME).orEmpty()
                    if (mime.startsWith("audio/")) {
                        audioTrackIndex = i
                        format = f
                        break
                    }
                }
                if (audioTrackIndex == -1 || format == null) return@withContext emptyList()
                extractor.selectTrack(audioTrackIndex)
                val mime = format.getString(MediaFormat.KEY_MIME)!!
                codec = MediaCodec.createDecoderByType(mime)
                codec.configure(format, null, null, 0)
                codec.start()

                val bufferInfo = MediaCodec.BufferInfo()
                var sawInputEOS = false
                var sawOutputEOS = false
                var iterations = 0
                val maxIterations = 260 // Bounded for responsive UI extraction

                while (!sawOutputEOS && iterations < maxIterations) {
                    iterations++
                    if (!sawInputEOS) {
                        val inIdx = codec.dequeueInputBuffer(5_000)
                        if (inIdx >= 0) {
                            val inBuf = codec.getInputBuffer(inIdx) ?: continue
                            val sampleSize = extractor.readSampleData(inBuf, 0)
                            if (sampleSize < 0) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                sawInputEOS = true
                            } else {
                                codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }

                    val outIdx = codec.dequeueOutputBuffer(bufferInfo, 5_000)
                    if (outIdx >= 0) {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && bufferInfo.size > 0) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                            var peak = 0
                            var step = 0
                            while (shortBuf.hasRemaining()) {
                                val s = abs(shortBuf.get().toInt())
                                if (s > peak) peak = s
                                step++
                                if (step % 512 == 0) {
                                    rawAmplitudes.add((peak / 32768f).coerceIn(0.06f, 1f))
                                    peak = 0
                                }
                            }
                            if (peak > 0) rawAmplitudes.add((peak / 32768f).coerceIn(0.06f, 1f))
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            sawOutputEOS = true
                        }
                    }
                }
            } catch (_: Exception) {
                // Fallback gently if codec cannot decode exotic container
            } finally {
                runCatching { codec?.stop(); codec?.release() }
                runCatching { extractor.release() }
            }

            if (rawAmplitudes.isEmpty()) {
                return@withContext List(bars) { idx -> 0.25f + 0.45f * abs(sin(idx * 0.45)).toFloat() }
            }
            resamplePeaks(rawAmplitudes, bars)
        }

    private fun resamplePeaks(input: List<Float>, targetCount: Int): List<Float> {
        if (input.size <= targetCount) {
            return List(targetCount) { idx -> input[idx % input.size] }
        }
        val chunk = input.size.toFloat() / targetCount
        return List(targetCount) { idx ->
            val start = (idx * chunk).toInt()
            val end = ((idx + 1) * chunk).toInt().coerceAtMost(input.size)
            var maxVal = 0.08f
            for (i in start until end) {
                if (input[i] > maxVal) maxVal = input[i]
            }
            maxVal.coerceIn(0.08f, 1f)
        }
    }

    /**
     * Generates a rich offline library of 23 genuine PCM WAV sound effects & beats
     * across Transitions, Funny/Comedy, Cartoon/Animated, and Offline Beats —
     * directly playable in preview and exportable in Media3 MP4s.
     */
    suspend fun ensureBuiltInStarterAudio(context: Context): List<BuiltInAudioTrack> = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "studio_audio").apply { mkdirs() }
        data class SoundSpec(
            val id: String,
            val title: String,
            val subtitle: String,
            val category: String,
            val durationMs: Long,
            val bpm: Int = 100
        )
        val specs = listOf(
            // 1. Transitions
            SoundSpec("sfx_trans_whoosh", "Cinema Air Whoosh", "Transition • Smooth wind sweep", "Transitions", 1100L),
            SoundSpec("sfx_trans_bass_drop", "Sub Bass Drop", "Transition • Heavy 808 movie impact", "Transitions", 1400L),
            SoundSpec("sfx_trans_whip", "Fast Whip Swish", "Transition • Quick whip-pan cut", "Transitions", 650L),
            SoundSpec("sfx_trans_shutter", "Camera Flash Click", "Transition • Photo flash double click", "Transitions", 550L),
            SoundSpec("sfx_trans_glitch", "Cyber Glitch Zap", "Transition • Digital RGB cut", "Transitions", 700L),
            SoundSpec("sfx_trans_riser", "Cinema Tension Riser", "Transition • Dramatic build-up sweep", "Transitions", 2200L),
            // 2. Funny & Comedy
            SoundSpec("sfx_funny_boing", "Comic Spring Boing", "Funny • Bouncy cartoon punchline", "Funny", 950L),
            SoundSpec("sfx_funny_wahwah", "Sad Comedy Wah-Wah", "Funny • Fail moment slide brass", "Funny", 1900L),
            SoundSpec("sfx_funny_bonk", "Comedy Wood Bonk", "Funny • Playful meme knock", "Funny", 500L),
            SoundSpec("sfx_funny_scratch", "DJ Record Scratch", "Funny • Sudden freeze-frame stop", "Funny", 750L),
            SoundSpec("sfx_funny_honk", "Clown Meme Honk", "Funny • Double comedy horn", "Funny", 700L),
            SoundSpec("sfx_funny_ding", "Game Show Bell Ding", "Funny • Bright correct answer chime", "Funny", 1100L),
            // 3. Cartoon & Animated
            SoundSpec("sfx_toon_zip", "Cartoon Zip Dash", "Cartoon • Fast character run zip", "Cartoon", 600L),
            SoundSpec("sfx_toon_whistle", "Slide Whistle Up-Down", "Cartoon • Animated jump glide", "Cartoon", 1100L),
            SoundSpec("sfx_toon_pop", "Triple Bubble Pop", "Cartoon • 3x cute water bubble pops", "Cartoon", 700L),
            SoundSpec("sfx_toon_coin", "Arcade Coin Power-Up", "Cartoon • Retro 8-bit ding-ding", "Cartoon", 750L),
            SoundSpec("sfx_toon_magic", "Magic Sparkle Wand", "Cartoon • Fairy shimmer arpeggio", "Cartoon", 1300L),
            SoundSpec("sfx_toon_laser", "Sci-Fi Raygun Zap", "Cartoon • Animated laser beam", "Cartoon", 650L),
            // 4. Offline Music Beats
            SoundSpec("hk_obsidian_pulse", "Obsidian Pulse (120 BPM)", "Beats • 120 BPM Electronic Cut", "Beats", 12_000L, 120),
            SoundSpec("hk_delhi_lofi", "Delhi Night Lo-Fi (88 BPM)", "Beats • 88 BPM Chill Vlog", "Beats", 12_000L, 88),
            SoundSpec("hk_cinema_riser", "Cinema Sub Score (100 BPM)", "Beats • 100 BPM Trailer Pulse", "Beats", 12_000L, 100),
            SoundSpec("hk_desi_dhol", "Desi Dhol Groove (108 BPM)", "Beats • 108 BPM Folk Rhythm", "Beats", 12_000L, 108),
            SoundSpec("hk_royal_anthem", "Royal Gold Anthem (116 BPM)", "Beats • 116 BPM Heroic Theme", "Beats", 12_000L, 116),
            // 5. Category Studio Soundscapes (Islamic, Movie, Vlog, Technical, Education, News)
            SoundSpec("sfx_islamic_oud_drone", "Islamic Spiritual Oud Pad", "Islamic • Calm Bayan & Naat bed", "Islamic", 10_000L, 76),
            SoundSpec("sfx_islamic_daf_rhythm", "Daf Frame Drum Rhythm", "Islamic • Traditional gentle Daf", "Islamic", 8_000L, 92),
            SoundSpec("sfx_movie_epic_boom", "Movie Trailer Brass Boom", "Movie • Deep theatrical horn impact", "Movie", 2_800L, 90),
            SoundSpec("sfx_vlog_pop_whoosh", "Vlog Clean Pop Swish", "Vlog • Upbeat lifestyle transition", "Vlog", 900L, 110),
            SoundSpec("sfx_tech_cyber_click", "Tech HUD Telemetry Ping", "Technical • Clean UI beep & pulse", "Technical", 1_600L, 124),
            SoundSpec("sfx_edu_study_acoustic", "Study Warm Chime Loop", "Education • Calm focus explainer bed", "Education", 9_000L, 84),
            SoundSpec("sfx_news_breaking_alert", "Breaking News Stinger", "News • Urgent broadcast bulletin chime", "News", 2_400L, 128),
            SoundSpec("sfx_news_ticker_bed", "Newsroom Live Pulse Bed", "News • Continuous anchor desk bed", "News", 10_000L, 120)
        )

        specs.map { spec ->
            val wavFile = File(dir, "${spec.id}_v2.wav")
            if (!wavFile.exists() || wavFile.length() < 512L) {
                writeSynthesizedAudioWav(wavFile, spec.id, spec.durationMs, spec.bpm)
            }
            val peaks = computePreviewWaveform(spec.id, spec.category, spec.bpm)
            BuiltInAudioTrack(
                id = spec.id,
                title = spec.title,
                subtitle = spec.subtitle,
                bpm = spec.bpm,
                durationMs = spec.durationMs,
                uriString = Uri.fromFile(wavFile).toString(),
                waveform = peaks,
                category = spec.category
            )
        }
    }

    private fun computePreviewWaveform(id: String, category: String, bpm: Int): List<Float> =
        List(48) { idx ->
            val p = idx / 47f
            when {
                id == "sfx_trans_riser" -> (0.12f + 0.85f * p * p).coerceIn(0.1f, 1f)
                id == "sfx_trans_bass_drop" -> (0.98f * (1f - p * 0.72f)).coerceIn(0.12f, 1f)
                category == "Funny" || category == "Cartoon" ->
                    (0.25f + 0.68f * abs(sin(idx * 0.65f + id.hashCode()))).coerceIn(0.15f, 1f)
                category == "Transitions" ->
                    (0.18f + 0.78f * sin(p * Math.PI).toFloat()).coerceIn(0.12f, 1f)
                else -> {
                    val beatPhase = ((idx * bpm / 60f) % 4f)
                    if (beatPhase < 0.8f) 0.92f else 0.28f + 0.35f * abs(sin(idx * 0.6 + id.hashCode())).toFloat()
                }
            }
        }

    private fun writeSynthesizedAudioWav(outFile: File, id: String, durationMs: Long, bpm: Int) {
        val sampleRate = 22050
        val totalSamples = ((durationMs / 1000.0) * sampleRate).toInt().coerceAtLeast(1000)
        val dataSize = totalSamples * 2
        val durSec = durationMs / 1000.0
        val beatSamples = (sampleRate * 60.0 / bpm.coerceAtLeast(60)).toInt().coerceAtLeast(1)

        FileOutputStream(outFile).use { fos ->
            val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
            header.put("RIFF".toByteArray())
            header.putInt(36 + dataSize)
            header.put("WAVE".toByteArray())
            header.put("fmt ".toByteArray())
            header.putInt(16)
            header.putShort(1) // PCM
            header.putShort(1) // Mono
            header.putInt(sampleRate)
            header.putInt(sampleRate * 2)
            header.putShort(2)
            header.putShort(16)
            header.put("data".toByteArray())
            header.putInt(dataSize)
            fos.write(header.array())

            val pcm = ByteBuffer.allocate(totalSamples * 2).order(ByteOrder.LITTLE_ENDIAN)
            var noiseState = 0.0
            var phase = 0.0
            val rng = java.util.Random(id.hashCode().toLong())

            for (i in 0 until totalSamples) {
                val t = i.toDouble() / sampleRate
                val p = i.toDouble() / totalSamples
                val white = rng.nextDouble() * 2.0 - 1.0
                noiseState = noiseState * 0.65 + white * 0.35

                val raw: Double = when (id) {
                    "sfx_trans_whoosh" -> {
                        val env = sin(p * Math.PI)
                        val body = sin(2.0 * Math.PI * (90.0 + 180.0 * env) * t) * 0.28
                        (noiseState * 0.85 + body) * env
                    }
                    "sfx_trans_bass_drop" -> {
                        val freq = 165.0 * Math.pow(0.21, p)
                        phase += 2.0 * Math.PI * freq / sampleRate
                        val env = Math.exp(-p * 3.2)
                        (sin(phase) * 0.82 + sin(phase * 2.0) * 0.25) * env
                    }
                    "sfx_trans_whip" -> {
                        val freq = 180.0 + 1350.0 * sin(p * Math.PI)
                        phase += 2.0 * Math.PI * freq / sampleRate
                        val env = sin(p * Math.PI)
                        (sin(phase) * 0.52 + noiseState * 0.55) * env
                    }
                    "sfx_trans_shutter" -> {
                        val c1 = if (t < 0.045) Math.exp(-t * 95.0) * (white * 0.7 + sin(2 * Math.PI * 1800 * t) * 0.3) else 0.0
                        val t2 = t - 0.14
                        val c2 = if (t2 in 0.0..0.06) Math.exp(-t2 * 90.0) * (white * 0.75 + sin(2 * Math.PI * 2200 * t2) * 0.35) else 0.0
                        c1 + c2
                    }
                    "sfx_trans_glitch" -> {
                        val step = ((p * 14.0).toInt() % 3)
                        val freq = if (step == 0) 880.0 else if (step == 1) 220.0 else 1320.0
                        val sq = if (sin(2.0 * Math.PI * freq * t) >= 0) 0.55 else -0.55
                        (sq + white * 0.35) * (1.0 - p * 0.5)
                    }
                    "sfx_trans_riser" -> {
                        val freq = 95.0 * Math.pow(8.5, p)
                        phase += 2.0 * Math.PI * freq / sampleRate
                        val env = p * p
                        (sin(phase) * 0.65 + noiseState * 0.35) * env
                    }
                    "sfx_funny_boing" -> {
                        val freq = 230.0 + 210.0 * p + 62.0 * sin(2.0 * Math.PI * 15.0 * t)
                        phase += 2.0 * Math.PI * freq / sampleRate
                        sin(phase) * Math.exp(-p * 2.2) * 0.85
                    }
                    "sfx_funny_wahwah" -> {
                        val noteFreq = when {
                            p < 0.22 -> 311.13
                            p < 0.44 -> 293.66
                            p < 0.66 -> 277.18
                            else -> 261.63 * (1.0 - (p - 0.66) * 0.16)
                        }
                        val vibrato = if (p > 0.66) 1.0 + 0.03 * sin(2.0 * Math.PI * 6.5 * t) else 1.0
                        phase += 2.0 * Math.PI * noteFreq * vibrato / sampleRate
                        val brass = (sin(phase) * 0.6 + sin(phase * 2.0) * 0.35 + sin(phase * 3.0) * 0.2)
                        brass * Math.min(1.0, (1.0 - p) * 3.0) * 0.82
                    }
                    "sfx_funny_bonk" -> {
                        val freq = 140.0 + 440.0 * Math.exp(-t * 28.0)
                        phase += 2.0 * Math.PI * freq / sampleRate
                        sin(phase) * Math.exp(-p * 5.2) * 0.9
                    }
                    "sfx_funny_scratch" -> {
                        val burst = sin(2.0 * Math.PI * 6.5 * t)
                        val freq = 420.0 + 680.0 * burst
                        phase += 2.0 * Math.PI * freq / sampleRate
                        (sin(phase) * 0.5 + white * 0.25) * (1.0 - p * 0.4)
                    }
                    "sfx_funny_honk" -> {
                        val on = (p in 0.02..0.34) || (p in 0.44..0.88)
                        if (on) {
                            val f1 = 295.0
                            val f2 = 340.0
                            (sin(2 * Math.PI * f1 * t) * 0.5 + sin(2 * Math.PI * f2 * t) * 0.5 + sin(2 * Math.PI * f1 * 2 * t) * 0.28) * 0.82
                        } else 0.0
                    }
                    "sfx_funny_ding" -> {
                        val bell = sin(2 * Math.PI * 1046.5 * t) * 0.5 +
                            sin(2 * Math.PI * 1318.5 * t) * 0.3 +
                            sin(2 * Math.PI * 1568.0 * t) * 0.25
                        bell * Math.exp(-p * 3.8)
                    }
                    "sfx_toon_zip" -> {
                        val freq = 320.0 * Math.pow(7.5, p)
                        phase += 2.0 * Math.PI * freq / sampleRate
                        sin(phase) * sin(p * Math.PI) * 0.85
                    }
                    "sfx_toon_whistle" -> {
                        val arch = sin(p * Math.PI)
                        val freq = 440.0 + 1380.0 * arch
                        phase += 2.0 * Math.PI * freq / sampleRate
                        sin(phase) * 0.82
                    }
                    "sfx_toon_pop" -> {
                        val popTime = when {
                            t < 0.18 -> t
                            t in 0.20..0.38 -> t - 0.20
                            t in 0.40..0.60 -> t - 0.40
                            else -> -1.0
                        }
                        if (popTime >= 0.0 && popTime < 0.09) {
                            val freq = 340.0 + 1250.0 * (popTime / 0.09)
                            sin(2 * Math.PI * freq * popTime) * Math.exp(-popTime * 38.0) * 0.9
                        } else 0.0
                    }
                    "sfx_toon_coin" -> {
                        val freq = if (p < 0.26) 987.77 else 1318.51
                        val tone = sin(2 * Math.PI * freq * t) * 0.65 +
                            (if (sin(2 * Math.PI * freq * t) >= 0) 0.22 else -0.22)
                        tone * Math.exp(-Math.max(0.0, p - 0.26) * 4.5)
                    }
                    "sfx_toon_magic" -> {
                        val notes = doubleArrayOf(523.25, 659.25, 783.99, 1046.5, 1318.51, 1567.98, 2093.0)
                        val idxNote = (p * notes.size).toInt().coerceIn(0, notes.lastIndex)
                        val f = notes[idxNote]
                        (sin(2 * Math.PI * f * t) * 0.6 + sin(2 * Math.PI * f * 2.0 * t) * 0.25) * (1.0 - p * 0.35)
                    }
                    "sfx_toon_laser" -> {
                        val freq = 2200.0 * Math.pow(0.07, p)
                        phase += 2.0 * Math.PI * freq / sampleRate
                        sin(phase) * (1.0 - p * 0.5) * 0.85
                    }
                    "hk_desi_dhol" -> {
                        val posInBeat = (i % beatSamples).toDouble() / beatSamples
                        val isOddBeat = (i / beatSamples) % 2 == 1
                        val dholLow = sin(2.0 * Math.PI * (78.0 + 115.0 * Math.exp(-posInBeat * 10.0)) * t) * Math.exp(-posInBeat * 7.5) * 0.68
                        val chaati = if (isOddBeat || (posInBeat in 0.48..0.62)) {
                            sin(2.0 * Math.PI * 410.0 * t) * Math.exp(-((posInBeat % 0.5) * 18.0)) * 0.34
                        } else 0.0
                        dholLow + chaati + sin(2.0 * Math.PI * 146.83 * t) * 0.16
                    }
                    "hk_royal_anthem" -> {
                        val posInBeat = (i % beatSamples).toDouble() / beatSamples
                        val kickEnv = Math.exp(-posInBeat * 8.0)
                        val kick = sin(2.0 * Math.PI * (55.0 + 85.0 * kickEnv) * t) * kickEnv * 0.55
                        val chordBase = when ((i / (beatSamples * 4)) % 4) {
                            0 -> 130.81
                            1 -> 146.83
                            2 -> 164.81
                            else -> 196.00
                        }
                        val pad = (sin(2 * Math.PI * chordBase * t) + sin(2 * Math.PI * chordBase * 1.5 * t) * 0.5 + sin(2 * Math.PI * chordBase * 2.0 * t) * 0.35) * 0.22
                        kick + pad
                    }
                    "sfx_islamic_oud_drone" -> {
                        val hijaz = doubleArrayOf(146.83, 155.56, 196.00, 220.00)
                        val note = hijaz[(i / (sampleRate * 2)) % hijaz.size]
                        val drone = sin(2.0 * Math.PI * 73.42 * t) * 0.30
                        val pluckEnv = Math.exp(-((t % 2.0) * 1.4))
                        val melody = (sin(2.0 * Math.PI * note * t) + sin(2.0 * Math.PI * note * 2.0 * t) * 0.32) * pluckEnv * 0.38
                        drone + melody
                    }
                    "sfx_islamic_daf_rhythm" -> {
                        val posInBeat = (i % beatSamples).toDouble() / beatSamples
                        val dum = if ((i / beatSamples) % 2 == 0) {
                            sin(2.0 * Math.PI * (92.0 * Math.exp(-posInBeat * 4.0) + 60.0) * t) * Math.exp(-posInBeat * 8.0) * 0.65
                        } else 0.0
                        val tak = sin(2.0 * Math.PI * 340.0 * t) * Math.exp(-((posInBeat - 0.5).coerceAtLeast(0.0) * 22.0)) * 0.28
                        val jingle = if (posInBeat > 0.45 && posInBeat < 0.60) white * 0.14 else 0.0
                        dum + tak + jingle
                    }
                    "sfx_movie_epic_boom" -> {
                        val sub = sin(2.0 * Math.PI * (52.0 - 16.0 * p) * t) * Math.exp(-p * 2.4) * 0.72
                        val brass = (sin(2.0 * Math.PI * 110.0 * t) * 0.5 + sin(2.0 * Math.PI * 165.0 * t) * 0.35) * Math.exp(-p * 1.4) * 0.45
                        sub + brass
                    }
                    "sfx_vlog_pop_whoosh" -> {
                        val env = sin(p * Math.PI)
                        val sweep = sin(2.0 * Math.PI * (340.0 + 980.0 * p) * t) * 0.45
                        (sweep + noiseState * 0.35) * env
                    }
                    "sfx_tech_cyber_click" -> {
                        val step = (p * 6.0).toInt()
                        val local = (p * 6.0) - step
                        val f = 780.0 + (step % 3) * 440.0
                        sin(2.0 * Math.PI * f * t) * Math.exp(-local * 11.0) * 0.75
                    }
                    "sfx_edu_study_acoustic" -> {
                        val arp = doubleArrayOf(261.63, 329.63, 392.00, 523.25)
                        val note = arp[(i / (sampleRate / 2)) % arp.size]
                        val env = Math.exp(-((t % 0.5) * 3.5))
                        (sin(2.0 * Math.PI * note * t) * 0.5 + sin(2.0 * Math.PI * (note * 0.5) * t) * 0.25) * env * 0.65
                    }
                    "sfx_news_breaking_alert" -> {
                        val notes = doubleArrayOf(587.33, 880.00, 1174.66, 880.00)
                        val idxNote = (p * 4.0).toInt().coerceIn(0, 3)
                        val env = Math.exp(-(((p * 4.0) - idxNote) * 3.2))
                        val f = notes[idxNote]
                        (sin(2.0 * Math.PI * f * t) * 0.58 + sin(2.0 * Math.PI * f * 2.0 * t) * 0.24) * env + noiseState * 0.12
                    }
                    "sfx_news_ticker_bed" -> {
                        val posInBeat = (i % (beatSamples / 2)).toDouble() / (beatSamples / 2)
                        val tick = Math.exp(-posInBeat * 14.0)
                        val synth = sin(2.0 * Math.PI * 196.0 * t) * 0.25 + sin(2.0 * Math.PI * 293.66 * t) * 0.18
                        (sin(2.0 * Math.PI * 110.0 * t) * 0.45 * tick) + synth * 0.55
                    }
                    else -> {
                        val posInBeat = (i % beatSamples).toDouble() / beatSamples
                        val kickEnv = Math.exp(-posInBeat * 8.0)
                        val kick = sin(2.0 * Math.PI * (55.0 + 90.0 * kickEnv) * t) * kickEnv * 0.55
                        val baseFreq = when (id) {
                            "hk_obsidian_pulse" -> 110.0
                            "hk_delhi_lofi" -> 146.83
                            else -> 82.41
                        }
                        val padFreq = baseFreq * if ((i / (beatSamples * 4)) % 2 == 0) 1.0 else 1.25
                        val pad = (sin(2.0 * Math.PI * padFreq * t) + 0.4 * sin(2.0 * Math.PI * padFreq * 1.5 * t)) * 0.22
                        kick + pad
                    }
                }

                // Soft attack/release fade on short SFX to avoid clicks
                val fadeIn = (i / (sampleRate * 0.01)).coerceIn(0.0, 1.0)
                val fadeOut = ((totalSamples - i) / (sampleRate * (if (durSec < 3.0) 0.03 else 0.15))).coerceIn(0.0, 1.0)
                val sample = ((raw * fadeIn * fadeOut).coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
                pcm.putShort(sample)
            }
            fos.write(pcm.array())
        }
    }
}
