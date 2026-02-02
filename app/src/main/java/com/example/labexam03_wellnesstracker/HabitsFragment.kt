package com.example.labexam03_wellnesstracker

// UI animation and Android basics we need
import android.animation.ObjectAnimator
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView

// Support libraries (dialog + fragment + list)
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

// Material components (floating + text inputs)
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.textfield.TextInputEditText

// Date helpers
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Math helper to round numbers
import kotlin.math.roundToInt

// This screen shows and manages the list of habits
class HabitsFragment : Fragment() {

    // Helper class to read/write small saved values (SharedPreferences)
    private lateinit var prefs: Prefs

    // ---------- references to views on the screen ----------
    private lateinit var rv: RecyclerView                // the scrolling list
    private lateinit var adapter: HabitAdapter           // connects data to the list
    private lateinit var tvProgress: TextView            // shows "done/total", e.g., "3/5"
    private lateinit var tvPercentage: TextView          // shows "60%" inside the ring
    private lateinit var progress: ProgressBar           // the circular ring progress bar
    private lateinit var fab: FloatingActionButton       // + button to add a habit
    private lateinit var tvCurrentDate: TextView         // today's date text
    private lateinit var ivFlag: ImageView               // small flag that turns green at 100%

    // ---------- in-memory data ----------
    private val habits = mutableListOf<Habit>()          // all habits we show
    private val completed = mutableSetOf<Long>()         // ids of habits done TODAY only
    private val todayKey: String by lazy {               // string like "20251008"
        dayKey(Date())
    }

    // Called when Android needs us to create the screen UI
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, saved: Bundle?): View {
        // Inflate (build) the XML layout into a real View
        val v = inflater.inflate(R.layout.fragment_habits, container, false)

        // Set up our small storage helper to read/save data on the device
        prefs = Prefs(requireContext())

        // ---- find views from the layout so we can change them in code ----
        rv = v.findViewById(R.id.rv)
        progress = v.findViewById(R.id.progress)
        tvProgress = v.findViewById(R.id.tvProgress)
        tvPercentage = v.findViewById(R.id.tvPercentage)
        fab = v.findViewById(R.id.fabAdd)
        tvCurrentDate = v.findViewById(R.id.tvCurrentDate)
        ivFlag = v.findViewById(R.id.ivFlag)

        // Show today's date in the header (e.g., "October 08, 2025")
        updateCurrentDate()

        // ---- load saved data from the phone ----
        habits.clear()                                         // start fresh
        habits.addAll(prefs.getList(Prefs.KEY_HABITS))         // read the saved list of habits

        completed.clear()                                      // start fresh
        // read today's completed habit IDs from key like "completed_20251008"
        completed.addAll(prefs.getList<Long>(completedKey(todayKey)))

        // ---- hook the data to the RecyclerView (list) ----
        adapter = HabitAdapter(
            habits.toMutableList(),        // items to show
            completed,                     // set of done ids (for today)
            onToggle = { h, checked ->     // user tapped the circle; toggle done/undone
                if (checked) completed.add(h.id) else completed.remove(h.id) // update set
                saveCompleted()                                            // save to storage
                updateHeader(animated = true)                              // refresh ring and texts
                if (isAllDone()) showCongrats()                            // if 100%, celebrate
            },
            onEdit = { h ->                // user picked "Edit" in the 3-dot menu
                showHabitDialog(edit = h)  // open dialog with fields prefilled
            },
            onDelete = { h ->              // user picked "Delete" in the 3-dot menu
                habits.remove(h)           // remove from our list in memory
                completed.remove(h.id)     // also remove from today's completed set
                adapter.removeHabit(h)     // tell the list to visually remove the row
                saveHabits()               // save the new habits list
                saveCompleted()            // save today's completed set
                updateHeader(animated = true) // update ring and texts
            }
        )

        // vertical list arrangement
        rv.layoutManager = LinearLayoutManager(requireContext())
        // connect adapter to the RecyclerView
        rv.adapter = adapter

        // When user taps the floating + button, open the add dialog
        fab.setOnClickListener { showHabitDialog() }

        // Paint the header (numbers and ring) the first time (no animation needed)
        updateHeader(animated = false)

        // Return the root view for Android to display
        return v
    }

    // ---------- small helpers to save data ----------
    // Save the entire list of habits to SharedPreferences as JSON under key "habits"
    private fun saveHabits() = prefs.putList(Prefs.KEY_HABITS, habits)

    // Save today's completed habit IDs as JSON under key like "completed_20251008"
    private fun saveCompleted() = prefs.putList(completedKey(todayKey), completed.toList())

    // Build the key string for a given day (prefix + date)
    private fun completedKey(dayKey: String) = Prefs.KEY_COMPLETED_PREFIX + dayKey

    // ---------- update the top progress card ----------
    private fun updateHeader(animated: Boolean) {
        val done = completed.size                  // how many habits done today
        val total = habits.size                    // how many habits exist
        val pct = if (total > 0)                   // protect from divide-by-zero
            (done * 100f / total).roundToInt()
        else 0

        // Left side: show "done/total" like "3/5"
        tvProgress.text = "$done/$total"

        // Inside the ring: show "60%"
        tvPercentage.text = "$pct%"

        // Flag: green when 100%, grey otherwise
        if (pct == 100 && total > 0) {
            ivFlag.alpha = 1.0f
            ivFlag.setColorFilter(android.graphics.Color.parseColor("#4CAF50"))
        } else {
            ivFlag.alpha = 0.7f
            ivFlag.setColorFilter(android.graphics.Color.parseColor("#9E9E9E"))
        }

        // Change the ring to the new percentage (with a short animation if asked)
        if (animated) {
            ObjectAnimator.ofInt(
                progress,                   // which view to animate
                "progress",                 // which property (the bar's progress)
                progress.progress,          // start value (current)
                pct                         // end value (target)
            ).apply {
                duration = 500                                  // 0.5 second
                interpolator = AccelerateDecelerateInterpolator()// smooth in/out
                start()                                         // go!
            }
        } else {
            progress.progress = pct          // no animation, just set the value
        }
    }

    // True if there is at least one habit AND all of them are done today
    private fun isAllDone(): Boolean = habits.isNotEmpty() && completed.size == habits.size

    // Show a small "congrats" popup and bounce the ring a bit
    private fun showCongrats() {
        val dialog = AlertDialog.Builder(requireContext())
            .setTitle("Great, you've done it! 🎉")
            .setMessage("All habits for the day are complete. Keep the streak going!")
            .setPositiveButton("Nice!") { d, _ -> d.dismiss() }
            .create()
        dialog.show()

        // Tiny bounce animation on the ring for fun
        progress.animate()
            .scaleX(1.05f).scaleY(1.2f).setDuration(120)
            .withEndAction {
                progress.animate().scaleX(1f).scaleY(1f).setDuration(150).start()
            }.start()
    }

    // ---------- add/edit dialog ----------
    private fun showHabitDialog(edit: Habit? = null) {
        // Build the dialog UI from XML
        val dView = layoutInflater.inflate(R.layout.dialog_habit, null)

        // Get references to the two text fields
        val etName = dView.findViewById<TextInputEditText>(R.id.etName)
        val etDescription = dView.findViewById<TextInputEditText>(R.id.etDescription)

        // If we are editing, pre-fill the fields with the existing values
        if (edit != null) {
            etName.setText(edit.name)
            etDescription.setText(edit.description ?: "")
        }

        // Build and show the actual dialog
        AlertDialog.Builder(requireContext())
            .setTitle(if (edit == null) "Add Habit" else "Edit Habit")
            .setView(dView)
            .setPositiveButton("Save") { dlg, _ ->
                // Read what the user typed
                val name = etName.text?.toString()?.trim().orEmpty()
                val description = etDescription.text?.toString()?.trim()
                    ?.takeIf { it.isNotEmpty() } // keep null if empty

                // Only continue if name is not empty
                if (name.isNotEmpty()) {
                    if (edit == null) {
                        // ADD: make a new Habit with a unique id (current time in ms)
                        val newHabit = Habit(
                            id = System.currentTimeMillis(),
                            name = name,
                            description = description
                        )
                        habits.add(newHabit)         // update in-memory list
                        adapter.addHabit(newHabit)   // update the visible list
                    } else {
                        // EDIT: change fields of the existing habit object
                        edit.name = name
                        edit.description = description
                        adapter.updateHabit(edit)    // refresh that row
                    }
                    saveHabits()                     // persist the full list
                    updateHeader(animated = true)    // refresh header
                }
                dlg.dismiss()                        // close the dialog
            }
            .setNegativeButton("Cancel", null)       // just close on cancel
            .show()
    }

    // ---------- tiny utilities ----------
    // Make a date string like "20251008" for keys
    private fun dayKey(date: Date): String =
        SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(date)

    // Put today's pretty date into the header label
    private fun updateCurrentDate() {
        val calendar = java.util.Calendar.getInstance()
        val dateFormat = java.text.SimpleDateFormat("MMMM dd, yyyy", java.util.Locale.getDefault())
        val currentDate = dateFormat.format(calendar.time)
        tvCurrentDate.text = currentDate
    }
}
