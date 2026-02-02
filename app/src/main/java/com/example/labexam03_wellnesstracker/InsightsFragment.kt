package com.example.labexam03_wellnesstracker

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.github.mikephil.charting.components.AxisBase
import com.github.mikephil.charting.components.LimitLine
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.ValueFormatter
import java.text.SimpleDateFormat
import java.util.*

class InsightsFragment : Fragment() {

    private lateinit var prefs: Prefs

    // Views
    private lateinit var moodBarChart: com.github.mikephil.charting.charts.BarChart
    private lateinit var tvMoodSummary: TextView

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val v = inflater.inflate(R.layout.fragment_insights, container, false)
        prefs = Prefs(requireContext())

        moodBarChart = v.findViewById(R.id.moodBarChart)
        tvMoodSummary = v.findViewById(R.id.tvMoodSummary)

        setupMoodChart()

        return v
    }

    /** Build a friendly weekly chart (last 7 days) from saved moods */
    private fun setupMoodChart() {
        val allMoods = prefs.getList<MoodEntry>(Prefs.KEY_MOODS)

        // --- Build the last 7 calendar days, newest at right ---
        val dayKeyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val dayLabelFmt = SimpleDateFormat("EEE dd", Locale.getDefault()) // e.g., Mon 30
        val cal = Calendar.getInstance()

        val dayKeys = mutableListOf<String>()     // "yyyy-MM-dd"
        val dayLabels = mutableListOf<String>()   // "Mon 30"

        for (i in 6 downTo 0) {
            cal.time = Date()
            cal.add(Calendar.DAY_OF_YEAR, -i)
            dayKeys += dayKeyFmt.format(cal.time)
            dayLabels += dayLabelFmt.format(cal.time)
        }

        // --- Group moods per day and compute daily average (1..5).
        // For missing days we use 0 for bar chart
        val entries = ArrayList<BarEntry>(7)
        val perDayScores = mutableListOf<Double>() // keep real values for summary

        for ((x, key) in dayKeys.withIndex()) {
            val dayMoods = allMoods.filter {
                dayKeyFmt.format(Date(it.timeMillis)) == key
            }
            if (dayMoods.isEmpty()) {
                entries += BarEntry(x.toFloat(), 0f) // shows 0 height bar
            } else {
                val avg = dayMoods.map { emojiScore(it.emoji) }.average()
                entries += BarEntry(x.toFloat(), avg.toFloat())
                perDayScores += avg
            }
        }

        configureMoodChart(entries, dayLabels, perDayScores)

        // --- Weekly summary (friendly sentence) ---
        if (perDayScores.isNotEmpty()) {
            val weeklyAvg = perDayScores.average()
            val bestIndex = entries
                .withIndex()
                .filter { it.value.y > 0 } // Only bars with data
                .maxByOrNull { it.value.y }?.index ?: -1
            val worstIndex = entries
                .withIndex()
                .filter { it.value.y > 0 } // Only bars with data
                .minByOrNull { it.value.y }?.index ?: -1

            val bestLabel = if (bestIndex >= 0) dayLabels[bestIndex] else "—"
            val worstLabel = if (worstIndex >= 0) dayLabels[worstIndex] else "—"

            val summaryTone = when {
                weeklyAvg >= 4.0 -> "You've been feeling great this week! ${getMoodEmoji(weeklyAvg)}"
                weeklyAvg >= 3.0 -> "Your mood was fairly stable this week ${getMoodEmoji(weeklyAvg)}"
                weeklyAvg >= 2.0 -> "A few challenging days this week ${getMoodEmoji(weeklyAvg)}"
                else -> "It's been a tough week — be kind to yourself 💙"
            }
            tvMoodSummary.text = "$summaryTone\nBest: $bestLabel   •   Toughest: $worstLabel"
        } else {
            tvMoodSummary.text = "Start tracking your mood to see your weekly insights 📊"
        }
    }

    private fun configureMoodChart(
        moodData: List<BarEntry>,
        dayLabels: List<String>,
        perDayScores: List<Double>
    ) {
        // Chart base appearance
        moodBarChart.apply {
            description.isEnabled = false
            legend.isEnabled = false
            setTouchEnabled(true)
            isDragEnabled = true
            setScaleEnabled(false)
            axisRight.isEnabled = false
            setNoDataText("No mood data yet")
            setExtraOffsets(8f, 8f, 8f, 8f)
        }

        // Y axis: 0..5 with emoji labels
        moodBarChart.axisLeft.apply {
            isEnabled = true
            setDrawAxisLine(true)
            setDrawGridLines(true)
            gridColor = Color.parseColor("#E0E0E0")
            textColor = Color.parseColor("#666666")
            axisMinimum = 0f
            axisMaximum = 5f
            setLabelCount(6, true)
            valueFormatter = object : ValueFormatter() {
                override fun getAxisLabel(value: Float, axis: AxisBase?): String {
                    return when (value.toInt()) {
                        0 -> "No Data"
                        1 -> "😢\nSad"
                        2 -> "😠\nAngry"
                        3 -> "😐\nNeutral"
                        4 -> "😊\nHappy"
                        5 -> "😍\nGreat"
                        else -> ""
                    }
                }
            }
        }

        // X axis: Mon 30 ... Sun 05 (always 7 labels, evenly spaced)
        moodBarChart.xAxis.apply {
            position = XAxis.XAxisPosition.BOTTOM
            setDrawAxisLine(true)
            setDrawGridLines(false)
            textColor = Color.parseColor("#666666")
            granularity = 1f
            labelCount = 7
            axisMinimum = -0.5f
            axisMaximum = 6.5f
            valueFormatter = object : ValueFormatter() {
                override fun getAxisLabel(value: Float, axis: AxisBase?): String {
                    val i = value.toInt()
                    return if (i in dayLabels.indices) dayLabels[i] else ""
                }
            }
        }

        // Simple Bar dataset styling
        val dataSet = BarDataSet(moodData, "Mood Trend (7 days)").apply {
            color = Color.parseColor("#2196F3")
            
            // Show value on top of bars (emoji or number)
            setDrawValues(true)
            valueTextSize = 14f
            valueTextColor = Color.parseColor("#333333")
            valueFormatter = object : ValueFormatter() {
                override fun getFormattedValue(value: Float): String {
                    return if (value == 0f) "0" else "${value.toInt()}"
                }
            }

            // Highlight (tap) styling
            isHighlightEnabled = true
            highLightColor = Color.parseColor("#1E3A8A")
        }

        moodBarChart.data = BarData(dataSet)

        // Weekly average dashed line (ignore gaps)
        val weeklyAvg = if (perDayScores.isNotEmpty()) perDayScores.average().toFloat() else Float.NaN
        moodBarChart.axisLeft.removeAllLimitLines()
        if (!weeklyAvg.isNaN()) {
            val ll = LimitLine(weeklyAvg, "Weekly avg ${getMoodEmoji(weeklyAvg.toDouble())}")
            ll.lineColor = Color.parseColor("#1E3A8A")
            ll.textColor = Color.parseColor("#1E3A8A")
            ll.lineWidth = 1.2f
            // <-- This call makes it dashed
            //       dash length  gap  phase offset
            ll.enableDashedLine(14f, 10f, 0f)

            ll.textSize = 10f
            moodBarChart.axisLeft.addLimitLine(ll)
        }

        // Animation + refresh
        moodBarChart.animateY(900)
        moodBarChart.invalidate()
    }

    /** Map your stored mood emoji codepoint to a 1..5 score */
    private fun emojiScore(emoji: Int): Int {
        return when (emoji) {
            0x1F600 -> 5 // 😀
            0x1F60A -> 4 // 😊
            0x1F60D -> 5 // 😍
            0x1F610 -> 3 // 😐
            0x1F622 -> 1 // 😢
            0x1F620 -> 2 // 😠
            else -> 3
        }
    }

    private fun getMoodEmoji(moodValue: Double): String = when {
        moodValue >= 4.5 -> "😍"
        moodValue >= 3.5 -> "😊"
        moodValue >= 2.5 -> "😐"
        moodValue >= 1.5 -> "😢"
        else -> "😠"
    }
}
