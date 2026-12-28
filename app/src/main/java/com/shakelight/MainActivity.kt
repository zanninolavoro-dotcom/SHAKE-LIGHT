
package com.shakelight

import android.Manifest
import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.content.pm.PackageManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.graphics.Color
import android.view.Gravity
import android.os.Build

class MainActivity : Activity() {

    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(30, 30, 30, 30)
            setBackgroundColor(Color.rgb(10, 15, 25))
        }

        val title = TextView(this).apply {
            text = "SHAKE-LIGHT"
            textSize = 32f
            setTextColor(Color.CYAN)
            gravity = Gravity.CENTER
        }

        status = TextView(this).apply {
            text = "TORCIA PRONTA"
            textSize = 20f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(10, 40, 10, 40)
        }

        val start = Button(this).apply {
            text = "AVVIA SHAKE-LIGHT"
            setOnClickListener {
                requestPermissionsAndStart()
            }
        }

        val stop = Button(this).apply {
            text = "FERMA SHAKE-LIGHT"
            setOnClickListener {
                stopService(
                    Intent(this@MainActivity, ShakeService::class.java)
                )
                status.text = "SERVIZIO ARRESTATO"
            }
        }

        layout.addView(title)
        layout.addView(status)
        layout.addView(start)
        layout.addView(stop)

        setContentView(layout)
    }

    private fun requestPermissionsAndStart() {
        val permissions = mutableListOf(
            Manifest.permission.CAMERA
        )

        if (Build.VERSION.SDK_INT >= 33) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }

        val missing = permissions.filter {
            checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }

        if (missing.isNotEmpty()) {
            requestPermissions(missing.toTypedArray(), 100)
        } else {
            startShakeService()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode, permissions, grantResults
        )

        if (requestCode == 100) {
            val cameraGranted =
                checkSelfPermission(Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED

            if (cameraGranted) {
                startShakeService()
            } else {
                status.text = "Serve il permesso fotocamera per la torcia"
            }
        }
    }

    private fun startShakeService() {
        val intent = Intent(this, ShakeService::class.java)
        intent.action = "START"

        if (Build.VERSION.SDK_INT >= 26) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }

        status.text = "SHAKE-LIGHT ATTIVO\n\nDue scosse per accendere"
    }
}
