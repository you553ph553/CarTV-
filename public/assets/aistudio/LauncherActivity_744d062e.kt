package com.kododake.aabrowser

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.kododake.aabrowser.car.CarCommand
import com.kododake.aabrowser.car.CarCommandTarget
import com.kododake.aabrowser.car.CarKeys

/** Écran de démarrage : choisir Browser ou LiveIPTV. */
class LauncherActivity : Activity(), CarCommandTarget {

    private lateinit var browserTile: View
    private lateinit var iptvTile: View
    private lateinit var keyInfo: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        browserTile = tile(R.mipmap.ic_launcher, R.string.chooser_browser) {
            startActivity(Intent(this, MainActivity::class.java))
        }
        iptvTile = tile(R.mipmap.iptv_ic_launcher, R.string.chooser_iptv) {
            startActivity(Intent(this, com.example.MainActivity::class.java))
        }
        val row = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            addView(browserTile, tileParams())
            addView(iptvTile, tileParams())
        }
        keyInfo = text(getString(R.string.chooser_hint), 14f, Color.LTGRAY)
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.rgb(16, 18, 24))
            fitsSystemWindows = true
            setPadding(dp(16), dp(16), dp(16), dp(16))
            addView(text(getString(R.string.chooser_title), 24f, Color.WHITE))
            addView(row, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            addView(keyInfo)
        })
        browserTile.requestFocus()
    }

    override fun onResume() {
        super.onResume()
        CarKeys.onButtonReceived = { name -> keyInfo.text = getString(R.string.chooser_last_button, name) }
    }

    override fun onPause() {
        CarKeys.onButtonReceived = null
        super.onPause()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean =
        CarKeys.onKey(event) || super.dispatchKeyEvent(event)

    override fun onCarCommand(command: CarCommand): Boolean {
        when (command) {
            CarCommand.NEXT, CarCommand.PREVIOUS -> {
                val other = if (browserTile.isFocused) iptvTile else browserTile
                other.requestFocusFromTouch()
            }
            CarCommand.SELECT -> (currentFocus ?: browserTile).performClick()
            CarCommand.BACK -> finish()
        }
        return true
    }

    private fun tile(icon: Int, label: Int, onClick: () -> Unit): View =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(16), dp(16), dp(16))
            setBackgroundResource(R.drawable.chooser_tile)
            isFocusable = true
            isClickable = true
            setOnClickListener { onClick() }
            addView(ImageView(this@LauncherActivity).apply { setImageResource(icon) }, LinearLayout.LayoutParams(dp(112), dp(112)))
            addView(text(getString(label), 20f, Color.WHITE))
        }

    private fun tileParams() = LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply {
        setMargins(dp(12), dp(16), dp(12), dp(16))
    }

    private fun text(value: String, size: Float, color: Int) = TextView(this).apply {
        text = value
        textSize = size
        gravity = Gravity.CENTER
        setTextColor(color)
        setPadding(0, dp(8), 0, 0)
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
