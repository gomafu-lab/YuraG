package com.example.yurag.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.yurag.R
import com.example.yurag.core.Comfort
import com.example.yurag.core.MeterFrame
import com.example.yurag.core.Thresholds

/** 数字の幅をそろえ、値が変わっても左右に揺れないようにする */
private val Tabular = TextStyle(fontFeatureSettings = "tnum")

@Composable
fun MainScreen(
    frame: () -> MeterFrame,
    thresholds: Thresholds,
    fullScaleCentiG: Int,
    forwardConfirmed: Boolean,
    hasGyroscope: Boolean,
    onRecalibrate: () -> Unit,
    onResetPeaks: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val comfort by remember { derivedStateOf { frame().comfort } }
    ScreenFrame(comfort.background, comfort.onBackground) {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            GMeter(
                frame,
                thresholds,
                fullScaleCentiG,
                Modifier
                    .fillMaxHeight()
                    .aspectRatio(1f, matchHeightConstraintsFirst = true),
            )
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) {
                Column(
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    MountWarning(frame)
                    Status(comfort, forwardConfirmed, hasGyroscope)
                    Total(frame)
                    Peaks(frame)
                }
                Row(
                    Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LargeButton(stringResource(R.string.recalibrate), onRecalibrate, Modifier.weight(1f))
                    LargeButton(stringResource(R.string.reset_peaks), onResetPeaks, Modifier.weight(1f))
                    LargeButton(stringResource(R.string.settings), onOpenSettings, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MountWarning(frame: () -> MeterFrame) {
    val shifted by remember { derivedStateOf { frame().mountShifted } }
    if (shifted) {
        Text(
            stringResource(R.string.mount_shifted),
            // 背景が何色でも読めるよう、暗い帯の上に出す
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background, RoundedCornerShape(8.dp))
                .padding(horizontal = 12.dp, vertical = 2.dp),
            color = Comfort.CAUTION.color,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun Status(comfort: Comfort, forwardConfirmed: Boolean, hasGyroscope: Boolean) {
    Row(Modifier.fillMaxWidth()) {
        Text(
            stringResource(
                when (comfort) {
                    Comfort.SMOOTH -> R.string.comfort_smooth
                    Comfort.CAUTION -> R.string.comfort_caution
                    Comfort.STRONG -> R.string.comfort_strong
                },
            ),
            Modifier
                .weight(1f)
                .alignByBaseline(),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        Text(
            stringResource(
                when {
                    forwardConfirmed -> R.string.forward_confirmed
                    hasGyroscope -> R.string.forward_provisional
                    else -> R.string.forward_provisional_no_gyro
                },
            ),
            Modifier.alignByBaseline(),
        )
    }
}

@Composable
private fun Total(frame: () -> MeterFrame) = Row {
    Text(
        stringResource(R.string.g_value, frame().point.total),
        Modifier.alignByBaseline(),
        style = Tabular,
        fontSize = 72.sp,
        lineHeight = 64.sp,
        fontWeight = FontWeight.Bold,
    )
    Text(
        stringResource(R.string.g_unit),
        Modifier
            .alignByBaseline()
            .padding(start = 8.dp),
        fontSize = 28.sp,
    )
}

@Composable
private fun Peaks(frame: () -> MeterFrame) {
    val peaks by remember { derivedStateOf { frame().peaks } }
    Column {
        Text(
            stringResource(R.string.peaks_title),
            style = MaterialTheme.typography.labelLarge,
        )
        Row(Modifier.fillMaxWidth()) {
            Peak(R.string.peak_front, peaks.front, Modifier.weight(1f))
            Peak(R.string.peak_back, peaks.back, Modifier.weight(1f))
            Peak(R.string.peak_left, peaks.left, Modifier.weight(1f))
            Peak(R.string.peak_right, peaks.right, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Peak(label: Int, value: Double, modifier: Modifier) = Column(modifier) {
    Text(stringResource(label), style = MaterialTheme.typography.labelLarge)
    Text(
        stringResource(R.string.g_value, value),
        style = Tabular,
        fontSize = 22.sp,
        fontWeight = FontWeight.Medium,
    )
}
