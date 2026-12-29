package com.shengjing.radio

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.shengjing.radio.data.Station
import com.shengjing.radio.data.StationRepository
import com.shengjing.radio.player.RadioPlaybackService
import com.shengjing.radio.ui.RadioScreen
import com.shengjing.radio.ui.theme.ShengJingRadioTheme

class MainActivity : ComponentActivity() {
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null

    private var currentStation by mutableStateOf<Station?>(null)
    private var isPlaying by mutableStateOf(false)
    private var isLoading by mutableStateOf(false)
    private var errorText by mutableStateOf<String?>(null)
    private var liveBitrateKbps by mutableStateOf<Int?>(null)
    private var liveProgram by mutableStateOf<String?>(null)
    private var usingBackup by mutableStateOf(false)
    private var favorites by mutableStateOf<Set<String>>(emptySet())
    private var sleepMinutesLeft by mutableIntStateOf(0)

    private val sleepOptions = listOf(0, 15, 30, 60)
    private var sleepIndex = 0
    private val handler = Handler(Looper.getMainLooper())
    private var sleepRunnable: Runnable? = null

    private val prefs by lazy { getSharedPreferences("shengjing_radio_prefs", Context.MODE_PRIVATE) }
    private var pendingPlay: Pair<Station, Boolean>? = null

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Media playback continues regardless of permission outcome */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        requestNotificationPermissionIfNeeded()
        favorites = prefs.getStringSet("favorites", emptySet())?.toSet() ?: emptySet()

        setContent {
            ShengJingRadioTheme {
                RadioScreen(
                    currentStation = currentStation,
                    isPlaying = isPlaying,
                    isLoading = isLoading,
                    errorText = errorText,
                    liveBitrateKbps = liveBitrateKbps,
                    liveProgram = liveProgram,
                    usingBackup = usingBackup,
                    favorites = favorites,
                    sleepMinutesLeft = sleepMinutesLeft,
                    onSelectStation = { station ->
                        if (currentStation?.id == station.id && isPlaying) {
                            controller?.pause()
                        } else {
                            playStation(station, backup = false)
                        }
                    },
                    onTogglePlayPause = {
                        val st = currentStation
                        if (st == null) {
                            playStation(StationRepository.stations.first(), backup = false)
                        } else if (isPlaying) {
                            controller?.pause()
                        } else {
                            controller?.play() ?: playStation(st, usingBackup)
                        }
                    },
                    onPrev = { stepStation(-1) },
                    onNext = { stepStation(1) },
                    onToggleBackup = {
                        currentStation?.let { st ->
                            if (st.backupUrl != null) {
                                playStation(st, backup = !usingBackup)
                            }
                        }
                    },
                    onToggleFavorite = { id ->
                        val next = favorites.toMutableSet()
                        if (next.contains(id)) next.remove(id) else next.add(id)
                        favorites = next
                        prefs.edit().putStringSet("favorites", next).apply()
                    },
                    onCycleSleepTimer = { cycleSleepTimer() }
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val token = SessionToken(this, ComponentName(this, RadioPlaybackService::class.java))
        val future = MediaController.Builder(this, token)
            .setListener(controllerListener)
            .buildAsync()
        controllerFuture = future
        future.addListener({
            if (controllerFuture !== future || future.isCancelled) return@addListener
            val ctrl = try {
                future.get()
            } catch (_: Exception) {
                return@addListener
            }
            controller = ctrl
            ctrl.addListener(playerListener)

            val pending = pendingPlay
            if (pending != null) {
                pendingPlay = null
                playStation(pending.first, pending.second)
            } else {
                syncFromController(ctrl)
            }
        }, MoreExecutors.directExecutor())
    }

    override fun onStop() {
        controller?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
        super.onStop()
    }

    override fun onDestroy() {
        sleepRunnable?.let { handler.removeCallbacks(it) }
        super.onDestroy()
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun syncFromController(ctrl: MediaController) {
        val activeItem = ctrl.currentMediaItem
        if (activeItem != null) {
            val matched = StationRepository.stations.find { it.id == activeItem.mediaId }
            if (matched != null) {
                currentStation = matched
                val activeUri = activeItem.localConfiguration?.uri?.toString()
                usingBackup = matched.backupUrl != null && activeUri == matched.backupUrl
                if (!updateBitrateFromTracks(ctrl.currentTracks)) {
                    liveBitrateKbps = matched.bitrateNum
                }
            }
        }
        syncProgramFromExtras(ctrl.sessionExtras)
        if (liveProgram == null) {
            liveProgram = RadioPlaybackService.cleanProgramTitle(
                ctrl.mediaMetadata.title?.toString(),
                currentStation?.name
            )
        }
        isPlaying = ctrl.isPlaying
        isLoading = ctrl.playbackState == Player.STATE_BUFFERING
        if (isPlaying) {
            errorText = null
        }
    }

    private fun syncProgramFromExtras(extras: Bundle) {
        if (!extras.containsKey(RadioPlaybackService.EXTRA_MEDIA_ID)) return
        val extraMediaId = extras.getString(RadioPlaybackService.EXTRA_MEDIA_ID)
        if (extraMediaId != null && extraMediaId == currentStation?.id) {
            liveProgram = extras.getString(RadioPlaybackService.EXTRA_LIVE_PROGRAM)
        }
    }

    private val controllerListener = object : MediaController.Listener {
        override fun onExtrasChanged(controller: MediaController, extras: Bundle) {
            syncProgramFromExtras(extras)
        }
    }

    private fun updateBitrateFromTracks(tracks: Tracks): Boolean {
        for (group in tracks.groups) {
            for (i in 0 until group.length) {
                val fmt: Format = group.getTrackFormat(i)
                if (fmt.sampleMimeType?.startsWith("audio/") == true && fmt.bitrate > 0) {
                    liveBitrateKbps = fmt.bitrate / 1000
                    return true
                }
            }
        }
        return false
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(playing: Boolean) {
            isPlaying = playing
            if (playing) {
                isLoading = false
                errorText = null
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            isLoading = playbackState == Player.STATE_BUFFERING
        }

        override fun onTracksChanged(tracks: Tracks) {
            updateBitrateFromTracks(tracks)
        }

        override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
            val stationName = currentStation?.name ?: return
            val candidate = RadioPlaybackService.cleanProgramTitle(
                mediaMetadata.title?.toString(),
                stationName
            )
            if (candidate != null && liveProgram == null) {
                liveProgram = candidate
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            isLoading = false
            isPlaying = false
            errorText = "无法连接当前流 (${error.errorCodeName})，可尝试备用线或稍后重试"
        }
    }

    private fun playStation(station: Station, backup: Boolean) {
        currentStation = station
        usingBackup = backup
        liveBitrateKbps = station.bitrateNum
        liveProgram = null
        errorText = null
        isLoading = true

        val ctrl = controller
        if (ctrl == null) {
            pendingPlay = station to backup
            return
        }

        val streamUrl = if (backup && station.backupUrl != null) station.backupUrl else station.url
        val metadata = MediaMetadata.Builder()
            .setTitle(station.name)
            .setAlbumTitle(station.name)
            .setStation(station.name)
            .setArtist("${station.region} · ${station.freq}")
            .build()

        val mediaItem = MediaItem.Builder()
            .setMediaId(station.id)
            .setUri(streamUrl)
            .setMediaMetadata(metadata)
            .build()

        ctrl.setMediaItem(mediaItem)
        ctrl.prepare()
        ctrl.play()
    }

    private fun stepStation(delta: Int) {
        val list = StationRepository.stations
        val idx = list.indexOfFirst { it.id == currentStation?.id }
        val nextIdx = if (idx == -1) 0 else (idx + delta + list.size) % list.size
        playStation(list[nextIdx], backup = false)
    }

    private fun cycleSleepTimer() {
        sleepRunnable?.let { handler.removeCallbacks(it) }
        sleepIndex = (sleepIndex + 1) % sleepOptions.size
        val mins = sleepOptions[sleepIndex]
        sleepMinutesLeft = mins
        if (mins == 0) return

        val runnable = object : Runnable {
            override fun run() {
                sleepMinutesLeft -= 1
                if (sleepMinutesLeft <= 0) {
                    sleepMinutesLeft = 0
                    sleepIndex = 0
                    controller?.pause()
                } else {
                    handler.postDelayed(this, 60_000L)
                }
            }
        }
        sleepRunnable = runnable
        handler.postDelayed(runnable, 60_000L)
    }
}
