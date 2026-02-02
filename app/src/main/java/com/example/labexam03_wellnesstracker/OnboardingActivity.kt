package com.example.labexam03_wellnesstracker

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.viewpager2.widget.ViewPager2

class OnboardingActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_onboarding)

        val vp = findViewById<ViewPager2>(R.id.viewPager)

        vp.adapter = object : androidx.viewpager2.adapter.FragmentStateAdapter(this) {
            override fun getItemCount() = 3
            override fun createFragment(position: Int) = when (position) {
                0 -> OnboardingFragment.newInstance("Track Your Habits", "Build consistency and stay motivated with daily habit tracking that celebrates your progress.", R.drawable.on1)
                1 -> OnboardingFragment.newInstance("Mood & Wellness", "Log your feelings and track your emotional wellbeing to better understand yourself.", R.drawable.on2)
                else -> OnboardingFragment.newInstance("Stay Hydrated", "Smart hydration reminders help you maintain optimal health with personalized water intake goals.", R.drawable.on3)
            }
        }

        findViewById<com.google.android.material.button.MaterialButton>(R.id.btnSkip).setOnClickListener { finishOnboarding() }
        
        val btnNext = findViewById<com.google.android.material.button.MaterialButton>(R.id.btnNext)
        btnNext.setOnClickListener {
            if (vp.currentItem < 2) {
                vp.currentItem += 1
            } else {
                finishOnboarding()
            }
        }
        
        // Update button text based on current page
        vp.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                btnNext.text = if (position == 2) "Get Started" else "Next"
            }
        })
    }

    private fun finishOnboarding() {
        Prefs(this).putBoolean(Prefs.KEY_ONBOARDED, true)
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
