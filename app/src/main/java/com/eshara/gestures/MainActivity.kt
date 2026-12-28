package com.eshara.gestures

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private val requestPermissions = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { startTrackerIfReady() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
            setBackgroundColor(0xFF0E1014.toInt())
        }

        val title = TextView(this).apply {
            text = "إشارة — POCO X7 Pro"
            textSize = 24f
            setTextColor(0xFFF5A623.toInt())
        }

        val desc = TextView(this).apply {
            text = "فعّل الأذونات التالية ثم اضغط بدء خدمة تتبّع اليد للتحكم في TikTok وInstagram وYouTube وFacebook."
            textSize = 15f
            setTextColor(0xFFCBD5E1.toInt())
            setPadding(0, 24, 0, 48)
        }

        val accessibilityBtn = Button(this).apply {
            text = "1. فتح إعدادات إمكانية الوصول"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        val overlayBtn = Button(this).apply {
            text = "2. السماح بالظهور فوق التطبيقات"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:$packageName")
                        )
                    )
                }
            }
        }

        val startBtn = Button(this).apply {
            text = "3. بدء التحكم بحركات اليد"
            setOnClickListener { ensurePermissionsAndStart() }
        }

        val stopBtn = Button(this).apply {
            text = "إيقاف الخدمة"
            setOnClickListener {
                stopService(Intent(this@MainActivity, CameraHandTrackerService::class.java))
            }
        }

        listOf(title, desc, accessibilityBtn, overlayBtn, startBtn, stopBtn).forEach {
            root.addView(it)
        }
        setContentView(root)
    }

    private fun ensurePermissionsAndStart() {
        val needed = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            != PackageManager.PERMISSION_GRANTED
        ) {
            needed.add(Manifest.permission.CAMERA)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (needed.isNotEmpty()) {
            requestPermissions.launch(needed.toTypedArray())
        } else {
            startTrackerIfReady()
        }
    }

    private fun startTrackerIfReady() {
        val intent = Intent(this, CameraHandTrackerService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
    }
}
