package com.easyearnpk.app
import android.app.Activity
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
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : Activity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var googleSignInClient: GoogleSignInClient
    private lateinit var firestore: FirebaseFirestore
    private lateinit var root: LinearLayout
    private lateinit var content: LinearLayout

    private val RC_SIGN_IN = 9001
    private val ADMIN_UID = "2A3EjVYCg1hZesXfl30uOZFNndC3"

    private val navy = Color.rgb(7, 13, 32)
    private val panel = Color.rgb(17, 29, 57)
    private val blue = Color.rgb(0, 160, 255)
    private val green = Color.rgb(0, 220, 145)
    private val white = Color.WHITE
    private val grey = Color.rgb(170, 185, 210)

    private val supportEmail = "sardaraqeel030@gmail.com"
    private val privacyUrl =
        "https://sardaraqeel030-ux.github.io/easy-earn-pk-app/privacy-policy.html"
    private val termsUrl =
        "https://sardaraqeel030-ux.github.io/easy-earn-pk-app/terms-and-conditions.html"

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun isAdmin(): Boolean =
        auth.currentUser?.uid == ADMIN_UID

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()
        createReminderChannel()
        requestNotificationPermission()
        LocalReminder.restore(this)

        val options = GoogleSignInOptions.Builder(
            GoogleSignInOptions.DEFAULT_SIGN_IN
        )
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()

        googleSignInClient = GoogleSignIn.getClient(this, options)

        if (auth.currentUser != null) {
            saveUserProfile { showDashboard() }
        } else {
            showLogin()
        }
    }

    private fun saveUserProfile(onSuccess: () -> Unit) {
        val user = auth.currentUser
        if (user == null) {
            notify("User account not found")
            return
        }

        val email = user.email ?: ""
        val name = user.displayName
            ?: email.substringBefore("@").ifBlank { "Member" }

        val ref = firestore.collection("users").document(user.uid)
        ref.get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    ref.update("updatedAt", FieldValue.serverTimestamp())
                        .addOnSuccessListener { onSuccess() }
                        .addOnFailureListener {
                            notify(it.localizedMessage ?: "Profile update failed")
                        }
                } else {
                    val profile = hashMapOf(
                        "name" to name,
                        "email" to email,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    ref.set(profile)
                        .addOnSuccessListener { onSuccess() }
                        .addOnFailureListener {
                            notify(it.localizedMessage ?: "Profile save failed")
                        }
                }
            }
            .addOnFailureListener {
                notify(it.localizedMessage ?: "Unable to access user profile")
            }
    }

    private fun signInWithGoogle() {
        startActivityForResult(googleSignInClient.signInIntent, RC_SIGN_IN)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != RC_SIGN_IN) return

        try {
            val account = GoogleSignIn
                .getSignedInAccountFromIntent(data)
                .getResult(ApiException::class.java)

            val token = account.idToken
            if (token.isNullOrEmpty()) {
                notify("Google ID token missing. Please try again.")
                return
            }

            val credential = GoogleAuthProvider.getCredential(token, null)
            auth.signInWithCredential(credential)
                .addOnCompleteListener(this) { task ->
                    if (task.isSuccessful) {
                        saveUserProfile {
                            notify("Google Sign-In successful")
                            showDashboard()
                        }
                    } else {
                        notify(task.exception?.localizedMessage ?: "Google Sign-In failed")
                    }
                }
        } catch (error: ApiException) {
            notify(
                if (error.statusCode == 12501) "Google Sign-In cancelled"
                else "Google Sign-In failed. Code: ${error.statusCode}"
            )
        } catch (error: Exception) {
            notify(error.localizedMessage ?: "Unable to sign in with Google")
        }
    }

    private fun bg(color: Int, radius: Int = 18): GradientDrawable =
        GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.rgb(12, 31, 63), color, Color.rgb(8, 20, 43))
        ).apply {
            cornerRadius = dp(radius).toFloat()
            setStroke(dp(1), Color.rgb(0, 190, 255))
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
            elevation = dp(7).toFloat()
            setShadowLayer(dp(7).toFloat(), 0f, 0f, Color.argb(90, 0, 170, 255))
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
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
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
                intArrayOf(Color.rgb(5, 12, 31), Color.rgb(10, 29, 59), Color.rgb(4, 10, 25))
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
        brand(page, "Your journey starts here")

        addText(page, "Welcome Back", 25f, white, true).gravity = Gravity.CENTER
        addSpace(page, 12)

        val email = input("Email address")
        val password = input("Password", true)
        page.addView(email)
        page.addView(password)

        val forgot = text("Forgot Password?", 14f, blue, true).apply {
            gravity = Gravity.END
            setPadding(0, dp(12), 0, dp(12))
            setOnClickListener { showForgot() }
        }
        page.addView(forgot)

        addButton(page, "LOGIN TO ACCOUNT") {
            val e = email.text.toString().trim()
            val p = password.text.toString()
            if (e.isBlank() || p.isBlank()) {
                notify("Please enter your email and password")
                return@addButton
            }
            auth.signInWithEmailAndPassword(e, p)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) saveUserProfile { showDashboard() }
                    else notify(task.exception?.localizedMessage ?: "Login failed")
                }
        }

        addButton(page, "CONTINUE WITH GOOGLE", Color.rgb(45, 65, 95)) {
            signInWithGoogle()
        }

        val signup = text("Don't have an account?  CREATE ACCOUNT", 14f, green, true).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(18), 0, dp(18))
            setOnClickListener { showSignup() }
        }
        page.addView(signup)
        addLegalLinks(page)
    }

    private fun showSignup() {
        val page = startPage()
        brand(page, "Create your Life OS account")
        addText(page, "Create Account", 25f, white, true)
        addSpace(page, 12)

        val name = input("Full name").apply {
            inputType = InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_VARIATION_PERSON_NAME
        }
        val email = input("Email address")
        val password = input("Create password", true)
        val confirm = input("Confirm password", true)

        page.addView(name)
        page.addView(email)
        page.addView(password)
        page.addView(confirm)

        addButton(page, "CREATE MY ACCOUNT") {
            val n = name.text.toString().trim()
            val e = email.text.toString().trim()
            val p = password.text.toString()
            val c = confirm.text.toString()

            if (n.isBlank() || e.isBlank() || p.isBlank() || c.isBlank()) {
                notify("Please complete all fields")
                return@addButton
            }
            if (p.length < 6) {
                notify("Password must be at least 6 characters")
                return@addButton
            }
            if (p != c) {
                notify("Passwords do not match")
                return@addButton
            }

            auth.createUserWithEmailAndPassword(e, p)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        val profile = UserProfileChangeRequest.Builder()
                            .setDisplayName(n)
                            .build()
                        auth.currentUser?.updateProfile(profile)
                            ?.addOnCompleteListener { updateTask ->
                                if (updateTask.isSuccessful) {
                                    saveUserProfile { showDashboard() }
                                } else {
                                    notify("Profile name update failed")
                                }
                            } ?: notify("User account not found")
                    } else {
                        notify(task.exception?.localizedMessage ?: "Signup failed")
                    }
                }
        }

        addButton(page, "SIGN UP WITH GOOGLE", Color.rgb(45, 65, 95)) {
            signInWithGoogle()
        }

        val back = text("Already have an account? LOGIN", 14f, green, true).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(18), 0, dp(18))
            setOnClickListener { showLogin() }
        }
        page.addView(back)
        addLegalLinks(page)
    }

    private fun showForgot() {
        val page = startPage()
        brand(page, "Recover your account")
        addText(page, "Reset Password", 25f, white, true)
        addSpace(page, 12)

        val email = input("Registered email address")
        page.addView(email)

        addButton(page, "SEND RESET EMAIL") {
            val address = email.text.toString().trim()
            if (address.isBlank()) {
                notify("Enter your email address")
                return@addButton
            }
            auth.sendPasswordResetEmail(address)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        notify("Password reset email sent")
                        showLogin()
                    } else {
                        notify(task.exception?.localizedMessage ?: "Request failed")
                    }
                }
        }

        addButton(page, "BACK TO LOGIN", green) { showLogin() }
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
            setPadding(dp(18), dp(20), dp(18), dp(24))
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
        navItem(nav, "Calendar") { showCalendar() }
        navItem(nav, "AI") { showAi() }
        navItem(nav, "Profile") { showProfile() }

        dashboardHome()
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
            "AI" -> "✦"
            else -> "●"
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
        val user = auth.currentUser
        val name = user?.displayName?.substringBefore(" ")?.ifBlank { "there" } ?: "there"
        val today = java.text.SimpleDateFormat(
            "EEEE, dd MMMM", java.util.Locale.getDefault()
        ).format(java.util.Date())

        addText(content, "Life OS", 29f, white, true)
        addText(content, "Your Life. One Intelligent Assistant.", 12f, grey)
        addSpace(content, 18)

        val welcome = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(17), dp(18), dp(17), dp(18))
            background = bg(Color.rgb(13, 55, 95), 20)
        }
        addText(welcome, "Good day, $name!", 22f, white, true)
        addSpace(welcome, 5)
        addText(welcome, today, 13f, Color.rgb(120, 220, 255))
        addText(welcome, "Let's make today simple and organized.", 13f, grey)
        content.addView(welcome)
        addSpace(content, 16)

        addButton(content, "🎙  TAP TO SPEAK WITH LIFE OS", blue) { showAi() }
        addSpace(content, 8)

        addText(content, "Your Day at a Glance", 19f, white, true)
        addSpace(content, 7)
        card(content, "Tasks", "Your daily tasks will appear here.", blue)
        card(content, "Upcoming Reminders", "No reminders have been added yet.", green)
        card(content, "Calendar", "Plan your day and keep important dates together.", Color.rgb(175, 120, 255))

        addSpace(content, 12)
        addText(content, "Quick Access", 19f, white, true)
        addButton(content, "✓  My Tasks") { showTasks() }
        addButton(content, "▦  Calendar") { showCalendar() }
        addButton(content, "✎  Notes & Ideas") { comingSoon("Notes") }
        addButton(content, "☷  Smart Lists") { comingSoon("Smart Lists") }
        addButton(content, "⏰  Alarms & Reminders") { comingSoon("Alarms & Reminders") }
        addButton(content, "✦  AI Assistant", green) { showAi() }
        addButton(content, "⚙  Settings") { showSettings() }
        if (isAdmin()) addButton(content, "ADMIN PANEL") { showAdminPanel() }

        addSpace(content, 10)
        card(content, "Life OS", "Smart • Simple • Organized", green)
        addText(content, "Built by Kinetix Digital", 11f, grey).gravity = Gravity.CENTER
    }

    private fun createReminderChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel("life_os_reminders", "Life OS reminders", NotificationManager.IMPORTANCE_HIGH))
        }
    }
    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 7101)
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
            LocalReminder.add(this, title, types[spinner.selectedItemPosition], dueAt)
            notify(if (events) "Event saved and reminder scheduled" else "Task saved and reminder scheduled")
            showPlanner(events)
        }
        addSpace(content, 14); addText(content, if (events) "Upcoming Events" else "Your Tasks", 19f, white, true)
        val eventKinds = listOf("Birthday", "School", "College", "Exam", "Appointment", "Meeting", "Family Event", "Other")
        val items = LocalReminder.all(this).filter { (if (events) it.optString("category") in eventKinds else it.optString("category") !in eventKinds) && !it.optBoolean("done") }.sortedBy { it.optLong("time") }
        if (items.isEmpty()) card(content, "Nothing scheduled", "Add your first item above.", green)
        items.forEach { item ->
            val id = item.optLong("id")
            val whenText = java.text.SimpleDateFormat("EEE, dd MMM • hh:mm a", java.util.Locale.getDefault()).format(java.util.Date(item.optLong("time")))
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
    private fun showAi() {
        content.removeAllViews()
        addText(content, "Life OS Smart Assistant", 24f, white, true)
        addText(content, "Basic help works offline — no API key, paid service or AI quota.", 13f, grey)
        val question = input("Ask about tasks, study, birthdays or planning").apply { inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE }
        content.addView(question)
        val answer = text("Your offline assistant is ready.", 14f, white).apply { setPadding(dp(12), dp(14), dp(12), dp(14)); background = bg(panel, 14) }
        content.addView(answer)
        addButton(content, "ASK LIFE OS", blue) { answer.text = OfflineAssistant.answer(question.text.toString()) }
        card(content, "Offline assistant", "This is a built-in rule-based helper, not a full generative AI model. It needs no API key or internet connection.", green)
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
        addText(content, "MY PROFILE", 23f, white, true)
        addSpace(content, 12)

        val user = auth.currentUser
        card(
            content,
            "Account Information",
            "Name: ${user?.displayName ?: "User"}\nEmail: ${user?.email ?: "Not available"}\nUser ID: ${user?.uid ?: "Not available"}"
        )

        addButton(content, "SETTINGS", green) { showSettings() }
        addButton(content, "✦ INVITE YOUR FRIEND ✦") { shareInvite() }
        addButton(content, "HELP & SUPPORT") { showHelpSupport() }
        addButton(content, "ABOUT APP") { showAbout() }
        addButton(content, "PRIVACY POLICY") { openWebPage(privacyUrl) }
        addButton(content, "TERMS & CONDITIONS") { openWebPage(termsUrl) }
        addButton(content, "LOG OUT", Color.RED) {
            auth.signOut()
            googleSignInClient.signOut().addOnCompleteListener { showLogin() }
        }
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
        addText(content, "APP SETTINGS", 24f, white, true)
        addText(content, "Manage your account and app preferences.", 14f, grey)
        addSpace(content, 14)

        val user = auth.currentUser
        card(
            content,
            "Account Settings",
            "Name: ${user?.displayName ?: "User"}\nEmail: ${user?.email ?: "Not available"}"
        )

        addButton(content, "SEND PASSWORD RESET EMAIL") {
            val address = auth.currentUser?.email
            if (address.isNullOrBlank()) {
                notify("No email address is linked to this account")
            } else {
                auth.sendPasswordResetEmail(address)
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) notify("Password reset email sent to $address")
                        else notify(task.exception?.localizedMessage ?: "Unable to send reset email")
                    }
            }
        }

        card(content, "App Appearance", "Neon dark theme is active.", green)
        card(content, "Notifications", "Push notification controls are not available in this version yet.")
        addButton(content, "INVITE YOUR FRIEND", green) { shareInvite() }
        addButton(content, "HELP & SUPPORT") { showHelpSupport() }
        addButton(content, "PRIVACY POLICY") { openWebPage(privacyUrl) }
        addButton(content, "TERMS & CONDITIONS") { openWebPage(termsUrl) }
        addButton(content, "ABOUT APP") { showAbout() }
        addButton(content, "BACK TO PROFILE") { showProfile() }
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

        card(content, "1. Create Account", "Select Sign Up. Enter your name, email and password, then follow the on-screen instructions.")
        card(content, "2. Login", "Enter your registered email and password, or use Google Sign-In.")
        card(content, "3. Forgot Password", "Select Forgot Password on the login screen. Enter your registered email and follow the reset instructions.")
        card(content, "4. Tasks", "The Tasks section is being prepared. Check future app updates for availability.")
        card(content, "5. Offers", "The Offers section is being prepared. Any future features will be described in an app update.")
        card(content, "6. Wallet", "Your current displayed balance is 0 PKR.")
        card(content, "7. Account & Profile", "Open Profile to view your account details, read app policies, contact support or log out.")
        card(content, "8. Common Problems", "Check your internet connection, confirm your login details and restart the app. If the problem continues, contact support.")
        card(content, "9. Contact Support", "Email our support team with a short description of the issue. Never share your password or verification codes.")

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
            "Life OS is designed to provide a simple, user-friendly experience with account, learning and demonstration features."
        )
        card(
            content,
            "Wallet",
            "Your current displayed balance is 0 PKR.",
            green
        )
        addText(content, "Version 1.0", 14f, green, true)
        addText(content, "Support: $supportEmail", 14f, grey)
        addLegalLinks(content)
        addButton(content, "BACK TO PROFILE") { showProfile() }
        addButton(content, "BACK TO HOME", green) { dashboardHome() }
    }

    private fun showAdminPanel() {
        if (!isAdmin()) {
            notify("Admin access denied")
            dashboardHome()
            return
        }

        content.removeAllViews()
        addText(content, "ADMIN PANEL", 25f, green, true)
        card(
            content,
            "Administrator Access",
            "This panel provides a basic registered-user list."
        )
        addButton(content, "VIEW REGISTERED USERS") { showAdminUsers() }
        addButton(content, "BACK TO DASHBOARD", green) { dashboardHome() }
    }

    private fun showAdminUsers() {
        if (!isAdmin()) {
            notify("Admin access denied")
            dashboardHome()
            return
        }

        content.removeAllViews()
        addText(content, "REGISTERED USERS", 23f, white, true)
        addText(content, "Loading users...", 14f, grey)

        firestore.collection("users")
            .get()
            .addOnSuccessListener { users ->
                if (!isAdmin()) {
                    notify("Admin access denied")
                    dashboardHome()
                    return@addOnSuccessListener
                }

                content.removeAllViews()
                addText(content, "REGISTERED USERS", 23f, white, true)
                addText(content, "Total users: ${users.size()}", 14f, green)

                if (users.isEmpty) {
                    addText(content, "No users found.", 14f, grey)
                } else {
                    users.documents.forEachIndexed { index, document ->
                        val name = document.getString("name") ?: "Unknown User"
                        val email = document.getString("email") ?: "No email"
                        card(
                            content,
                            "${index + 1}. $name",
                            "Email: $email\nUID: ${document.id}"
                        )
                    }
                }
                addButton(content, "BACK TO ADMIN PANEL", green) { showAdminPanel() }
            }
            .addOnFailureListener {
                content.removeAllViews()
                addText(
                    content,
                    "Unable to load users. Check Firestore Rules and internet connection.",
                    14f,
                    Color.RED
                )
                addButton(content, "BACK TO ADMIN PANEL") { showAdminPanel() }
            }
    }
}
