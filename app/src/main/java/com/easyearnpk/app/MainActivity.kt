
package com.easyearnpk.app

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.*

class MainActivity : Activity() {

    private val bg = Color.rgb(5, 15, 32)
    private val card = Color.rgb(10, 28, 49)
    private val blue = Color.rgb(0, 190, 255)
    private val green = Color.rgb(32, 232, 121)
    private lateinit var root: LinearLayout
    private lateinit var content: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility = 0

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
        }

        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 18, 20, 24)
        }

        val scroll = ScrollView(this)
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(
            -1, 0, 1f
        ))

        buildHome()
        buildBottomNav()
        setContentView(root)
    }

    private fun text(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean = false
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(null, Typeface.BOLD)
        }
    }

    private fun rounded(
        color: Int,
        stroke: Int = Color.TRANSPARENT,
        radius: Float = 22f
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius
            if (stroke != Color.TRANSPARENT) {
                setStroke(1, stroke)
            }
        }
    }

    private fun section(title: String) {
        val heading = text(title, 17f, Color.WHITE, true)
        heading.setPadding(2, 20, 0, 12)
        content.addView(heading)
    }

    private fun buildHome() {
        val top = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            orientation = LinearLayout.HORIZONTAL
        }

        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        brand.addView(text("EASY EARN PK", 21f, blue, true))
        brand.addView(text("SMART REWARDS PLATFORM", 10f, green, true))

        top.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))

        val profile = TextView(this).apply {
            text = "👤"
            textSize = 23f
            gravity = Gravity.CENTER
            background = rounded(card, blue, 40f)
            setPadding(13, 9, 13, 9)
        }
        top.addView(profile)
        content.addView(top)

        val welcome = text("Welcome Back!", 25f, Color.WHITE, true)
        welcome.setPadding(0, 30, 0, 5)
        content.addView(welcome)
        content.addView(text(
            "Your journey towards smarter earning starts here.",
            13f, Color.LTGRAY
        ))

        section("YOUR WALLET")

        val wallet = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 22, 22, 22)
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    Color.rgb(0, 85, 150),
                    Color.rgb(0, 40, 90),
                    Color.rgb(8, 27, 55)
                )
            ).apply {
                cornerRadius = 26f
                setStroke(2, blue)
            }
        }

        wallet.addView(text("TOTAL BALANCE", 12f, Color.LTGRAY, true))
        wallet.addView(text("Rs. 0.00", 34f, Color.WHITE, true).apply {
            setPadding(0, 9, 0, 4)
        })
        wallet.addView(text(
            "Your wallet will appear here.",
            12f, Color.WHITE
        ))

        wallet.addView(text(
            "WALLET FEATURES  •  COMING SOON",
            10f, green, true
        ).apply {
            setPadding(0, 24, 0, 0)
        })

        content.addView(wallet, LinearLayout.LayoutParams(-1, -2))

        section("YOUR OVERVIEW")

        val stats = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        stats.addView(statCard("0", "TASKS", blue),
            LinearLayout.LayoutParams(0, -2, 1f))
        val gap = View(this)
        stats.addView(gap, LinearLayout.LayoutParams(12, 1))
        stats.addView(statCard("0", "REFERRALS", green),
            LinearLayout.LayoutParams(0, -2, 1f))
        content.addView(stats)

        section("QUICK ACCESS")
        content.addView(actionCard("🎯", "Earn Tasks",
            "Discover earning opportunities"))
        content.addView(actionCard("💳", "My Wallet",
            "Balance and wallet details"))
        content.addView(actionCard("👥", "Refer & Earn",
            "Invite friends and earn rewards"))
        content.addView(actionCard("📊", "History",
            "View your activity"))
        content.addView(actionCard("⚙", "My Profile",
            "Manage your account"))

        val footer = text(
            "EASY EARN PK  •  VERSION 1.0",
            10f, Color.GRAY, true
        )
        footer.gravity = Gravity.CENTER
        footer.setPadding(0, 28, 0, 10)
        content.addView(footer)
    }

    private fun statCard(
        number: String,
        label: String,
        accent: Int
    ): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(17, 18, 17, 18)
            background = rounded(card, accent)
            addView(text(number, 27f, accent, true))
            addView(text(label, 11f, Color.LTGRAY, true))
            addView(text("Coming Soon", 10f, Color.GRAY))
        }
    }

    private fun actionCard(
        emoji: String,
        title: String,
        subtitle: String
    ): LinearLayout {
        val item = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(16, 15, 16, 15)
            background = rounded(card, Color.rgb(25, 62, 88))
        }

        val icon = TextView(this).apply {
            text = emoji
            textSize = 23f
            gravity = Gravity.CENTER
            setPadding(10, 8, 10, 8)
            background = rounded(
                Color.rgb(13, 48, 72), blue, 15f
            )
        }

        item.addView(icon)
        val details = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(13, 0, 4, 0)
        }
        details.addView(text(title, 15f, Color.WHITE, true))
        details.addView(text(subtitle, 11f, Color.LTGRAY))
        item.addView(details, LinearLayout.LayoutParams(0, -2, 1f))

        val soon = TextView(this).apply {
            text = "SOON"
            textSize = 9f
            setTextColor(green)
            setTypeface(null, Typeface.BOLD)
            setPadding(9, 6, 9, 6)
            background = rounded(
                Color.rgb(12, 54, 47), green, 30f
            )
        }
        item.addView(soon)

        val params = LinearLayout.LayoutParams(-1, -2)
        params.bottomMargin = 11
        content.addView(item, params)
        return item
    }

    private fun buildBottomNav() {
        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(8, 10, 8, 10)
            setBackgroundColor(Color.rgb(8, 23, 41))
        }

        val items = listOf(
            "⌂\nHOME",
            "◎\nEARN",
            "♙\nPROFILE"
        )

        items.forEachIndexed { index, label ->
            val item = TextView(this).apply {
                text = label
                textSize = 11f
                gravity = Gravity.CENTER
                setTypeface(null, Typeface.BOLD)
                setTextColor(if (index == 0) blue else Color.GRAY)
                setPadding(8, 5, 8, 5)
                setOnClickListener {
                    Toast.makeText(
                        this@MainActivity,
                        if (index == 0) "Home" else "Coming Soon",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            nav.addView(item, LinearLayout.LayoutParams(0, -2, 1f))
        }

        root.addView(nav)
    }
}
