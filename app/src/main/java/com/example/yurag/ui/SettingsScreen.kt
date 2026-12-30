package com.example.yurag.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.yurag.R
import com.example.yurag.core.Comfort
import com.example.yurag.core.MeterScale
import com.example.yurag.core.Thresholds
import com.example.yurag.data.MeterSettings
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: MeterSettings,
    onChange: (MeterSettings) -> Unit,
    onBack: () -> Unit,
) = ScreenFrame {
    val thresholds = settings.thresholds
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LargeButton(stringResource(R.string.back), onBack, Modifier.width(96.dp))
            Text(
                stringResource(R.string.settings),
                Modifier.weight(1f),
                style = MaterialTheme.typography.headlineSmall,
            )
            LargeButton(
                stringResource(R.string.restore_defaults),
                { onChange(MeterSettings()) },
                Modifier.width(140.dp),
            )
        }
        GRow(
            label = stringResource(R.string.setting_full_scale),
            value = settings.fullScaleCentiG,
            range = MeterScale.RANGE,
            step = MeterScale.STEP,
            color = MaterialTheme.colorScheme.primary,
            onChange = { onChange(settings.copy(fullScaleCentiG = MeterScale.of(it))) },
        )
        GRow(
            label = stringResource(R.string.setting_caution),
            value = thresholds.cautionCentiG,
            range = Thresholds.CAUTION_RANGE,
            color = Comfort.CAUTION.color,
            onChange = { onChange(settings.copy(thresholds = thresholds.withCaution(it))) },
        )
        GRow(
            label = stringResource(R.string.setting_strong),
            value = thresholds.strongCentiG,
            range = Thresholds.STRONG_RANGE,
            color = Comfort.STRONG.color,
            onChange = { onChange(settings.copy(thresholds = thresholds.withStrong(it))) },
        )
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.setting_cutoff),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    stringResource(R.string.setting_cutoff_hint),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            for (hz in MeterSettings.CUTOFF_OPTIONS) {
                val isSelected = hz == settings.cutoffHz
                LargeButton(
                    text = stringResource(R.string.setting_hz, hz),
                    onClick = { onChange(settings.copy(cutoffHz = hz)) },
                    modifier = Modifier
                        .width(80.dp)
                        .semantics { selected = isSelected },
                    primary = isSelected,
                )
            }
        }
    }
}

@Composable
private fun GRow(
    label: String,
    value: Int,
    range: IntRange,
    color: Color,
    onChange: (Int) -> Unit,
    step: Int = 1,
) = Column {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(R.string.setting_g, value / 100.0),
            color = color,
            style = MaterialTheme.typography.titleLarge,
        )
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val decrease = stringResource(R.string.decrease, label)
        val increase = stringResource(R.string.increase, label)
        LargeButton(
            text = "−",
            onClick = { onChange(value - step) },
            modifier = Modifier
                .width(64.dp)
                .semantics { contentDescription = decrease },
            enabled = value > range.first,
        )
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt()) },
            modifier = Modifier
                .weight(1f)
                .semantics { contentDescription = label },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            colors = SliderDefaults.colors(thumbColor = color, activeTrackColor = color),
        )
        LargeButton(
            text = "+",
            onClick = { onChange(value + step) },
            modifier = Modifier
                .width(64.dp)
                .semantics { contentDescription = increase },
            enabled = value < range.last,
        )
    }
}
