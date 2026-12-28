
package com.shakelight

import android.app.Activity
import android.os.Bundle
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraManager
import android.widget.TextView
import android.widget.LinearLayout
import android.view.Gravity
import android.graphics.Color
import kotlin.math.sqrt

class MainActivity : Activity(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private lateinit var cameraManager: CameraManager
    private var cameraId: String? = null

    private var flashlightOn = false
    private var shakeCount = 0
    private var lastShake = 0L
    private var firstShakeTime = 0L

    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        sensorManager =
            getSystemService(Context.SENSOR_SERVICE) as SensorManager

        cameraManager =
            getSystemService(Context.CAMERA_SERVICE) as CameraManager

        cameraId = cameraManager.cameraIdList.firstOrNull {
            cameraManager.getCameraCharacteristics(it)
                .get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.rgb(10, 15, 25))
            setPadding(30, 30, 30, 30)
        }

        status = TextView(this).apply {
            text = "SHAKE-LIGHT\n\nTORCIA SPENTA\n\nDai due scosse!"
            textSize = 25f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
        }

        layout.addView(status)
        setContentView(layout)

        val sensor = sensorManager.getDefaultSensor(
            Sensor.TYPE_ACCELEROMETER
        )

        if (sensor == null || cameraId == null) {
            status.text = "Sensore o torcia non disponibili"
            return
        }

        sensorManager.registerListener(
            this,
            sensor,
            SensorManager.SENSOR_DELAY_GAME
        )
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
            flashlightOn = !flashlightOn

            cameraId?.let {
                cameraManager.setTorchMode(it, flashlightOn)
            }

            status.text = if (flashlightOn) {
                "SHAKE-LIGHT\n\nTORCIA ACCESA\n\nDue scosse per spegnere"
            } else {
                "SHAKE-LIGHT\n\nTORCIA SPENTA\n\nDue scosse per accendere"
            }

        } catch (e: Exception) {
            status.text = "Errore torcia: ${e.message}"
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    override fun onResume() {
        super.onResume()

        if (::sensorManager.isInitialized) {
            sensorManager.getDefaultSensor(
                Sensor.TYPE_ACCELEROMETER
            )?.let {
                sensorManager.registerListener(
                    this,
                    it,
                    SensorManager.SENSOR_DELAY_GAME
                )
            }
        }
    }
}
