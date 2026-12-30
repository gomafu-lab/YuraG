package com.example.yurag

import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.Surface
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.yurag.core.ScreenRotation
import com.example.yurag.ui.CalibrationScreen
import com.example.yurag.ui.MainScreen
import com.example.yurag.ui.MessageScreen
import com.example.yurag.ui.NoticeScreen
import com.example.yurag.ui.ResumeScreen
import com.example.yurag.ui.SettingsScreen
import com.example.yurag.ui.YuraGTheme

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
        setContent {
            val locked = vm.lockedRotation
            LaunchedEffect(locked) { requestedOrientation = orientationFor(locked) }
            YuraGTheme { Content() }
        }
    }

    override fun onStart() {
        super.onStart()
        vm.onStart()
    }

    override fun onStop() {
        vm.onStop()
        super.onStop()
    }

    @Composable
    private fun Content() {
        when (vm.screen) {
            Screen.LOADING -> MessageScreen("")
            Screen.NO_SENSOR -> MessageScreen(getString(R.string.no_accelerometer))
            Screen.NOTICE -> NoticeScreen(onAccept = vm::acceptNotice)
            Screen.RESUME -> ResumeScreen(
                tiltDeg = vm.resumeTiltDeg,
                onUsePrevious = { vm.usePrevious(currentRotation()) },
                onRecalibrate = vm::openCalibration,
            )

            Screen.CALIBRATION -> {
                BackHandler(enabled = vm.canCancelCalibration, onBack = vm::cancelCalibration)
                CalibrationScreen(
                    state = vm.calibrationUi,
                    onStart = { vm.startCalibration(currentRotation()) },
                    onCancel = if (vm.canCancelCalibration) vm::cancelCalibration else null,
                )
            }

            Screen.MAIN -> MainScreen(
                frame = { vm.frame },
                thresholds = vm.settings.thresholds,
                fullScaleCentiG = vm.settings.fullScaleCentiG,
                forwardConfirmed = vm.forwardConfirmed,
                hasGyroscope = vm.hasGyroscope,
                onRecalibrate = vm::openCalibration,
                onResetPeaks = vm::resetPeaks,
                onOpenSettings = vm::openSettings,
            )

            Screen.SETTINGS -> {
                BackHandler(onBack = vm::closeSettings)
                SettingsScreen(
                    settings = vm.settings,
                    onChange = vm::updateSettings,
                    onBack = vm::closeSettings,
                )
            }
        }
    }

    private fun currentRotation() = when (window.decorView.display?.rotation) {
        Surface.ROTATION_0 -> ScreenRotation.ROTATION_0
        Surface.ROTATION_180 -> ScreenRotation.ROTATION_180
        Surface.ROTATION_270 -> ScreenRotation.ROTATION_270
        else -> ScreenRotation.ROTATION_90
    }

    /** ROTATION_0 と 180 は、横長が標準の向きになっているタブレット用。 */
    private fun orientationFor(rotation: ScreenRotation?) = when (rotation) {
        null -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        ScreenRotation.ROTATION_0, ScreenRotation.ROTATION_90 ->
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE

        ScreenRotation.ROTATION_180, ScreenRotation.ROTATION_270 ->
            ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE
    }
}
