package com.example.yurag.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.yurag.CalibrationUi
import com.example.yurag.R
import com.example.yurag.core.CalibrationError
import com.example.yurag.core.Comfort

/** これを超えて傾きが変わっていたら再調整を勧める */
private const val TILT_WARNING_DEG = 5.0

@Composable
fun ResumeScreen(tiltDeg: Double?, onUsePrevious: () -> Unit, onRecalibrate: () -> Unit) {
    val tilted = tiltDeg != null && tiltDeg > TILT_WARNING_DEG
    PromptScreen(
        title = stringResource(R.string.resume_title),
        body = {
            Text(
                text = when {
                    tiltDeg == null -> stringResource(R.string.resume_checking)
                    tilted -> stringResource(R.string.resume_tilted, tiltDeg)
                    else -> stringResource(R.string.resume_ok, tiltDeg)
                },
                color = if (tilted) Comfort.CAUTION.color else MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.bodyLarge,
                minLines = 2,
            )
        },
        buttons = {
            LargeButton(
                text = stringResource(R.string.resume_use),
                onClick = onUsePrevious,
                modifier = Modifier.weight(1f),
                enabled = tiltDeg != null,
                primary = !tilted,
            )
            LargeButton(
                text = stringResource(R.string.recalibrate),
                onClick = onRecalibrate,
                modifier = Modifier.weight(1f),
                primary = tilted,
            )
        },
    )
}

@Composable
fun CalibrationScreen(state: CalibrationUi, onStart: () -> Unit, onCancel: (() -> Unit)?) {
    val measuring = state is CalibrationUi.Measuring
    PromptScreen(
        title = stringResource(R.string.calibration_title),
        body = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    stringResource(R.string.calibration_body),
                    style = MaterialTheme.typography.bodyLarge,
                )
                when (state) {
                    CalibrationUi.Idle -> Unit
                    is CalibrationUi.Measuring -> {
                        Text(stringResource(R.string.calibration_measuring))
                        LinearProgressIndicator(
                            progress = { state.progress },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    is CalibrationUi.Failed -> Text(
                        stringResource(
                            when (state.error) {
                                CalibrationError.UNSTABLE -> R.string.calibration_unstable
                                CalibrationError.BAD_GRAVITY -> R.string.calibration_bad_gravity
                            },
                        ),
                        color = Comfort.CAUTION.color,
                    )
                }
            }
        },
        buttons = {
            LargeButton(
                text = stringResource(
                    if (state is CalibrationUi.Failed) R.string.calibration_retry
                    else R.string.calibration_start,
                ),
                onClick = onStart,
                modifier = Modifier.weight(1f),
                enabled = !measuring,
                primary = true,
            )
            if (onCancel != null) {
                LargeButton(stringResource(R.string.cancel), onCancel, Modifier.weight(1f))
            }
        },
    )
}
