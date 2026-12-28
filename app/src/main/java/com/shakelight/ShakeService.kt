
package com.shakelight

import android.app.Service
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.IBinder
import android.os.PowerManager
import kotlin.math.sqrt

class ShakeService : Service(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private lateinit var cameraManager: CameraManager
    private var wakeLock: PowerManager.WakeLock? = null

    private var cameraId: String? = null
    private var flashlightOn = false

    private var shakeCount = 0
    private var lastShake = 0L
    private var firstShakeTime = 0L

    private val channelId = "shake_light_channel"

    override fun onCreate() {
        super.onCreate()

        sensorManager =
            getSystemService(Context.SENSOR_SERVICE) as SensorManager

        cameraManager =
            getSystemService(Context.CAMERA_SERVICE) as CameraManager

        cameraId = cameraManager.cameraIdList.firstOrNull {
            cameraManager.getCameraCharacteristics(it)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }

        createNotification()

        val powerManager =
            getSystemService(Context.POWER_SERVICE) as PowerManager

        wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "SHAKE-LIGHT:SensorLock"
        )

        wakeLock?.acquire()

        val sensor = sensorManager.getDefaultSensor(
            Sensor.TYPE_ACCELEROMETER
        )

        sensor?.let {
            sensorManager.registerListener(
                this,
                it,
                SensorManager.SENSOR_DELAY_NORMAL
            )
        }
    }

    private fun createNotification() {
        val manager =
            getSystemService(Context.NOTIFICATION_SERVICE)
                as NotificationManager

        val channel = NotificationChannel(
            channelId,
            "SHAKE-LIGHT",
            NotificationManager.IMPORTANCE_LOW
        )

        manager.createNotificationChannel(channel)

        val intent = Intent(this, MainActivity::class.java)

        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE
        )

        val notification = Notification.Builder(this, channelId)
            .setContentTitle("SHAKE-LIGHT attivo")
            .setContentText("Due scosse: torcia ON / OFF")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .build()

        startForeground(1, notification)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return

        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]

        val force = sqrt(x*x + y*y + z*z)
        val now = System.currentTimeMillis()

        if (force > 25f && now - lastShake > 450) {

            lastShake = now

            if (shakeCount == 0) {
                firstShakeTime = now
            }

            if (now - firstShakeTime > 1800) {
                shakeCount = 0
                firstShakeTime = now
            }

            shakeCount++

            if (shakeCount >= 2) {
                toggleFlashlight()
                shakeCount = 0
            }
        }
    }

    private fun toggleFlashlight() {
        try {
            val id = cameraId ?: return

            flashlightOn = !flashlightOn

            cameraManager.setTorchMode(id, flashlightOn)

        } catch (e: Exception) {
            flashlightOn = false
        }
    }

    override fun onAccuracyChanged(
        sensor: Sensor?,
        accuracy: Int
    ) {}

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {
        return START_STICKY
    }

    override fun onDestroy() {
        sensorManager.unregisterListener(this)

        try {
            if (flashlightOn && cameraId != null) {
                cameraManager.setTorchMode(cameraId!!, false)
            }
        } catch (_: Exception) {}

        flashlightOn = false

        wakeLock?.let {
            if (it.isHeld) it.release()
        }

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
