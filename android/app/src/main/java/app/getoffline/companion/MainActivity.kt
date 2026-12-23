package app.getoffline.companion

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CountDownTimer
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var content: LinearLayout
    private lateinit var timerText: TextView
    private lateinit var statusText: TextView
    private lateinit var startButton: Button
    private var breakTimer: CountDownTimer? = null
    private var remainingMillis = BREAK_DURATION_MILLIS
    private var isRunning = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        render()
        handleNudgeSettings(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNudgeSettings(intent)
    }

    override fun onDestroy() {
        breakTimer?.cancel()
        super.onDestroy()
    }

    private fun handleNudgeSettings(source: Intent?) {
        val uri: Uri = source?.data ?: return
        if (uri.scheme != "getoffline" || uri.host != "nudge" || uri.path != "/settings") return

        val enabled = uri.getQueryParameter("enabled") == "true"
        val first = (uri.getQueryParameter("first")?.toIntOrNull() ?: 30).coerceIn(5, 240)
        val repeat = (uri.getQueryParameter("repeat")?.toIntOrNull() ?: 30).coerceIn(5, 240)
        NudgeScheduler.saveSettings(this, enabled, first, repeat)

        if (!enabled) {
            statusText.text = "Gentle nudges are turned off. You can turn them on again from GetOffline."
            return
        }

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            statusText.text = "Allow notifications to receive gentle nudges. No usage or screen-time access is requested."
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), NOTIFICATION_PERMISSION_REQUEST)
        } else {
            NudgeScheduler.scheduleFirst(this)
            statusText.text = "Settings received. Your first gentle nudge is scheduled for $first minutes from now."
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == NOTIFICATION_PERMISSION_REQUEST) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                NudgeScheduler.scheduleFirst(this)
                statusText.text = "Notifications allowed. Your gentle nudge schedule is active."
            } else {
                NudgeScheduler.cancel(this)
                NudgeScheduler.disable(this)
                statusText.text = "Notifications were not allowed, so nudges remain off. You can change this in Android Settings."
            }
        }
    }

    private fun render() {
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP
            setPadding(32, 48, 32, 32)
        }

        addText("GetOffline Nudge", 28f, true)
        addText("A little space away from your screen.", 17f, false)
        addText(
            "Gentle reminders are controlled from GetOffline. This app does not monitor your phone, read app usage, or collect screen-time data.",
            15f,
            false
        )

        addText("Nudge status", 20f, true)
        statusText = addText(
            if (NudgeScheduler.isEnabled(this)) "Gentle nudges are enabled." else "Gentle nudges are off. Turn them on from GetOffline → Me.",
            15f,
            false
        )

        addText("Your offline break", 20f, true)
        timerText = addText("20:00", 44f, true)
        addText("When you're ready, start a 20-minute break. Put your phone aside and enjoy the world around you.", 15f, false)

        startButton = addButton("Start 20-minute break") {
            if (isRunning) pauseBreak() else startBreak()
        }
        addButton("Reset timer") {
            breakTimer?.cancel()
            remainingMillis = BREAK_DURATION_MILLIS
            isRunning = false
            updateTimerDisplay()
            startButton.text = "Start 20-minute break"
        }

        addText("Explore GetOffline", 20f, true)
        addText("Find offline events and activities, and make plans with people around you.", 15f, false)
        addButton("Open GetOffline") {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(GETOFFLINE_URL)))
        }
        addButton("Share GetOffline") {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, "Discover offline events and activities with GetOffline: $GETOFFLINE_URL")
            }
            startActivity(Intent.createChooser(sendIntent, "Share GetOffline"))
        }

        addText(
            "Privacy first: only Android notification permission is used for nudges. No Usage Access, Accessibility, or overlay permission.",
            13f,
            false
        )
        setContentView(content)
        updateTimerDisplay()
    }

    private fun startBreak() {
        if (remainingMillis <= 0L) remainingMillis = BREAK_DURATION_MILLIS
        isRunning = true
        startButton.text = "Pause break"
        breakTimer?.cancel()
        breakTimer = object : CountDownTimer(remainingMillis, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                remainingMillis = millisUntilFinished
                updateTimerDisplay()
            }
            override fun onFinish() {
                remainingMillis = 0L
                isRunning = false
                updateTimerDisplay()
                startButton.text = "Start another break"
            }
        }.start()
    }

    private fun pauseBreak() {
        breakTimer?.cancel()
        isRunning = false
        startButton.text = "Resume break"
    }

    private fun updateTimerDisplay() {
        val totalSeconds = (remainingMillis / 1000L).coerceAtLeast(0L)
        timerText.text = "%02d:%02d".format(totalSeconds / 60L, totalSeconds % 60L)
    }

    private fun addText(value: String, size: Float, bold: Boolean): TextView {
        val view = TextView(this).apply {
            text = value
            textSize = size
            setPadding(0, 10, 0, 10)
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        content.addView(view, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        return view
    }

    private fun addButton(label: String, action: () -> Unit): Button {
        val button = Button(this).apply {
            text = label
            setOnClickListener { action() }
        }
        content.addView(button, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        return button
    }

    companion object {
        private const val BREAK_DURATION_MILLIS = 20 * 60 * 1000L
        private const val NOTIFICATION_PERMISSION_REQUEST = 88
        private const val GETOFFLINE_URL = "https://getoffline.tulasianand6.workers.dev/"
    }
}
