package com.example.game

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.SoundPool
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

enum class MusicTheme {
    MENU,
    COMBAT,
    BOSS,
}

class GameSoundPlayer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val musicLock = Any()

    @Volatile
    private var appContext: Context? = null

    @Volatile
    var sfxEnabled: Boolean = true

    @Volatile
    var musicEnabled: Boolean = true

    @Volatile
    var musicVolume: Float = 0.85f

    @Volatile
    var sfxVolume: Float = 0.90f

    @Volatile
    private var currentTheme: MusicTheme = MusicTheme.MENU

    @Volatile
    private var isAppForeground: Boolean = true

    private var mediaPlayer: MediaPlayer? = null
    private var soundPool: SoundPool? = null

    private var sfxSwordSlashId: Int = 0
    private var sfxWeaponBreakId: Int = 0
    private var sfxMonsterRoarId: Int = 0
    private var sfxRageUpId: Int = 0
    private var sfxUiOpenId: Int = 0
    private var sfxUiCloseId: Int = 0
    private var sfxSwordClashId: Int = 0
    private var sfxArmorImpactId: Int = 0
    private var sfxBloodSplatterId: Int = 0
    private var sfxMagicTwinkleId: Int = 0
    private var sfxHealingMagicId: Int = 0
    private var daggerFragIds: IntArray = IntArray(0)
    private var daggerFragIndex: Int = 0
    private var swordSliceIds: IntArray = IntArray(0)
    private var swordSliceIndex: Int = 0
    private var violentSlashIds: IntArray = IntArray(0)
    private var violentSlashIndex: Int = 0
    private var fireMagicIds: IntArray = IntArray(0)
    private var fireMagicIndex: Int = 0
    private var icedMagicIds: IntArray = IntArray(0)
    private var icedMagicIndex: Int = 0

    @Volatile
    private var lastRoarAtMs: Long = 0L

    @Volatile
    private var lastWeaponBreakAtMs: Long = 0L

    @Volatile
    private var lastDaggerHitAtMs: Long = 0L

    fun init(context: Context) {
        synchronized(musicLock) {
            if (appContext == null) {
                val ctx = context.applicationContext
                appContext = ctx
                initSoundPool(ctx)
            }
        }
        if (musicEnabled && isAppForeground) {
            startMusicLoopIfNeeded()
        }
    }

    private fun initSoundPool(ctx: Context) {
        try {
            val sp = SoundPool.Builder()
                .setMaxStreams(10)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .build()
            sfxSwordSlashId = sp.load(ctx, R.raw.sfx_sword_slash, 1)
            sfxWeaponBreakId = sp.load(ctx, R.raw.sfx_weapon_break, 1)
            sfxMonsterRoarId = sp.load(ctx, R.raw.sfx_monster_roar, 1)
            sfxRageUpId = sp.load(ctx, R.raw.sfx_rage_up, 1)
            sfxUiOpenId = sp.load(ctx, R.raw.sfx_ui_open, 1)
            sfxUiCloseId = sp.load(ctx, R.raw.sfx_ui_close, 1)
            sfxSwordClashId = sp.load(ctx, R.raw.sfx_sword_clash, 1)
            sfxArmorImpactId = sp.load(ctx, R.raw.sfx_armor_impact, 1)
            sfxBloodSplatterId = sp.load(ctx, R.raw.sfx_blood_splatter, 1)
            sfxMagicTwinkleId = sp.load(ctx, R.raw.sfx_magic_twinkle, 1)
            sfxHealingMagicId = sp.load(ctx, R.raw.sfx_healing_magic, 1)

            daggerFragIds = intArrayOf(
                sp.load(ctx, R.raw.sfx_dagger_hit_1, 1),
                sp.load(ctx, R.raw.sfx_dagger_hit_2, 1),
                sp.load(ctx, R.raw.sfx_dagger_hit_3, 1),
            )
            swordSliceIds = intArrayOf(
                sp.load(ctx, R.raw.sfx_sword_slice_1, 1),
                sp.load(ctx, R.raw.sfx_sword_slice_2, 1),
            )
            violentSlashIds = intArrayOf(
                sp.load(ctx, R.raw.sfx_violent_slash_1, 1),
                sp.load(ctx, R.raw.sfx_violent_slash_2, 1),
                sp.load(ctx, R.raw.sfx_violent_slash_3, 1),
            )
            fireMagicIds = intArrayOf(
                sp.load(ctx, R.raw.sfx_fire_magic_1, 1),
                sp.load(ctx, R.raw.sfx_fire_magic_2, 1),
                sp.load(ctx, R.raw.sfx_fire_magic_3, 1),
            )
            icedMagicIds = intArrayOf(
                sp.load(ctx, R.raw.sfx_iced_magic_1, 1),
                sp.load(ctx, R.raw.sfx_iced_magic_2, 1),
                sp.load(ctx, R.raw.sfx_iced_magic_3, 1),
            )
            soundPool = sp
        } catch (_: Throwable) {
            soundPool = null
        }
    }

    fun setMusicTheme(theme: MusicTheme) {
        currentTheme = theme
        synchronized(musicLock) {
            val vol = volumeForTheme(theme)
            try {
                mediaPlayer?.setVolume(vol, vol)
            } catch (_: Throwable) {
            }
        }
    }

    fun setAppForeground(foreground: Boolean) {
        isAppForeground = foreground
        if (foreground && musicEnabled) {
            startMusicLoopIfNeeded()
        } else if (!foreground) {
            pauseMusicLoop()
        }
    }

    fun updateMusicEnabled(enabled: Boolean) {
        musicEnabled = enabled
        if (enabled && isAppForeground) {
            startMusicLoopIfNeeded()
        } else {
            pauseMusicLoop()
        }
    }

    fun updateMusicVolume(volume: Float) {
        musicVolume = volume.coerceIn(0f, 1f)
        synchronized(musicLock) {
            val vol = volumeForTheme(currentTheme)
            try {
                mediaPlayer?.setVolume(vol, vol)
            } catch (_: Throwable) {
            }
        }
    }

    fun updateSfxVolume(volume: Float) {
        sfxVolume = volume.coerceIn(0f, 1f)
    }

    fun startMusicLoopIfNeeded() {
        if (!musicEnabled || !isAppForeground) return
        val ctx = appContext ?: return
        synchronized(musicLock) {
            if (!musicEnabled || !isAppForeground) return
            try {
                var player = mediaPlayer
                if (player == null) {
                    val afd = ctx.resources.openRawResourceFd(R.raw.bgm_mysterious_pass)
                    if (afd != null) {
                        player = MediaPlayer().apply {
                            setAudioAttributes(
                                AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_GAME)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                    .build()
                            )
                            setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                            isLooping = true
                            prepare()
                        }
                        afd.close()
                        val vol = volumeForTheme(currentTheme)
                        player.setVolume(vol, vol)
                        mediaPlayer = player
                    }
                }
                if (player != null && !player.isPlaying) {
                    val vol = volumeForTheme(currentTheme)
                    player.setVolume(vol, vol)
                    player.start()
                }
            } catch (_: Throwable) {
                // Safe no-op in headless/test environments
            }
        }
    }

    private fun pauseMusicLoop() {
        synchronized(musicLock) {
            try {
                if (mediaPlayer?.isPlaying == true) {
                    mediaPlayer?.pause()
                }
            } catch (_: Throwable) {
            }
        }
    }

    fun stopMusicLoop() {
        synchronized(musicLock) {
            try {
                mediaPlayer?.stop()
            } catch (_: Throwable) {
            }
            try {
                mediaPlayer?.release()
            } catch (_: Throwable) {
            }
            mediaPlayer = null
        }
    }

    fun releaseAll() {
        stopMusicLoop()
        synchronized(musicLock) {
            try {
                soundPool?.release()
            } catch (_: Throwable) {
            }
            soundPool = null
        }
    }

    private fun volumeForTheme(theme: MusicTheme): Float {
        val base = when (theme) {
            MusicTheme.MENU -> 0.44f
            MusicTheme.COMBAT -> 0.54f
            MusicTheme.BOSS -> 0.64f
        }
        return (base * musicVolume).coerceIn(0f, 1f)
    }

    private fun playSample(sampleId: Int, volume: Float = 0.72f, rate: Float = 1.0f): Boolean {
        if (!sfxEnabled || sampleId == 0 || sfxVolume <= 0.01f) return false
        val sp = soundPool ?: return false
        val scaledVol = (volume * sfxVolume).coerceIn(0f, 1f)
        return try {
            sp.play(sampleId, scaledVol, scaledVol, 1, 0, rate)
            true
        } catch (_: Throwable) {
            false
        }
    }

    // --- SOUND EFFECTS ---
    fun playUiOpen() {
        if (!playSample(sfxUiOpenId, volume = 0.65f)) {
            if (sfxEnabled) playSweep(480f, 760f, 65, 0.16f)
        }
    }

    fun playUiClose() {
        if (!playSample(sfxUiCloseId, volume = 0.65f)) {
            if (sfxEnabled) playSweep(640f, 360f, 65, 0.16f)
        }
    }

    fun playSwordSwing(comboStep: Int) {
        if (!sfxEnabled) return
        val rate = 0.94f + (comboStep % 3) * 0.06f
        // Try slicing sounds or violent slashes
        if (comboStep % 2 == 0 && swordSliceIds.isNotEmpty()) {
            val id = swordSliceIds[swordSliceIndex % swordSliceIds.size]
            swordSliceIndex = (swordSliceIndex + 1) % swordSliceIds.size
            if (playSample(id, volume = 0.72f, rate = rate)) return
        } else if (violentSlashIds.isNotEmpty()) {
            val id = violentSlashIds[violentSlashIndex % violentSlashIds.size]
            violentSlashIndex = (violentSlashIndex + 1) % violentSlashIds.size
            if (playSample(id, volume = 0.76f, rate = rate)) return
        }
        if (!playSample(sfxSwordSlashId, volume = 0.68f, rate = rate)) {
            val base = 460f + comboStep * 110f
            playSweep(startHz = base, endHz = base * 0.42f, durationMs = 70, amplitude = 0.20f)
        }
    }

    fun playSpinSlash() {
        if (!sfxEnabled) return
        if (violentSlashIds.isNotEmpty()) {
            val id = violentSlashIds[violentSlashIndex % violentSlashIds.size]
            violentSlashIndex = (violentSlashIndex + 1) % violentSlashIds.size
            if (playSample(id, volume = 0.85f, rate = 0.9f)) return
        }
        if (!playSample(sfxSwordSlashId, volume = 0.85f, rate = 0.82f)) {
            playSweep(startHz = 340f, endHz = 920f, durationMs = 125, amplitude = 0.26f)
        }
    }

    fun playEnemyHit(isCrit: Boolean = false) {
        if (!sfxEnabled) return
        val now = System.currentTimeMillis()
        if (now - lastDaggerHitAtMs < 65L) return
        lastDaggerHitAtMs = now

        if (isCrit && sfxSwordClashId != 0) {
            if (playSample(sfxSwordClashId, volume = 0.80f, rate = 1.05f)) return
        }
        if (!isCrit && sfxArmorImpactId != 0 && (Math.random() < 0.4)) {
            if (playSample(sfxArmorImpactId, volume = 0.70f, rate = 1.0f)) return
        }

        if (daggerFragIds.isNotEmpty()) {
            val id = daggerFragIds[daggerFragIndex % daggerFragIds.size]
            daggerFragIndex = (daggerFragIndex + 1) % daggerFragIds.size
            val rate = if (isCrit) 1.12f else 0.96f
            if (playSample(id, volume = if (isCrit) 0.72f else 0.56f, rate = rate)) return
        }
        val start = if (isCrit) 480f else 290f
        val end = if (isCrit) 190f else 115f
        playSweep(startHz = start, endHz = end, durationMs = 55, amplitude = 0.22f)
    }

    fun playStatusEffectSound(statusType: String) {
        if (!sfxEnabled) return
        when (statusType.lowercase()) {
            "poison", "toxic", "ice" -> {
                if (icedMagicIds.isNotEmpty()) {
                    val id = icedMagicIds[icedMagicIndex % icedMagicIds.size]
                    icedMagicIndex = (icedMagicIndex + 1) % icedMagicIds.size
                    playSample(id, volume = 0.75f, rate = 1.0f)
                }
            }
            "burn", "fire" -> {
                if (fireMagicIds.isNotEmpty()) {
                    val id = fireMagicIds[fireMagicIndex % fireMagicIds.size]
                    fireMagicIndex = (fireMagicIndex + 1) % fireMagicIds.size
                    playSample(id, volume = 0.75f, rate = 1.0f)
                }
            }
            "bleed" -> {
                if (sfxBloodSplatterId != 0) {
                    playSample(sfxBloodSplatterId, volume = 0.78f, rate = 1.0f)
                }
            }
            "curse" -> {
                if (sfxMagicTwinkleId != 0) {
                    playSample(sfxMagicTwinkleId, volume = 0.75f, rate = 1.0f)
                }
            }
            "ward", "heal" -> {
                if (sfxHealingMagicId != 0) {
                    playSample(sfxHealingMagicId, volume = 0.78f, rate = 1.0f)
                }
            }
        }
    }

    fun playWeaponBreak() {
        if (!sfxEnabled) return
        val now = System.currentTimeMillis()
        if (now - lastWeaponBreakAtMs < 350L) return
        lastWeaponBreakAtMs = now
        if (!playSample(sfxWeaponBreakId, volume = 0.75f, rate = 1.0f)) {
            playSweep(startHz = 540f, endHz = 140f, durationMs = 120, amplitude = 0.24f)
        }
    }

    fun playRageUp() {
        if (!sfxEnabled) return
        if (!playSample(sfxRageUpId, volume = 0.78f, rate = 1.0f)) {
            playSweep(startHz = 320f, endHz = 880f, durationMs = 180, amplitude = 0.24f)
        }
    }

    fun playMonsterRoar(force: Boolean = false) {
        if (!sfxEnabled) return
        val now = System.currentTimeMillis()
        val cooldownMs = if (force) 3500L else 9000L
        if (now - lastRoarAtMs < cooldownMs) return
        lastRoarAtMs = now
        if (!playSample(sfxMonsterRoarId, volume = 0.76f, rate = 1.0f)) {
            scope.launch {
                playToneBlocking(160f, 120f, 130, 0.28f)
                playToneBlocking(130f, 90f, 180, 0.30f)
            }
        }
    }

    fun playCoinPickup() {
        if (!sfxEnabled) return
        scope.launch {
            playToneBlocking(987f, 987f, 45, 0.18f)
            playToneBlocking(1318f, 1318f, 75, 0.20f)
        }
    }

    fun playShopPurchase() {
        if (!sfxEnabled) return
        scope.launch {
            playToneBlocking(440f, 380f, 45, 0.24f)
            playToneBlocking(660f, 880f, 65, 0.22f)
            playToneBlocking(1100f, 1320f, 95, 0.22f)
        }
    }

    fun playLootPickup(isHeal: Boolean) {
        if (!sfxEnabled) return
        if (isHeal) {
            scope.launch {
                playToneBlocking(523f, 659f, 60, 0.22f)
                playToneBlocking(784f, 1046f, 85, 0.22f)
            }
        } else {
            playSweep(startHz = 680f, endHz = 1040f, durationMs = 70, amplitude = 0.20f)
        }
    }

    fun playHeroHurt() {
        if (!sfxEnabled) return
        playSweep(startHz = 195f, endHz = 68f, durationMs = 155, amplitude = 0.30f)
    }

    fun playBossSpawn() {
        playMonsterRoar(force = true)
    }

    fun playWaveCleared() {
        if (!sfxEnabled) return
        playUiOpen()
        scope.launch {
            playToneBlocking(523f, 523f, 60, 0.22f)
            playToneBlocking(659f, 659f, 60, 0.22f)
            playToneBlocking(784f, 1046f, 125, 0.24f)
        }
    }

    fun playDash() {
        if (!sfxEnabled) return
        playSweep(startHz = 360f, endHz = 680f, durationMs = 60, amplitude = 0.16f)
    }

    private fun playSweep(startHz: Float, endHz: Float, durationMs: Int, amplitude: Float) {
        scope.launch {
            playToneBlocking(startHz, endHz, durationMs, amplitude)
        }
    }

    private fun playToneBlocking(startHz: Float, endHz: Float, durationMs: Int, amplitude: Float) {
        var track: AudioTrack? = null
        try {
            val sampleRate = 22050
            val sampleCount = (sampleRate * durationMs) / 1000
            if (sampleCount <= 0) return

            val pcm = ShortArray(sampleCount)
            var phase = 0.0
            for (i in 0 until sampleCount) {
                val t = i.toFloat() / sampleCount.toFloat()
                val freq = startHz + (endHz - startHz) * t
                val envelope = if (t < 0.1f) t / 0.1f else (1f - t) / 0.9f
                phase += 2.0 * PI * freq / sampleRate
                val sample = sin(phase) * amplitude * envelope
                pcm[i] = (sample * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
            }

            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
            val bufferBytes = maxOf(minBuf, pcm.size * 2)

            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(bufferBytes)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep(durationMs.toLong() + 18L)
        } catch (_: Throwable) {
            // Safe no-op in headless/test environments
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Throwable) {
            }
        }
    }
}
