package com.example.yurag.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.example.yurag.core.Vec3
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

sealed interface SensorSample {
    val value: Vec3
    val timestampNs: Long

    data class Accel(override val value: Vec3, override val timestampNs: Long) : SensorSample
    data class Gyro(override val value: Vec3, override val timestampNs: Long) : SensorSample
}

/** 加速度とジャイロを Flow で流す。収集している間だけセンサーが動く。 */
class SensorSource(context: Context) {
    private val manager = context.getSystemService(SensorManager::class.java)
    private val accelerometer = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val gyroscope = manager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

    val hasAccelerometer get() = accelerometer != null
    val hasGyroscope get() = gyroscope != null

    fun samples(): Flow<SensorSample> = callbackFlow {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val v = Vec3(
                    event.values[0].toDouble(),
                    event.values[1].toDouble(),
                    event.values[2].toDouble(),
                )
                trySend(
                    if (event.sensor.type == Sensor.TYPE_GYROSCOPE) {
                        SensorSample.Gyro(v, event.timestamp)
                    } else {
                        SensorSample.Accel(v, event.timestamp)
                    },
                )
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
        }
        listOfNotNull(accelerometer, gyroscope).forEach {
            manager.registerListener(listener, it, SAMPLING_PERIOD_US)
        }
        awaitClose { manager.unregisterListener(listener) }
    }

    private companion object {
        const val SAMPLING_PERIOD_US = 20_000
    }
}
