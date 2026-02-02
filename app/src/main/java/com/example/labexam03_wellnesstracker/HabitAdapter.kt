package com.example.labexam03_wellnesstracker

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView

class HabitAdapter(
    private val items: MutableList<Habit>,
    private val completedToday: MutableSet<Long>,
    private val onToggle: (Habit, Boolean) -> Unit,
    private val onEdit: (Habit) -> Unit,
    private val onDelete: (Habit) -> Unit
) : RecyclerView.Adapter<HabitAdapter.VH>() {

    private val all: MutableList<Habit> = items.toMutableList()

    inner class VH(v: View) : RecyclerView.ViewHolder(v) {
        val title: TextView = v.findViewById(R.id.title)
        val description: TextView = v.findViewById(R.id.description)
        val ivIcon: ImageView = v.findViewById(R.id.ivIcon)
        val statusCircle: View = v.findViewById(R.id.statusCircle)
        val statusIndicator: View = v.findViewById(R.id.statusIndicator)
        val btnMenu: ImageView = v.findViewById(R.id.btnMenu)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_habit, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(h: VH, pos: Int) {
        val item = items[pos]
        h.title.text = item.name

        // Show description if available
        if (!item.description.isNullOrBlank()) {
            h.description.text = item.description
            h.description.visibility = View.VISIBLE
        } else {
            h.description.visibility = View.GONE
        }

        // Set icon and color based on habit name (simple mapping) using colors.xml resources
        val (iconRes, colorRes) = when {
            item.name.contains("water", ignoreCase = true) ||
                    item.name.contains("drink", ignoreCase = true) ->
                R.drawable.ic_water to R.color.waterDark         // deep blue from colors.xml

            item.name.contains("exercise", ignoreCase = true) ||
                    item.name.contains("workout", ignoreCase = true) ->
                R.drawable.ic_exercise to R.color.habitExercise    // orange/yellow tone

            item.name.contains("read", ignoreCase = true) ||
                    item.name.contains("book", ignoreCase = true) ->
                R.drawable.ic_book to R.color.habitRead  // purple tone

            item.name.contains("sleep", ignoreCase = true) ||
                    item.name.contains("rest", ignoreCase = true) ->
                R.drawable.ic_sleep to R.color.habitSleep          // deep purple-blue

            item.name.contains("meditate", ignoreCase = true) ||
                    item.name.contains("mindful", ignoreCase = true) ->
                R.drawable.ic_meditation to R.color.habitMeditate   // aqua/cyan

            item.name.contains("eat", ignoreCase = true) ||
                    item.name.contains("food", ignoreCase = true) ->
                R.drawable.ic_habits to R.color.habitEat        // red

            item.name.contains("study", ignoreCase = true) ||
                    item.name.contains("learn", ignoreCase = true) ->
                R.drawable.ic_book to R.color.habitStudy           // blue

            else -> R.drawable.ic_habits to R.color.habitDefault   // default accent
        }

        val ctx = h.itemView.context
        h.ivIcon.setImageResource(iconRes)
        h.ivIcon.setColorFilter(ContextCompat.getColor(ctx, colorRes))

        // Set up status circle and indicator
        val statusCircle = h.itemView.findViewById<View>(R.id.statusCircle)
        val statusIndicator = h.itemView.findViewById<View>(R.id.statusIndicator)

        // Set status based on completion
        val isCompleted = completedToday.contains(item.id)
        if (isCompleted) {
            statusCircle.setBackgroundResource(R.drawable.status_circle_checked)
            statusIndicator.setBackgroundColor(
                ContextCompat.getColor(ctx, R.color.successColor)
            )
        } else {
            statusCircle.setBackgroundResource(R.drawable.status_circle_unchecked)
            statusIndicator.setBackgroundColor(
                ContextCompat.getColor(ctx, R.color.uncheckedLineColor)
            )
        }

        // Toggle completion
        statusCircle.setOnClickListener {
            val newChecked = !completedToday.contains(item.id)
            onToggle(item, newChecked)
            // Update the UI immediately for better responsiveness
            notifyItemChanged(pos)
        }

        // Three-dot menu
        h.btnMenu.setOnClickListener {
            showEditDeleteMenu(ctx, item, pos)
        }
    }

    override fun getItemCount() = items.size

    fun submitFullList(newAll: List<Habit>) {
        all.clear()
        all.addAll(newAll)
        items.clear()
        items.addAll(newAll)
        notifyDataSetChanged()
    }

    fun addHabit(habit: Habit) {
        all.add(habit)
        items.add(habit)
        notifyItemInserted(items.size - 1)
    }

    fun updateHabit(habit: Habit) {
        val index = items.indexOfFirst { it.id == habit.id }
        if (index != -1) {
            items[index] = habit
            notifyItemChanged(index)
        }
        val allIndex = all.indexOfFirst { it.id == habit.id }
        if (allIndex != -1) {
            all[allIndex] = habit
        }
    }

    fun removeHabit(habit: Habit) {
        val index = items.indexOfFirst { it.id == habit.id }
        if (index != -1) {
            items.removeAt(index)
            notifyItemRemoved(index)
        }
        all.removeAll { it.id == habit.id }
    }

    fun filter(query: String) {
        val q = query.trim().lowercase()
        items.clear()
        if (q.isEmpty()) items.addAll(all)
        else items.addAll(all.filter { it.name.lowercase().contains(q) })
        notifyDataSetChanged()
    }

    private fun showEditDeleteMenu(context: Context, habit: Habit, position: Int) {
        val options = arrayOf("Edit", "Delete")
        AlertDialog.Builder(context)
            .setTitle("Habit Options")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> onEdit(habit) // Edit
                    1 -> {
                        // Delete confirmation
                        AlertDialog.Builder(context)
                            .setTitle("Delete Habit")
                            .setMessage("Are you sure you want to delete '${habit.name}'?")
                            .setPositiveButton("Delete") { _, _ ->
                                onDelete(habit)
                            }
                            .setNegativeButton("Cancel", null)
                            .show()
                    }
                }
            }
            .show()
    }
}
