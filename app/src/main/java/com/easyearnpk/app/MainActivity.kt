
package com.easyearnpk.app

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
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

        root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(bg)

        content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(20, 20, 20, 25)

        val scroll = ScrollView(this)
        scroll.addView(content)

        root.addView(scroll, LinearLayout.LayoutParams(
            -1, 0, 1f
        ))

        buildHome()
        buildBottomNav()

        setContentView(root)
    }

    private fun makeText(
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

    private fun makeCard(
        color: Int,
        border: Int = Color.TRANSPARENT
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = 22f
            if (border != Color.TRANSPARENT) {
                setStroke(2, border)
            }
        }
    }

    private fun addSection(title: String) {
        val heading = makeText(title, 17f, Color.WHITE, true)
        heading.setPadding(0, 22, 0, 12)
        content.addView(heading)
    }

    private fun buildHome() {

        val header = LinearLayout(this)
        header.orientation = LinearLayout.HORIZONTAL
        header.gravity = Gravity.CENTER_VERTICAL

        val brand = LinearLayout(this)
        brand.orientation = LinearLayout.VERTICAL

        brand.addView(makeText(
            "EASY EARN PK", 22f, blue, true
        ))

        brand.addView(makeText(
            "SMART REWARDS PLATFORM", 10f, green, true
        ))

        header.addView(brand, LinearLayout.LayoutParams(
            0, -2, 1f
        ))

        val profile = TextView(this)
        profile.text = "👤"
        profile.textSize = 22f
        profile.gravity = Gravity.CENTER
        profile.setPadding(14, 10, 14, 10)
        profile.background = makeCard(card, blue)

        header.addView(profile)
        content.addView(header)

        val welcome = makeText(
            "Welcome Back!", 26f, Color.WHITE, true
        )
        welcome.setPadding(0, 30, 0, 5)
        content.addView(welcome)

        content.addView(makeText(
            "Your earning journey starts here.",
            13f, Color.LTGRAY
        ))

        addSection("YOUR WALLET")

        val wallet = LinearLayout(this)
        wallet.orientation = LinearLayout.VERTICAL
        wallet.setPadding(22, 23, 22, 23)

        wallet.background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(
                Color.rgb(0, 90, 160),
                Color.rgb(0, 43, 92),
                Color.rgb(8, 27, 55)
            )
        ).apply {
            cornerRadius = 26f
            setStroke(2, blue)
        }

        wallet.addView(makeText(
            "TOTAL BALANCE", 12f, Color.LTGRAY, true
        ))

        val balance = makeText(
            "Rs. 0.00", 35f, Color.WHITE, true
        )
        balance.setPadding(0, 10, 0, 5)
        wallet.addView(balance)

        wallet.addView(makeText(
            "Your wallet will appear here.",
            12f, Color.WHITE
        ))

        wallet.addView(makeText(
            "WALLET FEATURES • COMING SOON",
            10f, green, true
        ).apply {
            setPadding(0, 24, 0, 0)
        })

        content.addView(wallet)

        addSection("YOUR OVERVIEW")

        val stats = LinearLayout(this)
        stats.orientation = LinearLayout.HORIZONTAL

        stats.addView(makeStat(
            "0", "TASKS", blue
        ), LinearLayout.LayoutParams(0, -2, 1f))

        stats.addView(makeStat(
            "0", "REFERRALS", green
        ), LinearLayout.LayoutParams(0, -2, 1f))

        content.addView(stats)

        addSection("QUICK ACCESS")

        addAction("🎯", "Earn Tasks",
            "Discover earning opportunities")

        addAction("💳", "My Wallet",
            "Balance and wallet details")

        addAction("👥", "Refer & Earn",
            "Invite friends and earn rewards")

        addAction("📊", "History",
            "View your activity")

        addAction("⚙", "My Profile",
            "Manage your account")

        val footer = makeText(
            "EASY EARN PK • VERSION 1.0",
            10f, Color.GRAY, true
        )
        footer.gravity = Gravity.CENTER
        footer.setPadding(0, 30, 0, 10)
        content.addView(footer)
    }

    private fun makeStat(
        number: String,
        label: String,
        accent: Int
    ): LinearLayout {

        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(16, 18, 16, 18)
        box.background = makeCard(card, accent)

        box.addView(makeText(
            number, 28f, accent, true
        ))

        box.addView(makeText(
            label, 11f, Color.WHITE, true
        ))

        box.addView(makeText(
            "Coming Soon", 10f, Color.GRAY
        ))

        return box
    }

    private fun addAction(
        emoji: String,
        title: String,
        subtitle: String
    ) {

        val item = LinearLayout(this)
        item.orientation = LinearLayout.HORIZONTAL
        item.gravity = Gravity.CENTER_VERTICAL
        item.setPadding(15, 15, 15, 15)
        item.background = makeCard(
            card, Color.rgb(25, 62, 88)
        )

        val icon = TextView(this)
        icon.text = emoji
        icon.textSize = 22f
        icon.gravity = Gravity.CENTER
        icon.setPadding(10, 8, 10, 8)
        icon.background = makeCard(
            Color.rgb(13, 48, 72), blue
        )

        item.addView(icon)

        val details = LinearLayout(this)
        details.orientation = LinearLayout.VERTICAL
        details.setPadding(12, 0, 5, 0)

        details.addView(makeText(
            title, 15f, Color.WHITE, true
        ))

        details.addView(makeText(
            subtitle, 11f, Color.LTGRAY
        ))

        item.addView(details, LinearLayout.LayoutParams(
            0, -2, 1f
        ))

        val soon = TextView(this)
        soon.text = "SOON"
        soon.textSize = 9f
        soon.setTextColor(green)
        soon.setTypeface(null, Typeface.BOLD)
        soon.setPadding(9, 6, 9, 6)
        soon.background = makeCard(
            Color.rgb(12, 54, 47), green
        )

        item.addView(soon)

        val params = LinearLayout.LayoutParams(-1, -2)
        params.bottomMargin = 11
        content.addView(item, params)
    }

    private fun buildBottomNav() {

        val nav = LinearLayout(this)
        nav.orientation = LinearLayout.HORIZONTAL
        nav.gravity = Gravity.CENTER
        nav.setPadding(8, 12, 8, 12)
        nav.setBackgroundColor(Color.rgb(8, 23, 41))

        val names = listOf(
            "⌂\nHOME",
            "◎\nEARN",
            "♙\nPROFILE"
        )

        for (i in names.indices) {

            val button = TextView(this)
            button.text = names[i]
            button.textSize = 11f
            button.gravity = Gravity.CENTER
            button.setTypeface(null, Typeface.BOLD)
            button.setTextColor(
                if (i == 0) blue else Color.GRAY
            )

            button.setOnClickListener {
                Toast.makeText(
                    this,
                    if (i == 0) "Home" else "Coming Soon",
                    Toast.LENGTH_SHORT
                ).show()
            }

            nav.addView(button,
                LinearLayout.LayoutParams(0, -2, 1f))
        }

        root.addView(nav)
    }
}
