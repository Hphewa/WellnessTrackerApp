package com.example.labexam03_wellnesstracker

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {

    private fun show(tag: String, f: Fragment, title: String) {
        supportFragmentManager.beginTransaction()
            .setCustomAnimations(
                R.anim.slide_up,
                R.anim.fade_in,
                R.anim.fade_in,
                R.anim.slide_up
            )
            .replace(R.id.frag, f, tag)
            .commit()
        title.let { setTitle(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Header views removed - using clean white header

        // Welcome message removed - using clean header

        val bottom = findViewById<BottomNavigationView>(R.id.bottomNav)
        bottom.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_habits -> { show("habits", HabitsFragment(), getString(R.string.tab_habits)); true }
                R.id.nav_mood -> { show("mood", MoodFragment(), getString(R.string.tab_mood)); true }
                R.id.nav_hydration -> { show("hyd", HydrationFragment(), getString(R.string.tab_hydration)); true }
                R.id.nav_insights -> { show("ins", InsightsFragment(), getString(R.string.tab_insights)); true }
                else -> false
            }
        }

        if (savedInstanceState == null) {
            bottom.selectedItemId = R.id.nav_habits
        }
    }

    // Welcome message function removed - using clean header
}
