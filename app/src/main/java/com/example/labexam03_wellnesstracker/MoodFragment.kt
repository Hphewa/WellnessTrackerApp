package com.example.labexam03_wellnesstracker

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.textfield.TextInputEditText
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MoodFragment : Fragment() {

    private lateinit var prefs: Prefs
    private lateinit var rvMoodEntries: RecyclerView
    private lateinit var adapter: SimpleMoodAdapter
    private lateinit var fabMood: FloatingActionButton

    // Mood summary views
    private lateinit var tvDominantMoodEmoji: TextView
    private lateinit var tvDominantMoodText: TextView
    private lateinit var tvMoodPercentage: TextView

    private val moodEntries = mutableListOf<MoodEntry>()

    // Mood emojis for the 6 moods
    private val moodEmojis = listOf(
        0x1F600, // 😀
        0x1F60A, // 😊
        0x1F60D, // 😍
        0x1F610, // 😐
        0x1F622, // 😢
        0x1F620,  // 😠

    )

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val view = inflater.inflate(R.layout.fragment_mood, container, false)
        prefs = Prefs(requireContext())

        // Initialize views
        rvMoodEntries = view.findViewById(R.id.rvMoodEntries)
        fabMood = view.findViewById(R.id.fabMood)

        // Initialize mood summary views
        tvDominantMoodEmoji = view.findViewById(R.id.tvDominantMoodEmoji)
        tvDominantMoodText = view.findViewById(R.id.tvDominantMoodText)
        tvMoodPercentage = view.findViewById(R.id.tvMoodPercentage)

        // Setup RecyclerView
        rvMoodEntries.layoutManager = LinearLayoutManager(requireContext())
        adapter = SimpleMoodAdapter { moodEntry ->
            deleteMoodEntry(moodEntry)
        }
        rvMoodEntries.adapter = adapter

        // Setup FAB click listener
        fabMood.setOnClickListener {
            showMoodSelectionDialog()
        }

        // Load existing mood entries
        loadMoodEntries()

        // Update mood summary
        updateMoodSummary()

        return view
    }

    private fun showMoodSelectionDialog() {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_mood, null)
        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()

        // Get views from dialog
        val btnClose = dialogView.findViewById<android.widget.ImageView>(R.id.btnClose)
        val btnMood1 = dialogView.findViewById<TextView>(R.id.btnMood1)
        val btnMood2 = dialogView.findViewById<TextView>(R.id.btnMood2)
        val btnMood3 = dialogView.findViewById<TextView>(R.id.btnMood3)
        val btnMood4 = dialogView.findViewById<TextView>(R.id.btnMood4)
        val btnMood5 = dialogView.findViewById<TextView>(R.id.btnMood5)
        val btnMood6 = dialogView.findViewById<TextView>(R.id.btnMood6)

        val etDescription = dialogView.findViewById<TextInputEditText>(R.id.etMoodDescription)
        val btnCancel = dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnCancel)
        val btnSave = dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnSave)

        var selectedMoodEmoji = moodEmojis[0] // Default to first mood

        // Setup mood button click listeners
        val moodButtons = listOf(btnMood1, btnMood2, btnMood3, btnMood4, btnMood5, btnMood6)
        moodButtons.forEachIndexed { index, button ->
            button.setOnClickListener {
                // Reset all button backgrounds
                moodButtons.forEach { it.isSelected = false }
                // Select current button
                button.isSelected = true
                selectedMoodEmoji = moodEmojis[index]
            }
        }

        // Select first mood by default
        btnMood1.isSelected = true

        // Setup action buttons
        btnClose.setOnClickListener {
            dialog.dismiss()
        }

        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        btnSave.setOnClickListener {
            val description = etDescription.text?.toString()?.trim()
            saveMoodEntry(selectedMoodEmoji, description)
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun saveMoodEntry(emoji: Int, description: String?) {
        val moodEntry = MoodEntry(
            timeMillis = System.currentTimeMillis(),
            emoji = emoji,
            note = if (description.isNullOrEmpty()) null else description
        )

        moodEntries.add(0, moodEntry) // Add to beginning
        prefs.putList(Prefs.KEY_MOODS, moodEntries)

        // Update the adapter
        adapter.submitList(moodEntries.toList())

        // Update mood summary
        updateMoodSummary()
    }

    private fun loadMoodEntries() {
        try {
            val savedEntries = prefs.getList<MoodEntry>(Prefs.KEY_MOODS)
            moodEntries.clear()
            moodEntries.addAll(savedEntries.sortedByDescending { it.timeMillis })
            adapter.submitList(moodEntries.toList())
        } catch (e: Exception) {
            // If loading fails, start with empty list
            moodEntries.clear()
            adapter.submitList(emptyList())
        }
    }

    private fun updateMoodSummary() {
        // Get today's mood entries
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val todayMoods = moodEntries.filter { entry ->
            SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(entry.timeMillis)) == today
        }

        // Update mood count

        if (todayMoods.isEmpty()) {
            // No moods today
            tvDominantMoodEmoji.text = "😊"
            tvDominantMoodText.text = "No mood data"
            tvMoodPercentage.text = "Start tracking your mood!"
            return
        }

        // Count moods for each emoji
        val moodCounts = IntArray(moodEmojis.size)
        todayMoods.forEach { entry ->
            val index = moodEmojis.indexOf(entry.emoji)
            if (index != -1) {
                moodCounts[index]++
            }
        }

        // Find dominant mood
        val maxCount = moodCounts.maxOrNull() ?: 0
        val dominantIndex = moodCounts.indexOf(maxCount)
        val dominantEmoji = if (dominantIndex != -1) moodEmojis[dominantIndex] else moodEmojis[0]

        // Set dominant mood
        tvDominantMoodEmoji.text = String(Character.toChars(dominantEmoji))
        tvDominantMoodText.text = getMoodName(dominantEmoji)
        val percentage = if (todayMoods.size > 0) (maxCount * 100 / todayMoods.size) else 0
        tvMoodPercentage.text = "$percentage% of your day"

        // Count positive, neutral, negative moods
        val positiveCount = moodCounts[0] + moodCounts[1] + moodCounts[2] // 😀, 😊, 😍
        val neutralCount = moodCounts[3] // 😐
        val negativeCount = moodCounts[4] + moodCounts[5] // 😢, 😠

    }

    
    private fun getMoodName(emoji: Int): String {
        return when (emoji) {
            0x1F600 -> "Very Happy"
            0x1F60A -> "Happy"
            0x1F60D -> "In Love"
            0x1F610 -> "Neutral"
            0x1F622 -> "Sad"
            0x1F620 -> "Angry"
            else -> "Unknown"
        }
    }

    private fun deleteMoodEntry(moodEntry: MoodEntry) {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete Mood Entry")
            .setMessage("Are you sure you want to delete this mood entry?")
            .setPositiveButton("Delete") { _, _ ->
                moodEntries.remove(moodEntry)
                prefs.putList(Prefs.KEY_MOODS, moodEntries)
                adapter.submitList(moodEntries.toList())
                updateMoodSummary()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}

class SimpleMoodAdapter(
    private val onDelete: (MoodEntry) -> Unit
) : RecyclerView.Adapter<SimpleMoodAdapter.ViewHolder>() {

    private val moodEntries = mutableListOf<MoodEntry>()

    fun submitList(newEntries: List<MoodEntry>) {
        moodEntries.clear()
        moodEntries.addAll(newEntries)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_mood, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val moodEntry = moodEntries[position]

        // Set emoji
        val emojiString = String(Character.toChars(moodEntry.emoji))
        holder.tvMoodEmoji.text = emojiString

        // Set mood-based background drawable for the entire card
        holder.moodCardLayout.setBackgroundResource(bgFor(moodEntry.emoji))

        // Set time
        val timeFormat = SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault())
        holder.tvMoodTime.text = timeFormat.format(Date(moodEntry.timeMillis))

        // Set note
        if (moodEntry.note.isNullOrEmpty()) {
            holder.tvMoodNote.visibility = View.GONE
        } else {
            holder.tvMoodNote.text = moodEntry.note
            holder.tvMoodNote.visibility = View.VISIBLE
        }

        // Set delete button click listener
        holder.btnDeleteMood.setOnClickListener {
            onDelete(moodEntry)
        }
    }

    @DrawableRes
    private fun bgFor(emoji: Int): Int = when (emoji) {
        0x1F600 -> R.drawable.bg_mood_entry_happy  // 😀
        0x1F60A -> R.drawable.bg_mood_entry_calm   // 😊
        0x1F60D -> R.drawable.bg_mood_entry_love   // 😍
        0x1F610 -> R.drawable.bg_mood_entry_neutral // 😐
        0x1F622 -> R.drawable.bg_mood_entry_sad    // 😢
        0x1F620 -> R.drawable.bg_mood_entry_angry   // 😠
        else -> R.drawable.bg_mood_entry_neutral
    }

    override fun getItemCount() = moodEntries.size

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val moodCardLayout: View = itemView.findViewById(R.id.moodCardLayout)
        val tvMoodEmoji: TextView = itemView.findViewById(R.id.tvMoodEmoji)
        val tvMoodTime: TextView = itemView.findViewById(R.id.tvMoodTime)
        val tvMoodNote: TextView = itemView.findViewById(R.id.tvMoodNote)
        val btnDeleteMood: View = itemView.findViewById(R.id.btnDeleteMood)
    }
}