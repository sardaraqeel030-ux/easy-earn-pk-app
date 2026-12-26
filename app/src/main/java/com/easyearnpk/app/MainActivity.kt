package com.easyearnpk.app
import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import android.os.Bundle
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.*
import java.util.Calendar
import org.json.JSONArray
import org.json.JSONObject
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen

class MainActivity : Activity() {

    private lateinit var root: LinearLayout
    private lateinit var content: LinearLayout


    private val navy = Color.rgb(9, 17, 31)
    private val panel = Color.rgb(20, 34, 54)
    private val blue = Color.rgb(88, 156, 255)
    private val green = Color.rgb(49, 211, 164)
    private val white = Color.rgb(245, 248, 255)
    private val grey = Color.rgb(169, 184, 204)

    private val supportEmail = "sardaraqeel030@gmail.com"
    private val privacyUrl =
        "https://sardaraqeel030-ux.github.io/easy-earn-pk-app/privacy-policy.html"
    private val termsUrl =
        "https://sardaraqeel030-ux.github.io/easy-earn-pk-app/terms-and-conditions.html"

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()


    private fun savedName(): String = getSharedPreferences("life_os_profile", MODE_PRIVATE).getString("name", "") ?: ""

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        createReminderChannel()
        LocalReminder.restore(this)
        DailyNotificationScheduler.schedule(this)
        if (savedName().isBlank()) showLogin() else showDashboard()
    }
    private fun bg(color: Int, radius: Int = 18): GradientDrawable =
        GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.rgb(12, 31, 63), color, Color.rgb(8, 20, 43))
        ).apply {
            cornerRadius = dp(radius).toFloat()
            setStroke(dp(1), Color.rgb(48, 72, 101))
        }

    private fun text(
        value: String,
        size: Float,
        color: Int = white,
        bold: Boolean = false
    ): TextView = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun addSpace(parent: LinearLayout, height: Int) {
        parent.addView(View(this), LinearLayout.LayoutParams(1, dp(height)))
    }

    private fun addText(
        parent: LinearLayout,
        value: String,
        size: Float,
        color: Int = white,
        bold: Boolean = false
    ): TextView {
        val view = text(value, size, color, bold)
        parent.addView(view)
        return view
    }

    private fun button(label: String, color: Int = blue): TextView =
        TextView(this).apply {
            text = label
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
            gravity = Gravity.CENTER
            background = bg(color, 14)
            elevation = dp(3).toFloat()
            setShadowLayer(dp(3).toFloat(), 0f, dp(1).toFloat(), Color.argb(45, 0, 0, 0))
            setPadding(dp(12), dp(15), dp(12), dp(15))
        }

    private fun addButton(
        parent: LinearLayout,
        label: String,
        color: Int = blue,
        action: () -> Unit
    ) {
        val view = button(label, color)
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(54)
        )
        params.setMargins(0, dp(7), 0, dp(7))
        parent.addView(view, params)
        view.setOnClickListener { action() }
    }

    private fun input(hintText: String, password: Boolean = false): EditText =
        EditText(this).apply {
            hint = hintText
            textSize = 15f
            setTextColor(white)
            setHintTextColor(grey)
            setPadding(dp(16), dp(12), dp(16), dp(12))
            background = bg(panel, 13)
            inputType = if (password) {
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            } else {
                InputType.TYPE_CLASS_TEXT
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(55)
            ).apply { setMargins(0, dp(7), 0, dp(7)) }
        }

    private fun notify(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun openWebPage(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            notify("Unable to open page")
        }
    }

    private fun openSupportEmail() {
        try {
            val subject = Uri.encode("Life OS Support")
            val body = Uri.encode(
                "Hello Life OS Support Team,\n\nPlease help me with this issue:\n\n"
            )
            startActivity(
                Intent(
                    Intent.ACTION_SENDTO,
                    Uri.parse("mailto:$supportEmail?subject=$subject&body=$body")
                )
            )
        } catch (_: Exception) {
            notify("No email app found on this device")
        }
    }

    private fun addLegalLinks(parent: LinearLayout) {
        addSpace(parent, 14)
        val privacy = text("Privacy Policy", 14f, blue, true).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, dp(10))
            setOnClickListener { openWebPage(privacyUrl) }
        }
        parent.addView(privacy)

        val terms = text("Terms & Conditions", 14f, green, true).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, dp(10))
            setOnClickListener { openWebPage(termsUrl) }
        }
        parent.addView(terms)
    }

    private fun startPage(): LinearLayout {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(24), dp(22), dp(24))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(8, 18, 34), Color.rgb(15, 35, 55), Color.rgb(8, 18, 34))
            )
        }
        val scroll = ScrollView(this)
        scroll.addView(page)
        setContentView(scroll)
        return page
    }

    private fun brand(parent: LinearLayout, subtitle: String) {
        val logo = text("LIFE OS", 27f, blue, true).apply {
            gravity = Gravity.CENTER
            setShadowLayer(dp(14).toFloat(), 0f, 0f, Color.rgb(0, 170, 255))
        }
        parent.addView(logo)

        val sub = text(subtitle, 13f, grey).apply {
            gravity = Gravity.CENTER
        }
        parent.addView(sub)
        addSpace(parent, 24)
    }

    private fun showLogin() {
        val page = startPage()
        brand(page, "A peaceful space for your daily life")
        addText(page, "Assalamu Alaikum", 25f, white, true).gravity = Gravity.CENTER
        addSpace(page, 8)
        addText(page, "Welcome to Life OS", 18f, green, true).gravity = Gravity.CENTER
        addText(page, "Your Islamic daily planner — simple, private and works offline.", 14f, grey).gravity = Gravity.CENTER
        addSpace(page, 22)
        val name = input("Enter your name").apply { inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PERSON_NAME }
        page.addView(name)
        addButton(page, "CONTINUE", green) {
            val value = name.text.toString().trim()
            if (value.isBlank()) notify("Please enter your name")
            else {
                getSharedPreferences("life_os_profile", MODE_PRIVATE).edit().putString("name", value).putBoolean("welcome_notification_pending", true).apply()
                deliverWelcomeNotification()
                showDashboard()
            }
        }
        addSpace(page, 12)
        addText(page, "No email • No password • No Google login", 12f, grey).gravity = Gravity.CENTER
        addLegalLinks(page)
    }
    private fun showDashboard() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(navy)
        }

        val scroll = ScrollView(this)
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(22), dp(18), dp(28))
        }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(8), dp(4), dp(8))
            setBackgroundColor(panel)
        }
        root.addView(nav, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(68)
        ))
        setContentView(root)

        navItem(nav, "Home") { dashboardHome() }
        navItem(nav, "Tasks") { showTasks() }
        navItem(nav, "Prayer") { showPrayer() }
        navItem(nav, "Calendar") { showCalendar() }
        navItem(nav, "Profile") { showProfile() }

        dashboardHome()
        startInternetSpeedMeterIfEnabled()
        requestFloatingSpeedPermissionOnFirstOpen()
    }

    private fun requestFloatingSpeedPermissionOnFirstOpen() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            startFloatingSpeedService()
            return
        }
        val prefs = getSharedPreferences("life_os_notifications", MODE_PRIVATE)
        if (android.provider.Settings.canDrawOverlays(this)) {
            if (prefs.getBoolean("floating_speed_meter", true)) startFloatingSpeedService()
            return
        }
        if (!prefs.getBoolean("floating_speed_permission_requested", false)) {
            prefs.edit()
                .putBoolean("floating_speed_permission_requested", true)
                .putBoolean("floating_speed_meter", true)
                .apply()
            notify("Life OS کو دوسری ایپس کے اوپر لائیو انٹرنیٹ اسپیڈ دکھانے کی اجازت دیں۔ اگلی اسکرین پر Allow کریں۔")
            try {
                startActivity(Intent(
                    android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                ))
            } catch (_: Exception) {
                notify("Settings میں جا کر Life OS کے لیے Display over other apps اجازت آن کریں۔")
            }
        }
    }

    private fun startInternetSpeedMeterIfEnabled() {
        val prefs = getSharedPreferences("life_os_notifications", MODE_PRIVATE)
        if (!prefs.getBoolean("internet_speed_meter", true)) return
        try {
            val service = Intent(this, InternetSpeedService::class.java).setAction(InternetSpeedService.ACTION_START)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(service) else startService(service)
        } catch (_: Exception) {
            notify("Internet speed meter could not start. Please check notification permission.")
        }
    }

    private fun stopInternetSpeedMeter() {
        stopService(Intent(this, InternetSpeedService::class.java))
    }

    private fun startFloatingSpeedService() {
        try {
            val intent = Intent(this, FloatingSpeedService::class.java).setAction(FloatingSpeedService.ACTION_START)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(intent) else startService(intent)
        } catch (_: Exception) {
            notify("Floating speed meter شروع نہیں ہو سکا۔")
        }
    }

    private fun floatingSpeedSwitchSafeReset() {
        getSharedPreferences("life_os_notifications", MODE_PRIVATE).edit().putBoolean("floating_speed_meter", false).apply()
    }

    private inner class NavIconView(
        private val iconType: String
    ) : View(this@MainActivity) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = blue
            style = Paint.Style.STROKE
            strokeWidth = 2f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val save = canvas.save()
            val scale = minOf(width.toFloat() / dp(24), height.toFloat() / dp(24))
            canvas.translate(
                (width - dp(24) * scale) / 2f,
                (height - dp(24) * scale) / 2f
            )
            canvas.scale(scale, scale)
            when (iconType) {
                "Home" -> drawHome(canvas)
                "Tasks" -> drawTasks(canvas)
                "Wallet" -> drawWallet(canvas)
                "Profile" -> drawProfile(canvas)
            }
            canvas.restoreToCount(save)
        }

        private fun drawHome(canvas: Canvas) {
            val path = Path().apply {
                moveTo(3f, 11f)
                lineTo(12f, 3f)
                lineTo(21f, 11f)
                moveTo(5.5f, 9.5f)
                lineTo(5.5f, 21f)
                lineTo(18.5f, 21f)
                lineTo(18.5f, 9.5f)
            }
            canvas.drawPath(path, paint)
            canvas.drawRect(RectF(10f, 14f, 14f, 21f), paint)
        }

        private fun drawTasks(canvas: Canvas) {
            canvas.drawRoundRect(RectF(5f, 2.5f, 19f, 21.5f), 2f, 2f, paint)
            canvas.drawLine(9f, 8f, 15f, 8f, paint)
            canvas.drawLine(9f, 12f, 16f, 12f, paint)
            canvas.drawLine(9f, 16f, 15f, 16f, paint)
        }

        private fun drawWallet(canvas: Canvas) {
            canvas.drawRoundRect(RectF(2.5f, 5f, 21.5f, 20.5f), 3f, 3f, paint)
            canvas.drawLine(3f, 8f, 20f, 8f, paint)
            canvas.drawRoundRect(RectF(14f, 11f, 21.5f, 16f), 1.5f, 1.5f, paint)
            canvas.drawCircle(17f, 13.5f, 0.8f, paint)
        }

        private fun drawProfile(canvas: Canvas) {
            canvas.drawCircle(12f, 7.5f, 4f, paint)
            canvas.drawRoundRect(RectF(4f, 14f, 20f, 22f), 7f, 7f, paint)
        }
    }

    private fun navItem(parent: LinearLayout, label: String, action: () -> Unit) {
        val icon = when (label) {
            "Home" -> "⌂"
            "Tasks" -> "✓"
            "Calendar" -> "▦"
            "Prayer" -> "☾"
            "Profile" -> "●"
            else -> "•"
        }
        val item = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            setPadding(dp(2), dp(3), dp(2), dp(3))
        }
        item.addView(text(icon, 22f, blue, true), LinearLayout.LayoutParams(
            dp(28), dp(28)
        ).apply { gravity = Gravity.CENTER })
        item.addView(text(label, 10f, white, true).apply {
            gravity = Gravity.CENTER
        })
        parent.addView(item, LinearLayout.LayoutParams(0, dp(52), 1f))
        item.setOnClickListener { action() }
    }

    private fun card(
        parent: LinearLayout,
        heading: String,
        description: String,
        accent: Int = blue
    ) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(15), dp(16), dp(15))
            background = bg(panel, 16)
        }
        addText(box, heading, 16f, accent, true)
        addSpace(box, 7)
        addText(box, description, 13f, grey)
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.setMargins(0, dp(6), 0, dp(6))
        parent.addView(box, params)
    }

    private fun dashboardHome() {
        content.removeAllViews()
        val name = savedName().substringBefore(" ").ifBlank { "دوست" }
        val today = java.text.SimpleDateFormat("EEEE، dd MMMM", java.util.Locale.getDefault()).format(java.util.Date())
        val all = LocalReminder.all(this)
        val openItems = all.filter { !it.optBoolean("done") }.sortedBy { LocalReminder.nextTime(it) }
        val eventKinds = listOf("Birthday", "School", "College", "Exam", "Appointment", "Meeting", "Family Event", "Other")
        val taskCount = openItems.count { it.optString("category") !in eventKinds }
        val eventCount = openItems.size - taskCount
        val todayKey = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
        val habits = toolArray("habits")
        var habitDone = 0
        for (i in 0 until habits.length()) if (habits.optJSONObject(i)?.optString("lastDone") == todayKey) habitDone++

        addText(content, "LIFE OS", 13f, green, true)
        addText(content, "Assalamu Alaikum, $name 👋", 25f, white, true)
        addText(content, today, 13f, grey)
        addSpace(content, 14)

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(20), dp(18), dp(20))
            background = bg(Color.rgb(13, 55, 95), 22)
        }
        addText(hero, "Your day, beautifully organized", 19f, white, true)
        addSpace(hero, 6)
        addText(hero, "اپنے دن کو نماز، ترجیحات اور اچھی عادتوں کے ساتھ ترتیب دیں۔", 14f, Color.rgb(190, 220, 240))
        addSpace(hero, 12)
        addButton(hero, "☾  Prayer Times & Worship", green) { showPrayer() }
        content.addView(hero)
        addSpace(content, 16)

        addText(content, "TODAY AT A GLANCE", 12f, green, true)
        val stats = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fun statCard(label: String, value: String, accent: Int) {
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(8), dp(13), dp(8), dp(13))
                background = bg(panel, 15)
            }
            addText(tile, value, 23f, accent, true).gravity = Gravity.CENTER
            addText(tile, label, 11f, grey, true).gravity = Gravity.CENTER
            stats.addView(tile, LinearLayout.LayoutParams(0, dp(78), 1f).apply { setMargins(dp(3), dp(7), dp(3), dp(7)) })
        }
        statCard("Tasks", taskCount.toString(), blue)
        statCard("Events", eventCount.toString(), green)
        statCard("Habits", "$habitDone/${habits.length()}", Color.rgb(190, 145, 255))
        content.addView(stats)

        addText(content, "UP NEXT", 18f, white, true)
        if (openItems.isEmpty()) {
            card(content, "Your schedule is clear", "Add a task, appointment or important event to get started.", green)
        } else {
            openItems.take(3).forEach { item ->
                val date = java.text.SimpleDateFormat("EEE, dd MMM • hh:mm a", java.util.Locale.getDefault()).format(java.util.Date(LocalReminder.nextTime(item)))
                card(content, item.optString("title"), item.optString("category") + "  •  " + date + if (item.optBoolean("yearly")) "  •  Every year" else "", blue)
            }
        }
        addButton(content, "VIEW TASKS", blue) { showTasks() }
        addButton(content, "VIEW EVENTS & BIRTHDAYS", green) { showCalendar() }

        addSpace(content, 12)
        addText(content, "YOUR SPACE", 12f, green, true)
        addButton(content, "✓  Tasks & Daily Planner") { showTasks() }
        addButton(content, "▦  Calendar & Important Dates") { showCalendar() }
        addButton(content, "✎  Notes & Ideas") { showNotes() }
        addButton(content, "☷  Smart Lists") { showSmartLists() }
        addButton(content, "◉  Habit Tracker") { showHabits() }
        addButton(content, "⏰  Reminders & Notifications") { showSettings() }
        addButton(content, "⌕  Search Everything") { showGlobalSearch() }
        addButton(content, "↗  Export My Backup") { exportBackup() }
        addButton(content, "✉  Invite Friends", green) { shareInvite() }
        addSpace(content, 10)
        card(content, "A gentle reminder", "ہر دن ایک نیا موقع ہے؛ چھوٹے اچھے قدم مستقل مزاجی سے اٹھائیں۔", green)
        addText(content, "PRIVATE • OFFLINE • SIMPLE", 10f, grey, true).gravity = Gravity.CENTER
        addText(content, "Built by Kinetix Digital", 11f, grey).gravity = Gravity.CENTER
    }

    private fun showGlobalSearch() {
        val field = input("Search tasks, events, notes and lists")
        AlertDialog.Builder(this)
            .setTitle("Search Life OS")
            .setView(field)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("SEARCH") { _, _ ->
                val query = field.text.toString().trim()
                if (query.isBlank()) { notify("Enter a search word"); return@setPositiveButton }
                val matches = mutableListOf<String>()
                LocalReminder.all(this).filter { it.optString("title").contains(query, true) || it.optString("category").contains(query, true) }
                    .forEach { matches.add("• ${it.optString("title")} — ${it.optString("category")}") }
                val notes = toolArray("notes")
                for (i in 0 until notes.length()) {
                    val item = notes.optJSONObject(i) ?: continue
                    if (item.optString("title").contains(query, true) || item.optString("body").contains(query, true))
                        matches.add("• Note: ${item.optString("title")}")
                }
                val lists = toolArray("lists")
                for (i in 0 until lists.length()) {
                    val item = lists.optJSONObject(i) ?: continue
                    if (item.optString("name").contains(query, true)) matches.add("• List: ${item.optString("name")}")
                    val entries = item.optJSONArray("items") ?: JSONArray()
                    for (j in 0 until entries.length()) if (entries.optJSONObject(j)?.optString("text")?.contains(query, true) == true)
                        matches.add("• ${item.optString("name")}: ${entries.optJSONObject(j)?.optString("text")}")
                }
                AlertDialog.Builder(this).setTitle("Search results")
                    .setMessage(if (matches.isEmpty()) "No matches found." else matches.joinToString("\n"))
                    .setPositiveButton("OK", null).show()
            }.show()
    }

    private fun exportBackup() {
        val backup = JSONObject()
            .put("app", "Life OS")
            .put("exportedAt", System.currentTimeMillis())
            .put("profile", JSONObject().put("name", savedName()))
            .put("reminders", JSONArray().also { array -> LocalReminder.all(this).forEach { array.put(it) } })
            .put("notes", toolArray("notes"))
            .put("lists", toolArray("lists"))
            .put("habits", toolArray("habits"))
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Life OS Backup")
            putExtra(Intent.EXTRA_TEXT, backup.toString(2))
        }
        startActivity(Intent.createChooser(send, "Save or share your Life OS backup"))
    }

    private fun createReminderChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel("life_os_reminders", "Life OS reminders", NotificationManager.IMPORTANCE_HIGH))
        }
    }
    private fun deliverWelcomeNotification() {
        val prefs = getSharedPreferences("life_os_profile", MODE_PRIVATE)
        if (!prefs.getBoolean("welcome_notification_pending", false) ||
            prefs.getBoolean("welcome_notification_sent", false)) return

        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 7102)
            return
        }
        postWelcomeIfAllowed()
    }

    private fun postWelcomeIfAllowed() {
        val prefs = getSharedPreferences("life_os_profile", MODE_PRIVATE)
        if (!prefs.getBoolean("welcome_notification_pending", false) ||
            prefs.getBoolean("welcome_notification_sent", false)) return
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return

        if (DailyNotificationScheduler.showWelcome(this, savedName())) {
            prefs.edit()
                .putBoolean("welcome_notification_pending", false)
                .putBoolean("welcome_notification_sent", true)
                .apply()
        } else {
            notify("Life OS کی Notifications بند ہیں۔ فون Settings میں جا کر Notifications اجازت دیں۔")
        }
    }

    override fun onResume() {
        super.onResume()
        postWelcomeIfAllowed()
        val prefs = getSharedPreferences("life_os_notifications", MODE_PRIVATE)
        if (prefs.getBoolean("floating_speed_meter", true)) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M || android.provider.Settings.canDrawOverlays(this)) {
                startFloatingSpeedService()
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 7102) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                postWelcomeIfAllowed()
            } else {
                notify("Welcome notification کے لیے Notifications کی اجازت ضروری ہے۔")
            }
        }
    }
    private fun chooseReminderDateTime(onPicked: (Long) -> Unit) {
        val now = Calendar.getInstance()
        DatePickerDialog(this, { _, year, month, day ->
            val selected = Calendar.getInstance().apply { set(year, month, day) }
            TimePickerDialog(this, { _, hour, minute ->
                selected.set(Calendar.HOUR_OF_DAY, hour); selected.set(Calendar.MINUTE, minute); selected.set(Calendar.SECOND, 0)
                onPicked(selected.timeInMillis)
            }, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), false).show()
        }, now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH)).show()
    }
    private fun showTasks() = showPlanner(false)
    private fun showCalendar() = showPlanner(true)
    private fun showPlanner(events: Boolean) {
        content.removeAllViews()
        addText(content, if (events) "Calendar & Events" else "My Tasks", 25f, white, true)
        addText(content, if (events) "Birthdays, school, college, exams, appointments and events." else "Add homework, study sessions, personal tasks and daily goals.", 13f, grey)
        addSpace(content, 12)
        val titleInput = input(if (events) "Event name (e.g. Birthday)" else "Task name (e.g. Complete homework)")
        content.addView(titleInput)
        val types = if (events) arrayOf("Birthday", "School", "College", "Exam", "Appointment", "Meeting", "Family Event", "Other") else arrayOf("Personal", "Study", "School", "College", "Work", "Health", "Other")
        val spinner = Spinner(this)
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, types)
        content.addView(spinner)
        var dueAt = System.currentTimeMillis() + 3600000L
        val dateButton = button("Choose date & time", Color.rgb(45, 75, 110))
        content.addView(dateButton, LinearLayout.LayoutParams(-1, dp(50)).apply { setMargins(0, dp(8), 0, dp(8)) })
        dateButton.setOnClickListener { chooseReminderDateTime { dueAt = it; dateButton.text = java.text.SimpleDateFormat("EEE, dd MMM yyyy • hh:mm a", java.util.Locale.getDefault()).format(java.util.Date(it)) } }
        addButton(content, if (events) "SAVE EVENT & REMINDER" else "ADD TASK & REMINDER") {
            val title = titleInput.text.toString().trim()
            if (title.isBlank()) { notify("Please enter a title"); return@addButton }
            if (dueAt <= System.currentTimeMillis()) { notify("Choose a future date and time"); return@addButton }
            LocalReminder.add(this, title, types[spinner.selectedItemPosition], dueAt, events && types[spinner.selectedItemPosition] == "Birthday")
            notify(if (events) "Event saved and reminder scheduled" else "Task saved and reminder scheduled")
            showPlanner(events)
        }
        addSpace(content, 14); addText(content, if (events) "Upcoming Events" else "Your Tasks", 19f, white, true)
        val eventKinds = listOf("Birthday", "School", "College", "Exam", "Appointment", "Meeting", "Family Event", "Other")
        val items = LocalReminder.all(this).filter { (if (events) it.optString("category") in eventKinds else it.optString("category") !in eventKinds) && !it.optBoolean("done") }.sortedBy { LocalReminder.nextTime(it) }
        if (items.isEmpty()) card(content, "Nothing scheduled", "Add your first item above.", green)
        items.forEach { item ->
            val id = item.optLong("id")
            val whenText = java.text.SimpleDateFormat("EEE, dd MMM • hh:mm a", java.util.Locale.getDefault()).format(java.util.Date(LocalReminder.nextTime(item))) + if (item.optBoolean("yearly")) " • Every year" else ""
            card(content, item.optString("title"), item.optString("category") + " • " + whenText, blue)
            val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            val done = button("DONE", green); val delete = button("DELETE", Color.RED)
            actions.addView(done, LinearLayout.LayoutParams(0, dp(44), 1f)); actions.addView(delete, LinearLayout.LayoutParams(0, dp(44), 1f))
            content.addView(actions)
            done.setOnClickListener { LocalReminder.complete(this, id); showPlanner(events) }
            delete.setOnClickListener { LocalReminder.remove(this, id); showPlanner(events) }
        }
        addButton(content, "BACK TO HOME", green) { dashboardHome() }
    }
    private fun toolArray(key: String): JSONArray {
        val raw = getSharedPreferences("life_os_tools", MODE_PRIVATE).getString(key, "[]") ?: "[]"
        return try { JSONArray(raw) } catch (_: Exception) { JSONArray() }
    }

    private fun saveToolArray(key: String, data: JSONArray) {
        getSharedPreferences("life_os_tools", MODE_PRIVATE).edit().putString(key, data.toString()).apply()
    }

    private fun showNotes() {
        content.removeAllViews()
        addText(content, "Notes & Ideas", 25f, white, true)
        addText(content, "Your notes stay privately on this phone and work offline.", 13f, grey)
        val title = input("Note title")
        val body = input("Write your note here").apply {
            minLines = 3
            gravity = Gravity.TOP
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(120)).apply { setMargins(0, dp(7), 0, dp(7)) }
        }
        content.addView(title); content.addView(body)
        addButton(content, "SAVE NOTE", green) {
            val t = title.text.toString().trim()
            val b = body.text.toString().trim()
            if (t.isBlank() || b.isBlank()) { notify("Enter a title and note"); return@addButton }
            val data = toolArray("notes")
            data.put(JSONObject().put("id", System.currentTimeMillis()).put("title", t).put("body", b).put("updated", System.currentTimeMillis()))
            saveToolArray("notes", data)
            showNotes()
        }
        addSpace(content, 12); addText(content, "Saved Notes", 18f, white, true)
        val data = toolArray("notes")
        if (data.length() == 0) card(content, "No notes yet", "Add your first note above.", green)
        for (i in data.length()-1 downTo 0) {
            val item = data.optJSONObject(i) ?: continue
            card(content, item.optString("title"), item.optString("body"), blue)
            addButton(content, "EDIT NOTE", green) {
                val editor = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(18), dp(8), dp(18), dp(4))
                }
                val editTitle = input("Note title").apply { setText(item.optString("title")) }
                val editBody = input("Note text").apply {
                    setText(item.optString("body"))
                    minLines = 4
                    gravity = Gravity.TOP
                    layoutParams = LinearLayout.LayoutParams(-1, dp(140)).apply { setMargins(0, dp(8), 0, dp(8)) }
                }
                editor.addView(editTitle); editor.addView(editBody)
                AlertDialog.Builder(this).setTitle("Edit note").setView(editor)
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("SAVE") { _, _ ->
                        val newTitle = editTitle.text.toString().trim()
                        val newBody = editBody.text.toString().trim()
                        if (newTitle.isNotBlank() && newBody.isNotBlank()) {
                            item.put("title", newTitle).put("body", newBody).put("updated", System.currentTimeMillis())
                            data.put(i, item); saveToolArray("notes", data); showNotes()
                        } else notify("Title and note cannot be empty")
                    }.show()
            }
            addButton(content, "DELETE NOTE", Color.RED) {
                val updated = JSONArray()
                for (j in 0 until data.length()) if (j != i) updated.put(data.getJSONObject(j))
                saveToolArray("notes", updated); showNotes()
            }
        }
        addButton(content, "BACK TO HOME", green) { dashboardHome() }
    }

    private fun showSmartLists() {
        content.removeAllViews()
        addText(content, "Smart Lists", 25f, white, true)
        addText(content, "Create your own lists for shopping, study, books or anything you need.", 13f, grey)
        val listName = input("New list name")
        content.addView(listName)
        addButton(content, "CREATE LIST", green) {
            val name = listName.text.toString().trim()
            if (name.isBlank()) { notify("Enter a list name"); return@addButton }
            val data = toolArray("lists")
            data.put(JSONObject().put("id", System.currentTimeMillis()).put("name", name).put("items", JSONArray()))
            saveToolArray("lists", data); showSmartLists()
        }
        addSpace(content, 12)
        val data = toolArray("lists")
        if (data.length() == 0) card(content, "No lists yet", "Create your first list above.", green)
        for (i in 0 until data.length()) {
            val item = data.optJSONObject(i) ?: continue
            val heading = item.optString("name")
            addText(content, heading, 18f, green, true)
            val entries = item.optJSONArray("items") ?: JSONArray()
            for (j in 0 until entries.length()) {
                val entry = entries.optJSONObject(j) ?: continue
                val check = CheckBox(this).apply {
                    text = entry.optString("text")
                    setTextColor(white)
                    buttonTintList = android.content.res.ColorStateList.valueOf(green)
                    isChecked = entry.optBoolean("done")
                    setOnCheckedChangeListener { _, checked ->
                        entry.put("done", checked); item.put("items", entries); data.put(i, item); saveToolArray("lists", data)
                    }
                }
                content.addView(check)
            }
            val newItem = input("Add item to $heading")
            content.addView(newItem)
            addButton(content, "ADD TO $heading", blue) {
                val value = newItem.text.toString().trim()
                if (value.isBlank()) { notify("Enter an item"); return@addButton }
                entries.put(JSONObject().put("text", value).put("done", false))
                item.put("items", entries); data.put(i, item); saveToolArray("lists", data); showSmartLists()
            }
            addButton(content, "DELETE LIST: $heading", Color.RED) {
                val updated = JSONArray()
                for (j in 0 until data.length()) if (j != i) updated.put(data.getJSONObject(j))
                saveToolArray("lists", updated); showSmartLists()
            }
            addSpace(content, 8)
        }
        addButton(content, "BACK TO HOME", green) { dashboardHome() }
    }

    private fun showHabits() {
        content.removeAllViews()
        addText(content, "Habit Tracker", 25f, white, true)
        addText(content, "Build small positive routines. Your check-ins are saved offline.", 13f, grey)
        val habitName = input("New habit (e.g. Read, exercise, revise)")
        content.addView(habitName)
        addButton(content, "ADD HABIT", green) {
            val name = habitName.text.toString().trim()
            if (name.isBlank()) { notify("Enter a habit name"); return@addButton }
            val data = toolArray("habits")
            data.put(JSONObject().put("id", System.currentTimeMillis()).put("name", name).put("lastDone", ""))
            saveToolArray("habits", data); showHabits()
        }
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
        addText(content, "Today's progress", 18f, white, true)
        val data = toolArray("habits")
        var completed = 0
        for (i in 0 until data.length()) if (data.optJSONObject(i)?.optString("lastDone") == today) completed++
        card(content, "Completed today", "$completed / ${data.length()} habits", green)
        if (data.length() == 0) card(content, "No habits yet", "Add a habit above to begin.", blue)
        for (i in 0 until data.length()) {
            val item = data.optJSONObject(i) ?: continue
            val check = CheckBox(this).apply {
                text = item.optString("name")
                setTextColor(white)
                buttonTintList = android.content.res.ColorStateList.valueOf(green)
                isChecked = item.optString("lastDone") == today
                setOnCheckedChangeListener { _, checked ->
                    item.put("lastDone", if (checked) today else "")
                    data.put(i, item); saveToolArray("habits", data); showHabits()
                }
            }
            content.addView(check)
            addButton(content, "DELETE HABIT", Color.RED) {
                val updated = JSONArray()
                for (j in 0 until data.length()) if (j != i) updated.put(data.getJSONObject(j))
                saveToolArray("habits", updated); showHabits()
            }
        }
        addButton(content, "BACK TO HOME", green) { dashboardHome() }
    }

    private fun comingSoon(title: String) {
        content.removeAllViews()
        addText(content, title, 25f, white, true)
        addSpace(content, 15)
        card(
            content,
            "Coming Soon",
            "This feature is being prepared and may be available in a future update.",
            green
        )
        addButton(content, "BACK TO HOME", green) { dashboardHome() }
    }

    private fun showWallet() {
        content.removeAllViews()
        addText(content, "Wallet", 25f, white, true)
        addSpace(content, 18)

        card(content, "Available PKR", "0 PKR", blue)

        addButton(content, "HELP & SUPPORT") { showHelpSupport() }
        addButton(content, "BACK TO HOME", green) { dashboardHome() }
    }

    private fun showProfile() {
        content.removeAllViews()
        addText(content, "MY PROFILE", 24f, white, true)
        card(content, "Your Profile", "Name: ${savedName()}\nLocal profile • Works offline", green)
        addButton(content, "EDIT NAME") {
            val field = input("Your name").apply { setText(savedName()) }
            content.addView(field, 0)
            addButton(content, "SAVE NAME") {
                val value = field.text.toString().trim()
                if (value.isBlank()) notify("Please enter your name")
                else { getSharedPreferences("life_os_profile", MODE_PRIVATE).edit().putString("name", value).apply(); showProfile() }
            }
        }
        addButton(content, "INVITE YOUR FRIEND", green) { shareInvite() }
        addButton(content, "HELP & SUPPORT") { showHelpSupport() }
        addButton(content, "ABOUT APP") { showAbout() }
        addButton(content, "SETTINGS") { showSettings() }
        addButton(content, "RESET PROFILE", Color.RED) { getSharedPreferences("life_os_profile", MODE_PRIVATE).edit().clear().apply(); showLogin() }
    }
    private fun shareInvite() {
        val message = "Join me on Life OS! Explore the app and its features."
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Life OS")
            putExtra(Intent.EXTRA_TEXT, message)
        }
        startActivity(Intent.createChooser(sendIntent, "Invite a friend"))
    }

    private fun showSettings() {
        content.removeAllViews()
        addText(content, "SETTINGS", 24f, white, true)
        card(content, "Your Profile", "Name: ${savedName()}\nYour profile is stored locally on this device.", green)
        addText(content, "Notification controls", 18f, white, true)
        val taskSwitch = Switch(this).apply {
            text = "Task and event reminders"
            setTextColor(white)
            isChecked = LocalReminder.notificationsEnabled(this@MainActivity)
            setOnCheckedChangeListener { _, checked ->
                LocalReminder.setNotificationsEnabled(this@MainActivity, checked)
                notify(if (checked) "Task reminders enabled" else "Task reminders paused")
            }
        }
        content.addView(taskSwitch)
        val prayerSwitch = Switch(this).apply {
            text = "Five daily prayer reminders"
            setTextColor(white)
            isChecked = DailyNotificationScheduler.enabled(this@MainActivity, "prayers")
            setOnCheckedChangeListener { _, checked -> DailyNotificationScheduler.setEnabled(this@MainActivity, "prayers", checked) }
        }
        content.addView(prayerSwitch)
        val speedSwitch = Switch(this).apply {
            text = "Permanent internet speed meter in notification"
            setTextColor(white)
            isChecked = getSharedPreferences("life_os_notifications", MODE_PRIVATE).getBoolean("internet_speed_meter", true)
            setOnCheckedChangeListener { _, checked ->
                getSharedPreferences("life_os_notifications", MODE_PRIVATE).edit().putBoolean("internet_speed_meter", checked).apply()
                if (checked) startInternetSpeedMeterIfEnabled() else stopInternetSpeedMeter()
                notify(if (checked) "Internet speed meter enabled" else "Internet speed meter stopped")
            }
        }
        content.addView(speedSwitch)
        addText(content, "Live download ↓ and upload ↑ speed appears in your phone notification bar. It measures total device network traffic.", 12f, grey)
        val floatingSpeedSwitch = Switch(this).apply {
            text = "Floating live speed (shows 31 KB/s on screen)"
            setTextColor(white)
            isChecked = getSharedPreferences("life_os_notifications", MODE_PRIVATE).getBoolean("floating_speed_meter", false)
            setOnCheckedChangeListener { _, checked ->
                val prefs = getSharedPreferences("life_os_notifications", MODE_PRIVATE)
                prefs.edit().putBoolean("floating_speed_meter", checked).apply()
                if (checked) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !android.provider.Settings.canDrawOverlays(this@MainActivity)) {
                        notify("Floating speed دکھانے کے لیے 'Display over other apps' کی اجازت دیں۔")
                        try {
                            startActivity(Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                        } catch (_: Exception) {
                            prefs.edit().putBoolean("floating_speed_meter", false).apply()
                            floatingSpeedSwitchSafeReset()
                        }
                    } else {
                        startFloatingSpeedService()
                    }
                } else {
                    stopService(Intent(this@MainActivity, FloatingSpeedService::class.java))
                }
            }
        }
        content.addView(floatingSpeedSwitch)
        addText(content, "Floating meter دوسری ایپس کے اوپر بھی صرف ڈاؤن لوڈ کی اصل لائیو رفتار دکھائے گا۔ اسے اسکرین پر انگلی سے گھسیٹ کر جگہ بدل سکتے ہیں۔", 12f, grey)
        val morningSwitch = Switch(this).apply {
            text = "Daily morning Islamic message"
            setTextColor(white)
            isChecked = DailyNotificationScheduler.enabled(this@MainActivity, "morning")
            setOnCheckedChangeListener { _, checked -> DailyNotificationScheduler.setEnabled(this@MainActivity, "morning", checked) }
        }
        content.addView(morningSwitch)
        addButton(content, "OPEN PHONE NOTIFICATION SETTINGS") { openNotificationSettings() }
        addButton(content, "INVITE FRIENDS", green) { shareInvite() }
        addButton(content, "HELP & SUPPORT") { showHelpSupport() }
        addButton(content, "PRIVACY POLICY") { openWebPage(privacyUrl) }
        addButton(content, "TERMS & CONDITIONS") { openWebPage(termsUrl) }
        addButton(content, "BACK TO HOME", green) { dashboardHome() }
    }

    private fun openNotificationSettings() {
        try {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, packageName)
            } else {
                Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
            }
            startActivity(intent)
        } catch (_: Exception) { notify("Notification settings could not be opened") }
    }

    private fun showPrayer() {
        content.removeAllViews()
        addText(content, "Prayer & Daily Reminders", 25f, white, true)
        addText(content, "صَلَاة • ذِكْر • بَرَكَة", 18f, green, true)
        addText(content, "آپ کی روزمرہ زندگی کے لیے آف لائن یاددہانیاں", 13f, grey)
        addSpace(content, 12)

        card(content, "Five Daily Prayers", "فجر • ظہر • عصر • مغرب • عشاء\nPrayer reminders are calculated on this device. Karachi method: Fajr 18°, Isha 18°, Hanafi Asr.", green)

        addText(content, "Select your city", 16f, white, true)
        val citySpinner = Spinner(this)
        citySpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item,
            DailyNotificationScheduler.cities.map { it.name })
        val currentCity = DailyNotificationScheduler.cityName(this)
        citySpinner.setSelection(DailyNotificationScheduler.cities.indexOfFirst { it.name == currentCity }.coerceAtLeast(0))
        citySpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                DailyNotificationScheduler.setCity(this@MainActivity, DailyNotificationScheduler.cities[position].name)
            }
        }
        content.addView(citySpinner)
        addSpace(content, 12)

        val prayerSwitch = Switch(this).apply {
            text = "پانچوں نمازوں کی نوٹیفکیشن"
            setTextColor(white)
            isChecked = DailyNotificationScheduler.enabled(this@MainActivity, "prayers")
            setOnCheckedChangeListener { _, checked -> DailyNotificationScheduler.setEnabled(this@MainActivity, "prayers", checked) }
        }
        content.addView(prayerSwitch)
        val morningSwitch = Switch(this).apply {
            text = "صبح کی نئی اسلامی بات"
            setTextColor(white)
            isChecked = DailyNotificationScheduler.enabled(this@MainActivity, "morning")
            setOnCheckedChangeListener { _, checked -> DailyNotificationScheduler.setEnabled(this@MainActivity, "morning", checked) }
        }
        content.addView(morningSwitch)
        addSpace(content, 10)
        addText(content, "Eid notification dates", 16f, white, true)
        addText(content, "اپنے مقامی چاند نظر آنے کے اعلان کے مطابق عید کی تاریخ منتخب کریں۔ یہ تاریخیں آف لائن محفوظ رہیں گی۔", 12f, grey)
        addButton(content, "عید الفطر کی تاریخ منتخب کریں", green) {
            val now = Calendar.getInstance()
            DatePickerDialog(this, { _, year, month, day ->
                DailyNotificationScheduler.setEidDate(this, "eid_fitr", year, month, day)
                notify("عید الفطر کی تاریخ محفوظ ہوگئی")
            }, now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH)).show()
        }
        addButton(content, "عید الاضحیٰ کی تاریخ منتخب کریں") {
            val now = Calendar.getInstance()
            DatePickerDialog(this, { _, year, month, day ->
                DailyNotificationScheduler.setEidDate(this, "eid_adha", year, month, day)
                notify("عید الاضحیٰ کی تاریخ محفوظ ہوگئی")
            }, now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH)).show()
        }
        addSpace(content, 10)
        card(content, "Daily Islamic reminders", "ہر صبح نئی نصیحت، دعا، اچھے اخلاق، قرآن سے تعلق اور موسم کے مطابق مفید یاددہانی۔ خاص تاریخوں کے پیغامات بھی شامل ہیں۔", blue)
        card(content, "Winter water reminder 💧", "سردیوں میں بھی وقفے وقفے سے پانی پیتے رہیں۔ اپنی پیاس اور موسم کے مطابق پانی پینا بہتر ہے۔", green)
        card(content, "Important", "Prayer times are an offline calculation and may differ slightly from your local mosque. Please compare once with your mosque timetable. Android battery settings may delay notifications.")
        addButton(content, "BACK TO HOME", green) { dashboardHome() }
    }

    private fun showHelpSupport() {
        content.removeAllViews()
        addText(content, "HELP & SUPPORT", 23f, white, true)
        addText(
            content,
            "Welcome to the Life OS Help Center. Find answers to common questions below.",
            14f,
            grey
        )
        addSpace(content, 12)

        card(content, "1. Get started", "Enter your name once. No email, password or Google login is needed.")
        card(content, "2. Your profile", "Your name is stored on this device and the app works offline.")
        card(content, "3. Reminders", "Create tasks and events with a date and time to receive a reminder.")
        card(content, "4. Tasks", "The Tasks section is being prepared. Check future app updates for availability.")
        card(content, "5. Prayer", "The prayer-time and Adhan notification feature is being prepared. The app will not show unverified times.")
        card(content, "6. Invite friends", "Use Invite Friends in your profile to share Life OS.")
        card(content, "7. Account & Profile", "Open Profile to view your account details, read app policies, contact support or log out.")
        card(content, "8. Common Problems", "Check your internet connection, confirm your login details and restart the app. If the problem continues, contact support.")
        card(content, "7. Contact Support", "Email our support team with a short description of the issue.")

        addButton(content, "CONTACT SUPPORT", green) { openSupportEmail() }
        addText(content, "Support Email: $supportEmail", 14f, blue, true)
        addLegalLinks(content)
        addButton(content, "BACK TO PROFILE") { showProfile() }
        addButton(content, "BACK TO HOME", green) { dashboardHome() }
    }

    private fun showAbout() {
        content.removeAllViews()
        addText(content, "ABOUT LIFE OS", 23f, white, true)
        addSpace(content, 12)

        card(
            content,
            "Our App",
            "Life OS is an Islamic daily planner for tasks, events and personal reminders. Your profile and reminders work offline."
        )
        card(
            content,
            "Wallet",
            "Your current displayed balance is 0 PKR.",
            green
        )
        addText(content, "Version 1.2", 14f, green, true)
        addText(content, "Support: $supportEmail", 14f, grey)
        addLegalLinks(content)
        addButton(content, "BACK TO PROFILE") { showProfile() }
        addButton(content, "BACK TO HOME", green) { dashboardHome() }
    }

}
