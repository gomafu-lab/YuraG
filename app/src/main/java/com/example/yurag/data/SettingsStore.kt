package com.example.yurag.data

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.yurag.core.Calibration
import com.example.yurag.core.Calibrator
import com.example.yurag.core.MeterScale
import com.example.yurag.core.Thresholds
import com.example.yurag.core.Vec3
import java.io.IOException
import kotlin.math.abs
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first

data class MeterSettings(
    val thresholds: Thresholds = Thresholds.DEFAULT,
    val cutoffHz: Int = DEFAULT_CUTOFF_HZ,
    /** 円の外周が表すG(0.01G単位) */
    val fullScaleCentiG: Int = MeterScale.DEFAULT,
) {
    companion object {
        val CUTOFF_OPTIONS = listOf(1, 3, 5)
        const val DEFAULT_CUTOFF_HZ = 3
    }
}

data class SavedState(
    val settings: MeterSettings,
    val calibration: Calibration?,
    val noticeShown: Boolean,
)

private val Context.dataStore by preferencesDataStore(
    name = "settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

class SettingsStore(context: Context) {
    private val dataStore = context.applicationContext.dataStore

    suspend fun load(): SavedState {
        val p = dataStore.data
            .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
            .first()
        val defaults = Thresholds.DEFAULT
        return SavedState(
            settings = MeterSettings(
                thresholds = Thresholds.of(
                    p[CAUTION] ?: defaults.cautionCentiG,
                    p[STRONG] ?: defaults.strongCentiG,
                ),
                cutoffHz = p[CUTOFF]?.takeIf { it in MeterSettings.CUTOFF_OPTIONS }
                    ?: MeterSettings.DEFAULT_CUTOFF_HZ,
                fullScaleCentiG = MeterScale.of(p[FULL_SCALE] ?: MeterScale.DEFAULT),
            ),
            calibration = readCalibration(p),
            noticeShown = p[NOTICE_SHOWN] ?: false,
        )
    }

    suspend fun saveSettings(settings: MeterSettings) = save {
        it[CAUTION] = settings.thresholds.cautionCentiG
        it[STRONG] = settings.thresholds.strongCentiG
        it[CUTOFF] = settings.cutoffHz
        it[FULL_SCALE] = settings.fullScaleCentiG
    }

    suspend fun saveCalibration(calibration: Calibration) = save {
        G0.write(it, calibration.g0)
        FORWARD.write(it, calibration.forward)
        it[CONFIRMED] = calibration.confirmed
    }

    suspend fun saveNoticeShown() = save { it[NOTICE_SHOWN] = true }

    private suspend fun save(
        block: (MutablePreferences) -> Unit,
    ) {
        try {
            dataStore.edit { block(it) }
        } catch (_: IOException) {
            // 保存できなくても、今回の表示は続けられる
        }
    }

    private fun readCalibration(p: Preferences): Calibration? {
        val g0 = G0.read(p) ?: return null
        val forward = FORWARD.read(p) ?: return null
        val valid = Calibrator.isValidGravity(g0) && abs(forward.norm - 1.0) < 1e-3
        return if (valid) Calibration(g0, forward, p[CONFIRMED] ?: false) else null
    }

    private class Vec3Key(name: String) {
        private val x = doublePreferencesKey("${name}_x")
        private val y = doublePreferencesKey("${name}_y")
        private val z = doublePreferencesKey("${name}_z")

        fun read(p: Preferences): Vec3? {
            return Vec3(p[x] ?: return null, p[y] ?: return null, p[z] ?: return null)
        }

        fun write(p: MutablePreferences, v: Vec3) {
            p[x] = v.x
            p[y] = v.y
            p[z] = v.z
        }
    }

    private companion object {
        val G0 = Vec3Key("g0")
        val FORWARD = Vec3Key("forward")
        val CONFIRMED = booleanPreferencesKey("forward_confirmed")
        val CAUTION = intPreferencesKey("threshold_caution_centi_g")
        val STRONG = intPreferencesKey("threshold_strong_centi_g")
        val CUTOFF = intPreferencesKey("cutoff_hz")
        val FULL_SCALE = intPreferencesKey("full_scale_centi_g")
        val NOTICE_SHOWN = booleanPreferencesKey("notice_shown")
    }
}
