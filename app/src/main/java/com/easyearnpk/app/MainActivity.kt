package com.easyearnpk.app
import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.content.Intent
import android.net.Uri
import android.widget.*
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.auth.GoogleAuthProvider
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import java.util.Locale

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

    private var walletBalance = 0.0
    private var totalEarnings = 0.0

    private fun isAdmin(): Boolean {
        return auth.currentUser?.uid == ADMIN_UID
    }

    private fun dp(v: Int): Int =
        (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        val gso = GoogleSignInOptions.Builder(
            GoogleSignInOptions.DEFAULT_SIGN_IN
        )
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()

        googleSignInClient = GoogleSignIn.getClient(this, gso)

        if (auth.currentUser != null) {
            saveUserProfile {
                showDashboard()
            }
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

        val userId = user.uid
        val email = user.email ?: ""
        val name = user.displayName
            ?: email.substringBefore("@").ifBlank { "Member" }

        val profileRef = firestore.collection("users").document(userId)

        profileRef.get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    profileRef.update(
                        "updatedAt",
                        FieldValue.serverTimestamp()
                    ).addOnSuccessListener {
                        onSuccess()
                    }.addOnFailureListener { error ->
                        notify(
                            error.localizedMessage
                                ?: "Profile update failed"
                        )
                    }
                } else {
                    val profile = hashMapOf(
                        "name" to name,
                        "email" to email,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )

                    profileRef.set(profile)
                        .addOnSuccessListener {
                            onSuccess()
                        }
                        .addOnFailureListener { error ->
                            notify(
                                error.localizedMessage
                                    ?: "Profile save failed"
                            )
                        }
                }
            }
            .addOnFailureListener { error ->
                notify(
                    error.localizedMessage
                        ?: "Unable to access user profile"
                )
            }
    }

    private fun signInWithGoogle() {
        startActivityForResult(
            googleSignInClient.signInIntent,
            RC_SIGN_IN
        )
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == RC_SIGN_IN) {
            try {
                val task =
                    GoogleSignIn.getSignedInAccountFromIntent(data)

                val account =
                    task.getResult(ApiException::class.java)

                val idToken = account.idToken

                if (idToken.isNullOrEmpty()) {
                    notify("Google ID token missing. Please try again.")
                    return
                }

                val credential =
                    GoogleAuthProvider.getCredential(idToken, null)

                auth.signInWithCredential(credential)
                    .addOnCompleteListener(this) { result ->
                        if (result.isSuccessful) {
                            saveUserProfile {
                                notify("Google Sign-In successful!")
                                showDashboard()
                            }
                        } else {
                            notify(
                                result.exception?.localizedMessage
                                    ?: "Google Sign-In failed"
                            )
                        }
                    }

            } catch (e: ApiException) {
                if (e.statusCode == 12501) {
                    notify("Google Sign-In cancelled")
                } else {
                    notify(
                        "Google Sign-In failed. Code: ${e.statusCode}"
                    )
                }
            } catch (e: Exception) {
                notify(
                    e.localizedMessage
                        ?: "Unable to sign in with Google"
                )
            }
        }
    }

    private fun bg(
        color: Int,
        radius: Int = 18
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            setStroke(
                dp(1),
                Color.rgb(37, 75, 115)
            )
        }
    }

    private fun text(
        value: String,
        size: Float,
        color: Int = white,
        bold: Boolean = false
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)

            if (bold) {
                typeface = Typeface.DEFAULT_BOLD
            }
        }
    }

    private fun addSpace(
        parent: LinearLayout,
        height: Int
    ) {
        parent.addView(
            View(this),
            LinearLayout.LayoutParams(1, dp(height))
        )
    }

    private fun addText(
        parent: LinearLayout,
        value: String,
        size: Float,
        color: Int = white,
        bold: Boolean = false
    ): TextView {
        val v = text(value, size, color, bold)
        parent.addView(v)
        return v
    }

    private fun button(
        label: String,
        color: Int = blue
    ): TextView {
        return TextView(this).apply {
            text = label
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
            gravity = Gravity.CENTER
            background = bg(color, 14)
            setPadding(
                dp(12),
                dp(15),
                dp(12),
                dp(15)
            )
        }
    }

    private fun addButton(
        parent: LinearLayout,
        label: String,
        color: Int = blue,
        action: () -> Unit
    ) {
        val b = button(label, color)

        val p = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(54)
        )

        p.setMargins(0, dp(7), 0, dp(7))

        parent.addView(b, p)
        b.setOnClickListener { action() }
    }

    private fun input(
        hint: String,
        password: Boolean = false
    ): EditText {
        return EditText(this).apply {
            this.hint = hint
            textSize = 15f
            setTextColor(white)
            setHintTextColor(grey)

            setPadding(
                dp(16),
                dp(12),
                dp(16),
                dp(12)
            )

            background = bg(panel, 13)

            inputType = if (password) {
                InputType.TYPE_CLASS_TEXT or
                    InputType.TYPE_TEXT_VARIATION_PASSWORD
            } else {
                InputType.TYPE_CLASS_TEXT or
                    InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            }

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(55)
            ).apply {
                setMargins(0, dp(7), 0, dp(7))
            }
        }
    }

    private fun notify(message: String) {
        Toast.makeText(
            this,
            message,
            Toast.LENGTH_LONG
        ).show()
    }

    private fun openWebPage(url: String) {
        try {
            startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse(url)
                )
            )
        } catch (e: Exception) {
            notify("Unable to open page. Please try again.")
        }
    }

    private fun openSupportEmail() {
        try {
            val subject =
                Uri.encode("Easy Earn PK Support")

            val body = Uri.encode(
                "Hello Easy Earn PK Support Team,\n\n" +
                    "Please help me with the following issue:\n\n"
            )

            val uri = Uri.parse(
                "mailto:$supportEmail?subject=$subject&body=$body"
            )

            startActivity(
                Intent(Intent.ACTION_SENDTO, uri)
            )
        } catch (e: Exception) {
            notify("No email app found on this device.")
        }
    }

    private fun addLegalLinks(parent: LinearLayout) {
        addSpace(parent, 18)

        val privacy =
            text("Privacy Policy", 14f, blue, true)

        privacy.gravity = Gravity.CENTER
        privacy.setPadding(0, dp(10), 0, dp(10))

        parent.addView(privacy)

        privacy.setOnClickListener {
            openWebPage(privacyUrl)
        }

        val terms =
            text("Terms & Conditions", 14f, green, true)

        terms.gravity = Gravity.CENTER
        terms.setPadding(0, dp(10), 0, dp(10))

        parent.addView(terms)

        terms.setOnClickListener {
            openWebPage(termsUrl)
        }
    }

    private fun startPage(): LinearLayout {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                dp(22),
                dp(24),
                dp(22),
                dp(24)
            )
            setBackgroundColor(navy)
        }

        val scroll = ScrollView(this)
        scroll.addView(page)
        setContentView(scroll)

        return page
    }

    private fun brand(
        parent: LinearLayout,
        subtitle: String
    ) {
        val logo =
            text("EASY EARN PK", 27f, blue, true)

        logo.gravity = Gravity.CENTER
        parent.addView(logo)

        val sub = text(subtitle, 13f, grey)
        sub.gravity = Gravity.CENTER
        parent.addView(sub)

        addSpace(parent, 24)
    }

    private fun showLogin() {
        val page = startPage()

        brand(
            page,
            "Your journey to opportunities starts here"
        )

        val heading =
            addText(page, "Welcome Back", 25f, white, true)

        heading.gravity = Gravity.CENTER
        addSpace(page, 7)

        val desc =
            addText(
                page,
                "Login to access your account",
                14f,
                grey
            )

        desc.gravity = Gravity.CENTER
        addSpace(page, 24)

        val email = input("Email address")
        val password = input("Password", true)

        page.addView(email)
        page.addView(password)

        val showPassword = CheckBox(this).apply {
            text = "Show password"
            setTextColor(grey)

            buttonTintList =
                android.content.res.ColorStateList.valueOf(blue)
        }

        page.addView(showPassword)

        showPassword.setOnCheckedChangeListener {
                _, checked ->

            val pos = password.selectionStart

            password.inputType = if (checked) {
                InputType.TYPE_CLASS_TEXT or
                    InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            } else {
                InputType.TYPE_CLASS_TEXT or
                    InputType.TYPE_TEXT_VARIATION_PASSWORD
            }

            password.setSelection(
                pos.coerceIn(0, password.text.length)
            )
        }

        val forgot =
            text("Forgot Password?", 14f, blue, true)

        forgot.gravity = Gravity.END
        forgot.setPadding(0, dp(12), 0, dp(12))
        page.addView(forgot)

        addButton(page, "LOGIN TO ACCOUNT") {
            val e = email.text.toString().trim()
            val p = password.text.toString()

            if (e.isEmpty() || p.isEmpty()) {
                notify("Please enter your email and password")
                return@addButton
            }

            auth.signInWithEmailAndPassword(e, p)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        saveUserProfile {
                            showDashboard()
                        }
                    } else {
                        notify(
                            task.exception?.localizedMessage
                                ?: "Login failed"
                        )
                    }
                }
        }

        addButton(
            page,
            "CONTINUE WITH GOOGLE",
            Color.rgb(45, 65, 95)
        ) {
            signInWithGoogle()
        }

        forgot.setOnClickListener {
            showForgot()
        }

        addSpace(page, 12)

        val newAccount = text(
            "Don't have an account?  CREATE ACCOUNT",
            14f,
            green,
            true
        )

        newAccount.gravity = Gravity.CENTER
        newAccount.setPadding(
            0,
            dp(18),
            0,
            dp(18)
        )

        page.addView(newAccount)

        newAccount.setOnClickListener {
            showSignup()
        }

        addSpace(page, 25)

        val footer =
            text("Secure account access", 12f, grey)

        footer.gravity = Gravity.CENTER
        page.addView(footer)

        addLegalLinks(page)
    }

    private fun showSignup() {
        val page = startPage()

        brand(
            page,
            "Create your Easy Earn PK account"
        )

        addText(
            page,
            "Create Account",
            25f,
            white,
            true
        )

        addSpace(page, 10)

        addText(
            page,
            "Join us and explore new opportunities.",
            14f,
            grey
        )

        addSpace(page, 18)

        val name = input("Full name")

        name.inputType =
            InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_VARIATION_PERSON_NAME

        val email = input("Email address")
        val password = input("Create password", true)
        val confirm = input("Confirm password", true)

        page.addView(name)
        page.addView(email)
        page.addView(password)
        page.addView(confirm)

        val show = CheckBox(this).apply {
            text = "Show passwords"
            setTextColor(grey)
        }

        page.addView(show)

        show.setOnCheckedChangeListener {
                _, checked ->

            val type = if (checked) {
                InputType.TYPE_CLASS_TEXT or
                    InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            } else {
                InputType.TYPE_CLASS_TEXT or
                    InputType.TYPE_TEXT_VARIATION_PASSWORD
            }

            password.inputType = type
            confirm.inputType = type
        }

        addSpace(page, 12)

        addButton(page, "CREATE MY ACCOUNT") {
            val n = name.text.toString().trim()
            val e = email.text.toString().trim()
            val p = password.text.toString()
            val c = confirm.text.toString()

            if (
                n.isEmpty() ||
                e.isEmpty() ||
                p.isEmpty() ||
                c.isEmpty()
            ) {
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
                        val profile =
                            UserProfileChangeRequest.Builder()
                                .setDisplayName(n)
                                .build()

                        auth.currentUser?.updateProfile(profile)
                            ?.addOnCompleteListener { updateTask ->
                                if (updateTask.isSuccessful) {
                                    saveUserProfile {
                                        showDashboard()
                                    }
                                } else {
                                    notify("Profile name update failed")
                                }
                            } ?: notify("User account not found")
                    } else {
                        notify(
                            task.exception?.localizedMessage
                                ?: "Signup failed"
                        )
                    }
                }
        }

        addButton(
            page,
            "SIGN UP WITH GOOGLE",
            Color.rgb(45, 65, 95)
        ) {
            signInWithGoogle()
        }

        addSpace(page, 15)

        val back =
            text("Already have an account? LOGIN", 14f, green, true)

        back.gravity = Gravity.CENTER
        back.setPadding(0, dp(18), 0, dp(18))

        page.addView(back)

        back.setOnClickListener {
            showLogin()
        }

        addLegalLinks(page)
    }

    private fun showForgot() {
        val page = startPage()

        brand(
            page,
            "Recover your account"
        )

        addText(
            page,
            "Reset Password",
            25f,
            white,
            true
        )

        addSpace(page, 12)

        addText(
            page,
            "Enter your registered email address.",
            14f,
            grey
        )

        addSpace(page, 15)

        val email = input("Email address")
        page.addView(email)

        addButton(page, "SEND RESET EMAIL") {
            val e = email.text.toString().trim()

            if (e.isEmpty()) {
                notify("Enter your email address")
                return@addButton
            }

            auth.sendPasswordResetEmail(e)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        notify("Password reset email sent")
                        showLogin()
                    } else {
                        notify(
                            task.exception?.localizedMessage
                                ?: "Request failed"
                        )
                    }
                }
        }

        addButton(
            page,
            "BACK TO LOGIN",
            green
        ) {
            showLogin()
        }

        addLegalLinks(page)
    }

    private fun showDashboard() {
        startPage()
        brand()

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 12, 20, 100)
        }

        when (currentTab) {
            "Home" -> dashboardHome(content)
            "Tasks" -> comingSoon(content, "Tasks")
            "Wallet" -> showWallet(content)
            "Profile" -> showProfile()
            else -> dashboardHome(content)
        }

        root.addView(content)

        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.WHITE)
            elevation = 12f
        }

        val tabs = listOf("Home", "Tasks", "Wallet", "Profile")
        tabs.forEach { tab ->
            bottom.addView(navItem(tab), LinearLayout.LayoutParams(0, 64, 1f))
        }

        root.addView(
            bottom,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                64
            ).apply {
                gravity = Gravity.BOTTOM
            }
        )
    }

    private inner class NavIconView(
        context: Context,
        private val type: String,
        private val selected: Boolean
    ) : View(context) {

        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            val color = if (selected) blue else Color.GRAY
            paint.color = color
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2.8f
            paint.strokeCap = Paint.Cap.ROUND
            paint.strokeJoin = Paint.Join.ROUND

            val cx = width / 2f
            val cy = height / 2f

            when (type) {
                "Home" -> {
                    val path = Path().apply {
                        moveTo(cx - 13, cy)
                        lineTo(cx, cy - 12)
                        lineTo(cx + 13, cy)
                        moveTo(cx - 9, cy - 3)
                        lineTo(cx - 9, cy + 12)
                        lineTo(cx + 9, cy + 12)
                        lineTo(cx + 9, cy - 3)
                    }
                    canvas.drawPath(path, paint)
                    canvas.drawLine(cx - 3, cy + 12, cx - 3, cy + 3, paint)
                    canvas.drawLine(cx + 3, cy + 12, cx + 3, cy + 3, paint)
                }

                "Tasks" -> {
                    val rect = RectF(cx - 11, cy - 13, cx + 11, cy + 13)
                    canvas.drawRoundRect(rect, 3f, 3f, paint)
                    canvas.drawLine(cx - 5, cy - 5, cx + 6, cy - 5, paint)
                    canvas.drawLine(cx - 5, cy, cx + 6, cy, paint)
                    canvas.drawLine(cx - 5, cy + 5, cx + 3, cy + 5, paint)
                }

                "Wallet" -> {
                    val rect = RectF(cx - 13, cy - 9, cx + 13, cy + 10)
                    canvas.drawRoundRect(rect, 3f, 3f, paint)
                    canvas.drawLine(cx - 13, cy - 4, cx + 13, cy - 4, paint)
                    canvas.drawCircle(cx + 6, cy + 3, 1.5f, paint)
                }

                "Profile" -> {
                    canvas.drawCircle(cx, cy - 7, 6f, paint)
                    val rect = RectF(cx - 12, cy + 2, cx + 12, cy + 15)
                    canvas.drawArc(rect, 180f, 180f, false, paint)
                }
            }
        }
    }

    private fun navItem(tab: String): LinearLayout {
        val selected = currentTab == tab

        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(4, 5, 4, 5)
            setBackgroundColor(Color.WHITE)

            addView(
                NavIconView(this@MainActivity, tab, selected),
                LinearLayout.LayoutParams(30, 30)
            )

            addView(
                TextView(this@MainActivity).apply {
                    text = tab
                    textSize = 11f
                    gravity = Gravity.CENTER
                    setTextColor(if (selected) blue else Color.GRAY)
                    setPadding(0, 3, 0, 0)
                }
            )

            setOnClickListener {
                currentTab = tab
                showDashboard()
            }
        }
    }

    private fun card(
        parent: LinearLayout,
        heading: String,
        description: String,
        accent: Int = blue
    ) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 14, 16, 14)
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = 16f
                setStroke(1, Color.LTGRAY)
            }
            elevation = 2f
        }

        val titleView = TextView(this).apply {
            text = heading
            textSize = 17f
            setTextColor(accent)
            setTypeface(null, Typeface.BOLD)
        }

        val descriptionView = TextView(this).apply {
            text = description
            textSize = 13f
            setTextColor(Color.DKGRAY)
            setPadding(0, 7, 0, 0)
        }

        box.addView(titleView)
        box.addView(descriptionView)

        parent.addView(
            box,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 12
            }
        )
    }

    private fun dashboardHome(parent: LinearLayout) {
        addText(parent, "Welcome to Easy Earn PK", 22f, Color.BLACK, true)
        addText(parent, "Explore the app and learn how its features work.", 14f)

        addSpace(parent, 16)

        card(
            parent,
            "Demo Points",
            "0 points\n\nThis is a demonstration display only. These points have no cash value and cannot be withdrawn.",
            blue
        )

        addText(parent, "Explore Features", 18f, Color.BLACK, true)
        addSpace(parent, 8)

        addButton(parent, "Tasks") {
            currentTab = "Tasks"
            showDashboard()
        }

        addButton(parent, "Offers") {
            comingSoon("Offers")
        }

        addButton(parent, "Referrals") {
            comingSoon("Referrals")
        }

        addButton(parent, "Demo Wallet") {
            currentTab = "Wallet"
            showDashboard()
        }

        addButton(parent, "Help & Support") {
            showHelpSupport()
        }

        if (isAdmin()) {
            addSpace(parent, 8)
            addButton(parent, "Admin Panel") {
                showAdminPanel()
            }
        }
    }

    private fun comingSoon(parent: LinearLayout, title: String) {
        addText(parent, title, 22f, Color.BLACK, true)
        addSpace(parent, 10)

        card(
            parent,
            "$title Coming Soon",
            "This section is being prepared. Please check again later."
        )

        addButton(parent, "Back to Home") {
            currentTab = "Home"
            showDashboard()
        }
    }

    private fun showWallet(parent: LinearLayout) {
        addText(parent, "Demo Wallet", 23f, Color.BLACK, true)
        addText(parent, "Illustrative points display only", 13f)

        addSpace(parent, 18)

        card(
            parent,
            "Available Demo Points",
            "0 points",
            blue
        )

        card(
            parent,
            "Important Information",
            "These are sample points for demonstrating the app interface. They are not money, have no monetary value, and cannot be transferred or withdrawn.",
            Color.rgb(190, 100, 20)
        )

        addButton(parent, "Back to Home") {
            currentTab = "Home"
            showDashboard()
        }

        addButton(parent, "Help & Support") {
            showHelpSupport()
        }
    }

    private fun showProfile() {
        startPage()
        brand()

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 15, 20, 100)
        }

        addText(content, "My Profile", 24f, Color.BLACK, true)
        addSpace(content, 12)

        val user = auth.currentUser

        card(
            content,
            "Account Information",
            "Name: ${user?.displayName ?: "Not available"}\nEmail: ${user?.email ?: "Not available"}\nUser ID: ${user?.uid ?: "Not available"}"
        )

        addButton(content, "Help & Support") {
            showHelpSupport()
        }

        addButton(content, "About Easy Earn PK") {
            showAbout()
        }

        addButton(content, "Privacy Policy") {
            openWebPage(privacyUrl)
        }

        addButton(content, "Terms & Conditions") {
            openWebPage(termsUrl)
        }

        addButton(content, "Sign Out") {
            auth.signOut()
            googleSignInClient.signOut()
            currentTab = "Home"
            showLogin()
        }

        root.addView(content)

        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.WHITE)
            elevation = 12f
        }

        listOf("Home", "Tasks", "Wallet", "Profile").forEach { tab ->
            bottom.addView(navItem(tab), LinearLayout.LayoutParams(0, 64, 1f))
        }

        root.addView(
            bottom,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                64
            ).apply {
                gravity = Gravity.BOTTOM
            }
        )
    }

    private fun showHelpSupport() {
        startPage()
        brand()

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 12, 20, 30)
        }

        addText(content, "Help & Support", 24f, Color.BLACK, true)
        addText(
            content,
            "Welcome to Easy Earn PK Help Center. Find answers to common questions below.",
            14f
        )

        addSpace(content, 15)

        card(
            content,
            "1. Create Account",
            "Open Easy Earn PK and select Sign Up. Enter your name, email address and password. Follow the instructions to create your account."
        )

        card(
            content,
            "2. Login",
            "Open the app and enter your registered email and password. You can also use the Google Sign-In option if it is available."
        )

        card(
            content,
            "3. Forgot Password",
            "On the login screen, select Forgot Password. Enter your registered email address and follow the password reset instructions sent to your inbox."
        )

        card(
            content,
            "4. Tasks",
            "The Tasks section is designed to display app activities and learning features. Availability may depend on future app updates."
        )

        card(
            content,
            "5. Offers",
            "The Offers section is being prepared. Features and availability will be announced through future app updates."
        )

        card(
            content,
            "6. Wallet",
            "The current wallet screen is for demonstration only. Demo points are not money, have no cash value and cannot be transferred or withdrawn."
        )

        card(
            content,
            "7. Account & Profile",
            "Open the Profile section to view your account information, access support, read the app policies or sign out."
        )

        card(
            content,
            "8. Common Problems",
            "If login does not work, check your internet connection and confirm that your email and password are correct. If you use Google Sign-In, make sure the correct Google account is selected. You can also try restarting the app."
        )

        card(
            content,
            "9. Contact Support",
            "If you need assistance, contact our support team using the button below. Include a short explanation of the issue. Never share your password or verification codes."
        )

        addButton(content, "Contact Support") {
            openSupportEmail()
        }

        addSpace(content, 8)

        addText(
            content,
            "Support Email: sardaraqeel030@gmail.com",
            14f,
            blue,
            true
        )

        addSpace(content, 15)
        addLegalLinks(content)

        addSpace(content, 15)

        addButton(content, "Back to Profile") {
            currentTab = "Profile"
            showDashboard()
        }

        addButton(content, "Back to Home") {
            currentTab = "Home"
            showDashboard()
        }

        root.addView(content)
    }

    private fun showAbout() {
        startPage()
        brand()

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 15, 20, 30)
        }

        addText(content, "About Easy Earn PK", 24f, Color.BLACK, true)
        addSpace(content, 12)

        card(
            content,
            "Our App",
            "Easy Earn PK is an application designed to provide a simple and user-friendly experience with account, learning and demonstration features."
        )

        card(
            content,
            "Our Goal",
            "Our goal is to make the app easy to understand and convenient to use. More features may be introduced in future updates."
        )

        card(
            content,
            "Demo Wallet Notice",
            "The current points display is for demonstration only. Points do not represent money and cannot be redeemed or withdrawn."
        )

        addText(
            content,
            "Support: sardaraqeel030@gmail.com",
            14f,
            blue,
            true
        )

        addSpace(content, 15)
        addLegalLinks(content)

        addButton(content, "Back to Profile") {
            currentTab = "Profile"
            showDashboard()
        }

        addButton(content, "Back to Home") {
            currentTab = "Home"
            showDashboard()
        }

        root.addView(content)
    }

    private fun isAdmin(): Boolean {
        return auth.currentUser?.uid == ADMIN_UID
    }

    private fun showAdminPanel() {
        if (!isAdmin()) {
            notify("Access denied")
            currentTab = "Home"
            showDashboard()
            return
        }

        startPage()
        brand()

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 15, 20, 30)
        }

        addText(content, "Admin Panel", 24f, Color.BLACK, true)

        card(
            content,
            "Administrator Access",
            "You are viewing the administration section."
        )

        addButton(content, "View Registered Users") {
            showAdminUsers()
        }

        addButton(content, "Back to Home") {
            currentTab = "Home"
            showDashboard()
        }

        root.addView(content)
    }

    private fun showAdminUsers() {
        if (!isAdmin()) {
            notify("Access denied")
            showDashboard()
            return
        }

        startPage()
        brand()

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 15, 20, 30)
        }

        addText(content, "Registered Users", 23f, Color.BLACK, true)
        addSpace(content, 10)

        val userList = TextView(this).apply {
            text = "Loading users..."
            textSize = 14f
            setTextColor(Color.DKGRAY)
        }

        content.addView(userList)

        db.collection("users")
            .get()
            .addOnSuccessListener { documents ->
                if (!isAdmin()) {
                    userList.text = "Access denied"
                    return@addOnSuccessListener
                }

                if (documents.isEmpty) {
                    userList.text = "No users found."
                } else {
                    val result = StringBuilder()

                    documents.documents.forEachIndexed { index, document ->
                        val name = document.getString("name") ?: "No name"
                        val email = document.getString("email") ?: "No email"
                        val uid = document.id

                        result.append("${index + 1}. $name\n")
                        result.append("Email: $email\n")
                        result.append("UID: $uid\n\n")
                    }

                    userList.text = result.toString()
                }
            }
            .addOnFailureListener {
                userList.text = "Unable to load users. Check Firestore permissions."
            }

        addSpace(content, 15)

        addButton(content, "Back to Admin Panel") {
            showAdminPanel()
        }

        addButton(content, "Back to Home") {
            currentTab = "Home"
            showDashboard()
        }

        root.addView(content)
    }
}
