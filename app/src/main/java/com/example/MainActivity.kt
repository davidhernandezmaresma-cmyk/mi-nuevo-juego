package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.GamePhase
import com.example.game.GameViewModel
import com.example.game.LoopUpgradeDraftOverlay
import com.example.game.RpgGameOverOverlay
import com.example.game.RpgHudOverlay
import com.example.game.RpgMainMenuOverlay
import com.example.game.RpgPauseOverlay
import com.example.game.RpgTilemapCanvas
import com.example.ui.theme.EspadaYBucleTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            EspadaYBucleTheme {
                EspadaYBucleGameScreen()
            }
        }
    }
}

@Composable
fun EspadaYBucleGameScreen(
    gameViewModel: GameViewModel = viewModel(),
) {
    val uiState by gameViewModel.uiState.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(Unit) {
        gameViewModel.setHapticsCallback {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        gameViewModel.soundPlayer.init(context.applicationContext)
        gameViewModel.soundPlayer.setAppForeground(true)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> gameViewModel.soundPlayer.setAppForeground(true)
                Lifecycle.Event.ON_PAUSE -> {
                    gameViewModel.soundPlayer.setAppForeground(false)
                    gameViewModel.pauseGame()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            gameViewModel.soundPlayer.setAppForeground(false)
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    BackHandler(enabled = uiState.phase != GamePhase.MENU) {
        when (uiState.phase) {
            GamePhase.PLAYING -> gameViewModel.pauseGame()
            GamePhase.PAUSED, GamePhase.GAME_OVER -> gameViewModel.returnToMenu()
            GamePhase.LOOP_DRAFT, GamePhase.MENU -> Unit
        }
    }

    LaunchedEffect(uiState.phase) {
        if (uiState.phase == GamePhase.PLAYING) {
            var lastNanos = 0L
            while (true) {
                withFrameNanos { frameNanos ->
                    if (lastNanos != 0L) {
                        val deltaSec = (frameNanos - lastNanos) / 1_000_000_000f
                        gameViewModel.stepFrame(deltaSec)
                    }
                    lastNanos = frameNanos
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        RpgTilemapCanvas(
            viewModel = gameViewModel,
            isPlaying = uiState.phase == GamePhase.PLAYING,
        )

        if (uiState.phase != GamePhase.MENU) {
            RpgHudOverlay(
                uiState = uiState,
                onPauseClick = { gameViewModel.pauseGame() },
                onToggleAudio = { gameViewModel.toggleAllAudio() },
                onManualAttackClick = { gameViewModel.triggerManualAttack() },
                onSpinSlashClick = { gameViewModel.triggerSpinSlash() },
                onDashClick = { gameViewModel.triggerDash() },
            )
        }

        when (uiState.phase) {
            GamePhase.MENU -> {
                RpgMainMenuOverlay(
                    uiState = uiState,
                    onSelectClass = { gameViewModel.selectHeroClass(it) },
                    onStartAdventure = { gameViewModel.startNewRun() },
                    onToggleAudio = { gameViewModel.toggleAllAudio() },
                )
            }
            GamePhase.PLAYING -> Unit
            GamePhase.LOOP_DRAFT -> {
                LoopUpgradeDraftOverlay(
                    uiState = uiState,
                    onSelectUpgrade = { gameViewModel.selectLoopUpgrade(it) },
                    onBuyOrEquipSword = { gameViewModel.buyOrEquipSword(it) },
                    onBuyOrEquipArmor = { gameViewModel.buyOrEquipArmor(it) },
                    onBuyPotion = { gameViewModel.buyShopPotion() },
                    onBuyAntidote = { gameViewModel.buyAntidotePotion() },
                    onBuyElixir = { gameViewModel.buyGoldenElixir() },
                )
            }
            GamePhase.PAUSED -> {
                RpgPauseOverlay(
                    uiState = uiState,
                    onToggleMusic = { gameViewModel.toggleMusic() },
                    onToggleSfx = { gameViewModel.toggleSfx() },
                    onMusicVolumeChange = { gameViewModel.setMusicVolume(it) },
                    onSfxVolumeChange = { gameViewModel.setSfxVolume(it) },
                    onResume = { gameViewModel.resumeGame() },
                    onRestart = { gameViewModel.startNewRun() },
                    onReturnMenu = { gameViewModel.returnToMenu() },
                )
            }
            GamePhase.GAME_OVER -> {
                RpgGameOverOverlay(
                    uiState = uiState,
                    onRetry = { gameViewModel.startNewRun() },
                    onReturnMenu = { gameViewModel.returnToMenu() },
                )
            }
        }
    }
}
