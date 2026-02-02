package com.example.labexam03_wellnesstracker

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.*
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.google.android.material.button.MaterialButton
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.progressindicator.CircularProgressIndicator
import com.google.android.material.snackbar.Snackbar
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

class HydrationFragment : Fragment() {

    private lateinit var prefs: Prefs
    private lateinit var sw: MaterialSwitch
    private lateinit var tvStatus: TextView
    private lateinit var etInterval: EditText
    private lateinit var btnApply: MaterialButton

    // Countdown timer views
    private lateinit var layoutNextNotification: LinearLayout
    private lateinit var tvNextTime: TextView
    private lateinit var layoutCountdown: LinearLayout
    private lateinit var tvCountdown: TextView

    // Water counter views
    private lateinit var progressWater: CircularProgressIndicator
    private lateinit var tvWaterPercentage: TextView
    private lateinit var tvGlassesDrunk: TextView
    private lateinit var tvWaterAmount: TextView
    private lateinit var btnDrinkWater: MaterialButton
    private lateinit var btnResetWater: MaterialButton

    // Countdown timer
    private val countdownHandler = Handler(Looper.getMainLooper())
    private var countdownRunnable: Runnable? = null

    // Water tracking constants
    private val GLASSES_PER_DAY = 8
    private val ML_PER_GLASS = 200

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, saved: Bundle?): View {
        val v = inflater.inflate(R.layout.fragment_hydration, container, false)
        prefs = Prefs(requireContext())

        sw = v.findViewById(R.id.swEnable)
        tvStatus = v.findViewById(R.id.tvStatus)
        etInterval = v.findViewById(R.id.etInterval)
        btnApply = v.findViewById(R.id.btnApply)

        layoutNextNotification = v.findViewById(R.id.layoutNextNotification)
        tvNextTime = v.findViewById(R.id.tvNextTime)
        layoutCountdown = v.findViewById(R.id.layoutCountdown)
        tvCountdown = v.findViewById(R.id.tvCountdown)

        progressWater = v.findViewById(R.id.progressWater)
        tvWaterPercentage = v.findViewById(R.id.tvWaterPercentage)
        tvGlassesDrunk = v.findViewById(R.id.tvGlassesDrunk)
        tvWaterAmount = v.findViewById(R.id.tvWaterAmount)
        btnDrinkWater = v.findViewById(R.id.btnDrinkWater)
        btnResetWater = v.findViewById(R.id.btnResetWater)

        sw.isChecked = prefs.getBoolean(Prefs.KEY_HYDRATION_ENABLED, false)
        etInterval.setText((prefs.getString(Prefs.KEY_HYDRATION_INTERVAL_MIN, "60")).toString())
        updateStatus()
        setupWaterCounter()

        // React immediately to switch toggle (with validation)
        sw.setOnCheckedChangeListener { _, isChecked ->
            prefs.putBoolean(Prefs.KEY_HYDRATION_ENABLED, isChecked)
            if (isChecked) {
                val minutes = readIntervalOrShowError(v) ?: run {
                    // invalid -> turn switch back off and stop
                    sw.isChecked = false
                    tvStatus.text = "Reminders are off"
                    return@setOnCheckedChangeListener
                }
                // Save valid value, set next-allowed time = now + interval, then schedule
                prefs.putString(Prefs.KEY_HYDRATION_INTERVAL_MIN, minutes.toString())
                val nextAt = System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(minutes)
                prefs.putString(Prefs.KEY_HYDRATION_NEXT_AT, nextAt.toString())

                schedule(minutes)
                startCountdownTimer(minutes)
                layoutNextNotification.visibility = View.VISIBLE
                layoutCountdown.visibility = View.VISIBLE
                tvStatus.text = "Active every $minutes minutes"
            } else {
                cancel()
                stopCountdownTimer()
                layoutNextNotification.visibility = View.GONE
                layoutCountdown.visibility = View.GONE
                tvStatus.text = "Reminders are off"
            }
        }

        btnApply.setOnClickListener {
            val enabled = sw.isChecked
            if (!enabled) {
                prefs.putBoolean(Prefs.KEY_HYDRATION_ENABLED, false)
                cancel()
                Snackbar.make(v, "⚠️ Hydration reminders turned off", Snackbar.LENGTH_SHORT).show()
                updateStatus()
                return@setOnClickListener
            }

            // Enabled => must validate minutes
            val minutes = readIntervalOrShowError(v) ?: return@setOnClickListener

            prefs.putBoolean(Prefs.KEY_HYDRATION_ENABLED, true)
            prefs.putString(Prefs.KEY_HYDRATION_INTERVAL_MIN, minutes.toString())
            // Reset next-allowed time so first notification waits a full interval
            val nextAt = System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(minutes)
            prefs.putString(Prefs.KEY_HYDRATION_NEXT_AT, nextAt.toString())

            schedule(minutes)

            Snackbar.make(v, "💧 Reminder saved!", Snackbar.LENGTH_SHORT)
                .setActionTextColor(ContextCompat.getColor(requireContext(), R.color.secondaryColor))
                .show()

            updateStatus()
        }

        requestPostNotifPermissionIfNeeded()
        return v
    }

    /** Validate minutes (>=1 for testing; use >=15 for production). */
    private fun readIntervalOrShowError(anchor: View): Long? {
        val raw = etInterval.text?.toString()?.trim()
        val value = raw?.toLongOrNull()
        return when {
            value == null -> {
                etInterval.error = "Please enter a number"
                Snackbar.make(anchor, "Enter minutes as a number", Snackbar.LENGTH_SHORT).show()
                null
            }
            value < 15 -> {
                etInterval.error = "Minimum is 15 minute"
                Snackbar.make(anchor, "Reminder interval must be at least 1 minute (testing).", Snackbar.LENGTH_SHORT).show()
                null
            }
            else -> {
                etInterval.error = null
                value
            }
        }
    }

    private fun setupWaterCounter() {
        progressWater.max = 100
        updateWaterProgress()
        btnDrinkWater.setOnClickListener { drinkWater() }
        btnResetWater.setOnClickListener { resetWater() }
    }

    private fun drinkWater() {
        val today = getTodayKey()
        val currentGlasses = prefs.getInt("water_glasses_$today", 0)
        val newGlasses = currentGlasses + 1
        prefs.putInt("water_glasses_$today", newGlasses)
        updateWaterProgress()
        btnDrinkWater.text = "💧 Great! +1 Glass"
        btnDrinkWater.postDelayed({ btnDrinkWater.text = "💧 Drink Water" }, 2000)
    }

    private fun updateWaterProgress() {
        val today = getTodayKey()
        val glassesDrunk = prefs.getInt("water_glasses_$today", 0)
        val mlDrunk = glassesDrunk * ML_PER_GLASS
        val percentage = ((glassesDrunk.toFloat() / GLASSES_PER_DAY) * 100).toInt()

        progressWater.setProgress(percentage.coerceAtMost(100), true)
        tvWaterPercentage.text = "${percentage.coerceAtMost(100)}%"
        tvGlassesDrunk.text = glassesDrunk.toString()
        tvWaterAmount.text = mlDrunk.toString()

        when {
            glassesDrunk >= GLASSES_PER_DAY -> btnDrinkWater.text = "🎉 Goal Achieved!"
            glassesDrunk >= GLASSES_PER_DAY * 2 -> btnDrinkWater.text = "💧 Hydration Master!"
            else -> btnDrinkWater.text = "💧 Drink Water"
        }
        btnDrinkWater.isEnabled = true
    }

    private fun resetWater() {
        val today = getTodayKey()
        prefs.putInt("water_glasses_$today", 0)
        updateWaterProgress()
        btnResetWater.text = "🔁 Reset!"
        btnResetWater.postDelayed({ btnResetWater.text = "🔁 Reset" }, 1500)
    }

    private fun getTodayKey(): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return dateFormat.format(Date())
    }

    private fun updateStatus() {
        val enabled = sw.isChecked
        val minutes = prefs.getString(Prefs.KEY_HYDRATION_INTERVAL_MIN, "60").toLongOrNull() ?: 60
        tvStatus.text = if (enabled) "Active every $minutes minutes" else "Reminders are off"

        if (enabled) {
            layoutNextNotification.visibility = View.VISIBLE
            layoutCountdown.visibility = View.VISIBLE

            // Align countdown to stored next-allowed time
            val storedNextAt = prefs.getString(Prefs.KEY_HYDRATION_NEXT_AT, "0").toLongOrNull() ?: 0L
            val now = System.currentTimeMillis()
            val minutesForCountdown = if (storedNextAt > now) {
                TimeUnit.MILLISECONDS.toMinutes(storedNextAt - now).coerceAtLeast(15)
            } else {
                minutes
            }
            updateNextNotificationTime(minutesForCountdown)
            startCountdownTimer(minutesForCountdown)
        } else {
            layoutNextNotification.visibility = View.GONE
            layoutCountdown.visibility = View.GONE
            stopCountdownTimer()
        }
    }

    /** Use PeriodicWork for >=15min, OneTimeWork for <15min (testing). */
    private fun schedule(intervalMin: Long) {
        val wm = WorkManager.getInstance(requireContext())

        // First, cancel any quick work so we don’t double schedule
        wm.cancelUniqueWork("hydration_quick")

        if (intervalMin >= 15) {
            val req = PeriodicWorkRequestBuilder<HydrationReminderWorker>(
                intervalMin, TimeUnit.MINUTES
            ).build()
            wm.enqueueUniquePeriodicWork(
                "hydration_work",
                ExistingPeriodicWorkPolicy.UPDATE,
                req
            )
        } else {
            // Short-interval testing path
            wm.cancelUniqueWork("hydration_work") // ensure periodic is not running
            val req = OneTimeWorkRequestBuilder<HydrationReminderWorker>()
                .setInitialDelay(intervalMin, TimeUnit.MINUTES)
                .build()
            wm.enqueueUniqueWork(
                "hydration_quick",
                ExistingWorkPolicy.REPLACE,
                req
            )
        }
    }

    private fun cancel() {
        val wm = WorkManager.getInstance(requireContext())
        wm.cancelUniqueWork("hydration_work")
        wm.cancelUniqueWork("hydration_quick")
    }

    private fun requestPostNotifPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1001)
        }
    }

    private fun startCountdownTimer(minutes: Long) {
        val now = System.currentTimeMillis()
        val storedNext = prefs.getString(Prefs.KEY_HYDRATION_NEXT_AT, "0").toLongOrNull() ?: 0L
        val endTime = if (storedNext > now) storedNext else now + TimeUnit.MINUTES.toMillis(minutes)

        // keep prefs in sync
        prefs.putString(Prefs.KEY_HYDRATION_NEXT_AT, endTime.toString())

        updateNextNotificationTime(
            TimeUnit.MILLISECONDS.toMinutes(endTime - now).coerceAtLeast(1)
        )
        scheduleCountdownAnimation(endTime)
    }

    private fun updateNextNotificationTime(minutes: Long) {
        val nextTime = Date(System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(minutes))
        val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
        tvNextTime.text = timeFormat.format(nextTime)
    }

    private fun scheduleCountdownAnimation(endTime: Long) {
        countdownRunnable?.let {
            countdownHandler.removeCallbacks(it)
            countdownRunnable = null
        }

        countdownRunnable = object : Runnable {
            override fun run() {
                val remainingTime = endTime - System.currentTimeMillis()

                if (remainingTime > 0) {
                    val minutes = TimeUnit.MILLISECONDS.toMinutes(remainingTime)
                    val seconds = TimeUnit.MILLISECONDS.toSeconds(remainingTime) % 60
                    tvCountdown.text = String.format("%02d:%02d", minutes, seconds)
                    countdownHandler.postDelayed(this, 1000)
                } else {
                    tvCountdown.text = "00:00"
                    if (sw.isChecked) {
                        val intervalMinutes = prefs.getString(Prefs.KEY_HYDRATION_INTERVAL_MIN, "60")
                            .toLongOrNull()?.coerceAtLeast(15) ?: 60  // allow 1 min for testing
                        val newEndTime = System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(intervalMinutes)
                        prefs.putString(Prefs.KEY_HYDRATION_NEXT_AT, newEndTime.toString())
                        updateNextNotificationTime(intervalMinutes)
                        scheduleCountdownAnimation(newEndTime)
                    }
                }
            }
        }
        countdownHandler.post(countdownRunnable!!)
    }

    private fun stopCountdownTimer() {
        countdownRunnable?.let {
            countdownHandler.removeCallbacks(it)
            countdownRunnable = null
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        stopCountdownTimer()
    }
}
