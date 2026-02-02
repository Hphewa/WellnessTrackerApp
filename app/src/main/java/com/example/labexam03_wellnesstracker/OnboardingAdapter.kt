package com.example.labexam03_wellnesstracker

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter

class OnboardingAdapter(activity: FragmentActivity) : FragmentStateAdapter(activity) {

    private val pages = listOf(
        Page("Track Habits", "Add daily wellness habits and stay consistent.", R.drawable.ob_habits),
        Page("Mood Journal", "Log your feelings with emojis and notes.", R.drawable.ob_mood),
        Page("Hydration", "Get reminders to drink water regularly.", R.drawable.ob_water)
    )
    override fun getItemCount(): Int = pages.size

    override fun createFragment(position: Int): Fragment {
        val p = pages[position]
        return OnboardingFragment.newInstance(p.title, p.desc, p.imageRes)
    }

    data class Page(val title: String, val desc: String, val imageRes: Int)
}
