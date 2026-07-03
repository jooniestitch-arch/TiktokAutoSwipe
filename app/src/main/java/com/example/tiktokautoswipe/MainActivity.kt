package com.example.tiktokautoswipe

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.view.accessibility.AccessibilityManager
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import com.example.tiktokautoswipe.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val uiHandler = Handler(Looper.getMainLooper())

    private val refreshLogRunnable = object : Runnable {
        override fun run() {
            refreshLog()
            uiHandler.postDelayed(this, 2000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.intervalEditText.setText(PrefsStore.getIntervalSeconds(this).toString())
        binding.enableSwitch.isChecked = PrefsStore.isEnabled(this)

        binding.intervalEditText.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) saveInterval()
        }

        binding.enableSwitch.setOnCheckedChangeListener { _, isChecked ->
            PrefsStore.setEnabled(this, isChecked)
        }

        binding.openAccessibilitySettingsButton.setOnClickListener {
            startActivity(android.content.Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        binding.exportCsvButton.setOnClickListener {
            shareCsv()
        }
    }

    private fun shareCsv() {
        val file = CsvLogger.getCsvFile(this)
        val uri = FileProvider.getUriForFile(
            this,
            "com.example.tiktokautoswipe.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(shareIntent, "Export CSV"))
    }

    override fun onResume() {
        super.onResume()
        updateServiceStatusText()
        refreshLog()
        uiHandler.post(refreshLogRunnable)
    }

    override fun onPause() {
        super.onPause()
        saveInterval()
        uiHandler.removeCallbacks(refreshLogRunnable)
    }

    private fun saveInterval() {
        val text = binding.intervalEditText.text.toString()
        val seconds = text.toIntOrNull()
        if (seconds != null && seconds > 0) {
            PrefsStore.setIntervalSeconds(this, seconds)
        } else {
            binding.intervalEditText.setText(PrefsStore.getIntervalSeconds(this).toString())
        }
    }

    private fun refreshLog() {
        val lines = PrefsStore.getLog(this)
        binding.logText.text = if (lines.isEmpty()) "No swipes yet." else lines.joinToString("\n")
        binding.csvRowCountText.text = "CSV rows logged: ${CsvLogger.rowCount(this)}"
    }

    private fun updateServiceStatusText() {
        val enabled = isAccessibilityServiceEnabled()
        binding.serviceStatusText.text = if (enabled) {
            "Status: enabled ✓"
        } else {
            "Status: not enabled — tap the button below and turn on \"TikTok Auto Swipe\""
        }
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val expectedComponentName = ComponentName(this, AutoSwipeAccessibilityService::class.java)
        val enabledServicesSetting = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val colonSplitter = TextUtils.SimpleStringSplitter(':')
        colonSplitter.setString(enabledServicesSetting)
        while (colonSplitter.hasNext()) {
            val componentNameString = colonSplitter.next()
            val enabledComponent = ComponentName.unflattenFromString(componentNameString)
            if (enabledComponent != null && enabledComponent == expectedComponentName) {
                return true
            }
        }
        return false
    }
}
