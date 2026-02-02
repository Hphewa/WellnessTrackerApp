package com.example.labexam03_wellnesstracker

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity

class SplashActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        Handler(Looper.getMainLooper()).postDelayed({
            val prefs = getSharedPreferences("prefs", MODE_PRIVATE)
            val done = prefs.getBoolean("onboarding_done", false)
            val next = if (done) MainActivity::class.java else OnboardingActivity::class.java
            startActivity(Intent(this, next))
            finish()
        }, 1200) // 1.2s splash
    }
}
