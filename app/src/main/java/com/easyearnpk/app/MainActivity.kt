package com.easyearnpk.app

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.*

class MainActivity : Activity() {

    private val navy = Color.rgb(5, 15, 32)
    private val card = Color.rgb(12, 29, 51)
    private val blue = Color.rgb(0, 183, 255)
    private val green = Color.rgb(32, 232, 121)
    private val white = Color.WHITE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showHome()
    }

    private fun showHome() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(navy)
            setPadding(20, 28, 20, 12)
        }

        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        content.addView(label("EASY EARN PK", 25, blue, true))
        content.addView(label("Welcome Back!", 22, white, true))
        content.addView(label("Your earning journey starts here.", 14, Color.LTGRAY))

        content.addView(space(22))
        content.addView(label("YOUR DASHBOARD", 14, green, true))
        content.addView(space(10))

        val balance = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 22, 20, 22)
            setBackgroundColor(card)
        }

        balance.addView(label("TOTAL BALANCE", 13, Color.LTGRAY, true))
        balance.addView(label("Rs. 0.00", 32, blue, true))
        balance.addView(label("Your wallet will appear here.", 12, Color.LTGRAY))
        content.addView(balance)

        content.addView(space(22))
        content.addView(label("QUICK ACCESS", 17, white, true))
        content.addView(space(10))

        val options = listOf(
            "💎  Earn Tasks" to "Coming Soon",
            "👛  My Wallet" to "Coming Soon",
            "👥  Refer & Earn" to "Coming Soon",
            "📋  History" to "Coming Soon",
            "👤  My Profile" to "Coming Soon"
        )

        options.forEach { (name, status) ->
            val item = TextView(this).apply {
                text = "$name                         $status"
                textSize = 15f
                setTextColor(white)
                setPadding(16, 20, 12, 20)
                setBackgroundColor(card)
                setOnClickListener {
                    Toast.makeText(
                        this@MainActivity,
                        "$name - Coming Soon",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.bottomMargin = 10
            content.addView(item, params)
        }

        content.addView(space(15))
        content.addView(label("Easy Earn PK • Version 1.0", 12, Color.LTGRAY))

        scroll.addView(content)
        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            )
        )

        val bottom = TextView(this).apply {
            text = "⌂  HOME          💎  EARN          👤  PROFILE"
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(blue)
            setPadding(5, 18, 5, 18)
            setBackgroundColor(card)
        }

        root.addView(bottom)
        setContentView(root)
    }

    private fun label(
        value: String,
        size: Int,
        color: Int,
        bold: Boolean = false
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size.toFloat()
            setTextColor(color)
            if (bold) setTypeface(null, Typeface.BOLD)
            setPadding(0, 5, 0, 5)
        }
    }

    private fun space(height: Int): View {
        return View(this).apply {
            layoutParams = LinearLayout.LayoutParams(1, height)
        }
    }
}
