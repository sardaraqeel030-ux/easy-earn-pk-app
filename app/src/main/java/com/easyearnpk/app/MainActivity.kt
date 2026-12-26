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
import java.text.SimpleDateFormat
import java.util.Locale

class MainActivity : Activity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var googleSignInClient: GoogleSignInClient
    private lateinit var firestore: FirebaseFirestore

    private lateinit var root: LinearLayout
    private lateinit var content: LinearLayout

    private val RC_SIGN_IN = 9001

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
    private var pendingWithdrawals = 0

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

        val profileRef = firestore
            .collection("users")
            .document(userId)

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
        val signInIntent = googleSignInClient.signInIntent
        startActivityForResult(signInIntent, RC_SIGN_IN)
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
                val task = GoogleSignIn.getSignedInAccountFromIntent(data)
                val account = task.getResult(ApiException::class.java)

                val idToken = account.idToken

                if (idToken.isNullOrEmpty()) {
                    notify("Google ID token missing. Please try again.")
                    return
                }

                val credential = GoogleAuthProvider.getCredential(
                    idToken,
                    null
                )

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
                    notify("Google Sign-In failed. Code: ${e.statusCode}")
                }
            } catch (e: Exception) {
                notify(
                    e.localizedMessage ?: "Unable to sign in with Google"
                )
            }
        }
    }

    private fun bg(color: Int, radius: Int = 18): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            setStroke(dp(1), Color.rgb(37, 75, 115))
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
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }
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
        val v = text(value, size, color, bold)
        parent.addView(v)
        return v
    }

    private fun button(label: String, color: Int = blue): TextView {
        return TextView(this).apply {
            text = label
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
            gravity = Gravity.CENTER
            background = bg(color, 14)
            setPadding(dp(12), dp(15), dp(12), dp(15))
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
            setPadding(dp(16), dp(12), dp(16), dp(12))
            background = bg(panel, 13)

            inputType = if (password) {
                InputType.TYPE_CLASS_TEXT or
                    InputType.TYPE_TEXT_VARIATION_PASSWORD
            } else {
                InputType.TYPE_CLASS_TEXT or
                    InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            }

            val p = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(55)
            )
            p.setMargins(0, dp(7), 0, dp(7))
            layoutParams = p
        }
    }

    private fun notify(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun openWebPage(url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            startActivity(intent)
        } catch (e: Exception) {
            notify("Unable to open page. Please try again.")
        }
    }

    private fun openSupportEmail() {
        try {
            val subject = Uri.encode("Easy Earn PK Support")
            val body = Uri.encode(
                "Hello Easy Earn PK Support Team,\n\n" +
                    "Please help me with the following issue:\n\n"
            )

            val uri = Uri.parse(
                "mailto:$supportEmail?subject=$subject&body=$body"
            )

            val intent = Intent(Intent.ACTION_SENDTO, uri)
            startActivity(intent)

        } catch (e: Exception) {
            notify("No email app found on this device.")
        }
    }

    private fun addLegalLinks(parent: LinearLayout) {
        addSpace(parent, 18)

        val privacy = text("Privacy Policy", 14f, blue, true)
        privacy.gravity = Gravity.CENTER
        privacy.setPadding(0, dp(10), 0, dp(10))
        parent.addView(privacy)
        privacy.setOnClickListener {
            openWebPage(privacyUrl)
        }

        val terms = text("Terms & Conditions", 14f, green, true)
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
            setPadding(dp(22), dp(24), dp(22), dp(24))
            setBackgroundColor(navy)
        }

        val scroll = ScrollView(this)
        scroll.addView(page)
        setContentView(scroll)
        return page
    }

    private fun brand(parent: LinearLayout, subtitle: String) {
        val logo = text("EASY EARN PK", 27f, blue, true)
        logo.gravity = Gravity.CENTER
        parent.addView(logo)

        val sub = text(subtitle, 13f, grey)
        sub.gravity = Gravity.CENTER
        parent.addView(sub)
        addSpace(parent, 24)
    }

    private fun showLogin() {
        val page = startPage()
        brand(page, "Your journey to opportunities starts here")

        val heading = addText(page, "Welcome Back", 25f, white, true)
        heading.gravity = Gravity.CENTER
        addSpace(page, 7)

        val desc = addText(
            page, "Login to access your account", 14f, grey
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

        showPassword.setOnCheckedChangeListener { _, checked ->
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

        val forgot = text("Forgot Password?", 14f, blue, true)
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
                            task.exception?.localizedMessage ?: "Login failed"
                        )
                    }
                }
        }

        addButton(page, "CONTINUE WITH GOOGLE", Color.rgb(45, 65, 95)) {
            signInWithGoogle()
        }

        forgot.setOnClickListener { showForgot() }

        addSpace(page, 12)

        val newAccount = text(
            "Don't have an account?  CREATE ACCOUNT",
            14f, green, true
        )
        newAccount.gravity = Gravity.CENTER
        newAccount.setPadding(0, dp(18), 0, dp(18))
        page.addView(newAccount)
        newAccount.setOnClickListener { showSignup() }

        addSpace(page, 25)
        val footer = text("Secure account access", 12f, grey)
        footer.gravity = Gravity.CENTER
        page.addView(footer)

        addLegalLinks(page)
    }

    private fun showSignup() {
        val page = startPage()
        brand(page, "Create your Easy Earn PK account")

        addText(page, "Create Account", 25f, white, true)
        addSpace(page, 10)
        addText(page, "Join us and explore new opportunities.", 14f, grey)
        addSpace(page, 18)

        val name = input("Full name")
        name.inputType = InputType.TYPE_CLASS_TEXT or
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

        show.setOnCheckedChangeListener { _, checked ->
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

            if (n.isEmpty() || e.isEmpty() || p.isEmpty() || c.isEmpty()) {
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
                                    saveUserProfile {
                                        showDashboard()
                                    }
                                } else {
                                    notify("Profile name update failed")
                                }
                            } ?: notify("User account not found")
                    } else {
                        notify(
                            task.exception?.localizedMessage ?: "Signup failed"
                        )
                    }
                }
        }

        addButton(page, "SIGN UP WITH GOOGLE", Color.rgb(45, 65, 95)) {
            signInWithGoogle()
        }

        addSpace(page, 15)

        val back = text("Already have an account? LOGIN", 14f, green, true)
        back.gravity = Gravity.CENTER
        page.addView(back)
        back.setPadding(0, dp(18), 0, dp(18))
        back.setOnClickListener { showLogin() }

        addLegalLinks(page)
    }

    private fun showForgot() {
        val page = startPage()
        brand(page, "Recover your account")

        addText(page, "Reset Password", 25f, white, true)
        addSpace(page, 12)
        addText(page, "Enter your registered email address.", 14f, grey)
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
                            task.exception?.localizedMessage ?: "Request failed"
                        )
                    }
                }
        }

        addButton(page, "BACK TO LOGIN", green) {
            showLogin()
        }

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
            setPadding(dp(20), dp(22), dp(20), dp(25))
        }

        scroll.addView(content)

        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            )
        )

        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(5), dp(10), dp(5), dp(10))
            setBackgroundColor(panel)
        }

        root.addView(
            nav,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(65)
            )
        )

        setContentView(root)

        navItem(nav, "Home") { dashboardHome() }
        navItem(nav, "Tasks") { comingSoon("Tasks") }
        navItem(nav, "Wallet") { showWallet() }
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

            val scale = minOf(
                width.toFloat() / dp(24),
                height.toFloat() / dp(24)
            )

            canvas.translate(
                (width - dp(24) * scale) / 2f,
                (height - dp(24) * scale) / 2f
            )
            canvas.scale(scale, scale)

            when (iconType) {
                "Home" -> drawHome(canvas)
                "Tasks" -> drawTasks(canvas)
                "Wallet" -> drawWalletIcon(canvas)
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

            val door = RectF(10f, 14f, 14f, 21f)
            canvas.drawRect(door, paint)
        }

        private fun drawTasks(canvas: Canvas) {
            val document = RectF(5f, 2.5f, 19f, 21.5f)
            canvas.drawRoundRect(document, 2f, 2f, paint)

            canvas.drawLine(9f, 8f, 15f, 8f, paint)
            canvas.drawLine(9f, 12f, 16f, 12f, paint)
            canvas.drawLine(9f, 16f, 15f, 16f, paint)
        }

        private fun drawWalletIcon(canvas: Canvas) {
            val body = RectF(2.5f, 5f, 21.5f, 20.5f)
            canvas.drawRoundRect(body, 3f, 3f, paint)

            canvas.drawLine(3f, 8f, 20f, 8f, paint)

            val clasp = RectF(14f, 11f, 21.5f, 16f)
            canvas.drawRoundRect(clasp, 1.5f, 1.5f, paint)

            canvas.drawCircle(17f, 13.5f, 0.8f, paint)
        }

        private fun drawProfile(canvas: Canvas) {
            canvas.drawCircle(12f, 7.5f, 4f, paint)

            val body = RectF(4f, 14f, 20f, 22f)
            canvas.drawRoundRect(body, 7f, 7f, paint)
        }
    }

    private fun navItem(
        parent: LinearLayout,
        label: String,
        action: () -> Unit
    ) {
        val item = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
        }

        val icon = NavIconView(label)
        item.addView(
            icon,
            LinearLayout.LayoutParams(dp(24), dp(24))
        )

        val title = text(label, 11f, blue, true)
        title.gravity = Gravity.CENTER
        item.addView(title)

        parent.addView(
            item,
            LinearLayout.LayoutParams(0, dp(48), 1f)
        )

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

        addText(
            content,
            "Welcome to Easy Earn PK",
            23f,
            white,
            true
        )

        addSpace(content, 5)

        addText(
            content,
            user?.displayName ?: "Member",
            15f,
            green,
            true
        )

        addSpace(content, 22)

        val balance = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(22), dp(18), dp(22))
            background = bg(panel, 20)
        }

        addText(balance, "TOTAL WALLET BALANCE", 13f, grey, true)
            .gravity = Gravity.CENTER

        addSpace(balance, 10)

        val dashboardBalanceText = addText(
            balance,
            "Rs. ${String.format(Locale.US, "%.2f", walletBalance)}",
            30f,
            green,
            true
        )
        dashboardBalanceText.gravity = Gravity.CENTER

        content.addView(
            balance,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(135)
            )
        )

        user?.let {
            firestore.collection("wallets")
                .document(it.uid)
                .get()
                .addOnSuccessListener { document ->
                    walletBalance =
                        (document.get("balance") as? Number)?.toDouble() ?: 0.0

                    dashboardBalanceText.text =
                        "Rs. ${String.format(Locale.US, "%.2f", walletBalance)}"
                }
        }

        addSpace(content, 24)

        addText(content, "Quick Access", 20f, white, true)
        addSpace(content, 12)

        addButton(content, "TASKS") {
            comingSoon("Tasks")
        }

        addButton(content, "OFFERS") {
            comingSoon("Offers")
        }

        addButton(content, "REFERRALS") {
            comingSoon("Referrals")
        }

        addButton(content, "WALLET") {
            showWallet()
        }

        addButton(content, "HELP & SUPPORT") {
            showHelpSupport()
        }

        addSpace(content, 18)

        val status = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            background = bg(panel, 16)
        }

        addText(status, "ACCOUNT STATUS", 13f, blue, true)
        addSpace(status, 7)
        addText(status, "Your account is active", 15f, green, true)

        content.addView(
            status,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        addSpace(content, 20)

        addText(
            content,
            "Easy Earn PK • Secure & Simple",
            12f,
            grey
        ).gravity = Gravity.CENTER
    }

    private fun comingSoon(title: String) {
        content.removeAllViews()

        addText(content, title, 25f, white, true)
        addSpace(content, 15)

        val panelView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(35), dp(20), dp(35))
            background = bg(panel, 18)
        }

        addText(panelView, "COMING SOON", 23f, green, true)
            .gravity = Gravity.CENTER

        addSpace(panelView, 12)

        addText(
            panelView,
            "This feature will be available in a future update.",
            14f,
            grey
        ).gravity = Gravity.CENTER

        content.addView(
            panelView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        addSpace(content, 20)

        addButton(content, "BACK TO HOME", green) {
            dashboardHome()
        }
    }

    // WALLET SCREEN

    private fun showWallet() {
        content.removeAllViews()

        val user = auth.currentUser

        if (user == null) {
            notify("Please login first")
            showLogin()
            return
        }

        addText(content, "My Wallet", 25f, white, true)
        addSpace(content, 8)

        addText(
            content,
            "Your wallet overview and withdrawal requests",
            13f,
            grey
        )

        addSpace(content, 18)

        val balanceCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(22), dp(18), dp(22))
            background = bg(panel, 20)
        }

        addText(
            balanceCard,
            "AVAILABLE BALANCE",
            13f,
            grey,
            true
        ).gravity = Gravity.CENTER

        addSpace(balanceCard, 8)

        val balanceText = addText(
            balanceCard,
            "Rs. ${String.format(Locale.US, "%.2f", walletBalance)}",
            29f,
            green,
            true
        )
        balanceText.gravity = Gravity.CENTER

        addSpace(balanceCard, 15)

        val earningsText = addText(
            balanceCard,
            "Total Earnings: Rs. ${String.format(Locale.US, "%.2f", totalEarnings)}",
            14f,
            white
        )
        earningsText.gravity = Gravity.CENTER

        content.addView(
            balanceCard,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(145)
            )
        )

        addSpace(content, 18)

        val pendingCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            background = bg(panel, 16)
        }

        addText(pendingCard, "PENDING WITHDRAWALS", 13f, blue, true)
        addSpace(pendingCard, 7)

        val pendingText = addText(
            pendingCard,
            pendingWithdrawals.toString(),
            25f,
            green,
            true
        )

        content.addView(
            pendingCard,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        addSpace(content, 20)

        addButton(content, "REQUEST WITHDRAWAL") {
            showWithdrawalForm()
        }

        addButton(content, "WITHDRAWAL HISTORY", Color.rgb(45, 65, 95)) {
            showWithdrawalHistory()
        }

        addSpace(content, 12)

        card(
            content,
            "Important Information",
            "Withdrawal requests are subject to verification and admin review. A submitted request does not mean payment has been approved.",
            green
        )

        addButton(content, "BACK TO HOME", green) {
            dashboardHome()
        }

        firestore.collection("wallets")
            .document(user.uid)
            .get()
            .addOnSuccessListener { document ->

                walletBalance =
                    (document.get("balance") as? Number)?.toDouble() ?: 0.0

                totalEarnings =
                    (document.get("totalEarnings") as? Number)?.toDouble() ?: 0.0

                balanceText.text =
                    "Rs. ${String.format(Locale.US, "%.2f", walletBalance)}"

                earningsText.text =
                    "Total Earnings: Rs. ${String.format(Locale.US, "%.2f", totalEarnings)}"
            }
            .addOnFailureListener {
                notify("Unable to load wallet information")
            }

        firestore.collection("withdrawals")
            .whereEqualTo("userId", user.uid)
            .get()
            .addOnSuccessListener { result ->

                pendingWithdrawals = result.documents.count {
                    it.getString("status") == "Pending"
                }

                pendingText.text = pendingWithdrawals.toString()
            }
            .addOnFailureListener {
                notify("Unable to load withdrawal summary")
            }
    }

    // WITHDRAWAL FORM

    private fun showWithdrawalForm() {
        content.removeAllViews()

        addText(content, "Request Withdrawal", 24f, white, true)
        addSpace(content, 10)

        addText(
            content,
            "Enter your payment details to submit a request.",
            13f,
            grey
        )

        addSpace(content, 18)

        addText(content, "Payment Method", 14f, blue, true)

        val methodSpinner = Spinner(this)

        val methods = arrayOf("Easypaisa", "JazzCash")

        methodSpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            methods
        )

        content.addView(
            methodSpinner,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(52)
            )
        )

        addSpace(content, 12)

        val accountName = input("Account holder name")
        accountName.inputType =
            InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_VARIATION_PERSON_NAME

        val accountNumber = input("Mobile / Account number")
        accountNumber.inputType = InputType.TYPE_CLASS_PHONE

        val amount = input("Withdrawal amount (PKR)")
        amount.inputType =
            InputType.TYPE_CLASS_NUMBER or
                InputType.TYPE_NUMBER_FLAG_DECIMAL

        content.addView(accountName)
        content.addView(accountNumber)
        content.addView(amount)

        addSpace(content, 12)

        addText(
            content,
            "Available Balance: Rs. ${String.format(Locale.US, "%.2f", walletBalance)}",
            15f,
            green,
            true
        )

        addSpace(content, 12)

        val submitButton = button("SUBMIT WITHDRAWAL REQUEST")
        val submitParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(54)
        )
        submitParams.setMargins(0, dp(7), 0, dp(7))
        content.addView(submitButton, submitParams)

        submitButton.setOnClickListener {

            val name = accountName.text.toString().trim()
            val number = accountNumber.text.toString().trim()
            val requestedAmount =
                amount.text.toString().trim().toDoubleOrNull()
            val method = methodSpinner.selectedItem.toString()

            if (name.isEmpty() || number.isEmpty() || requestedAmount == null) {
                notify("Please complete all fields correctly")
                return@setOnClickListener
            }

            if (number.length < 10) {
                notify("Please enter a valid account number")
                return@setOnClickListener
            }

            if (requestedAmount <= 0) {
                notify("Enter a valid withdrawal amount")
                return@setOnClickListener
            }

            if (walletBalance <= 0 || requestedAmount > walletBalance) {
                notify("Insufficient available balance")
                return@setOnClickListener
            }

            val currentUser = auth.currentUser

            if (currentUser == null) {
                notify("Please login again")
                return@setOnClickListener
            }

            submitButton.isEnabled = false
            submitButton.text = "SUBMITTING..."

            val request = hashMapOf(
                "userId" to currentUser.uid,
                "method" to method,
                "accountName" to name,
                "accountNumber" to number,
                "amount" to requestedAmount,
                "status" to "Pending",
                "createdAt" to FieldValue.serverTimestamp()
            )

            firestore.collection("withdrawals")
                .add(request)
                .addOnSuccessListener {
                    notify("Withdrawal request submitted successfully")
                    showWallet()
                }
                .addOnFailureListener { error ->
                    submitButton.isEnabled = true
                    submitButton.text = "SUBMIT WITHDRAWAL REQUEST"

                    notify(
                        error.localizedMessage
                            ?: "Withdrawal request failed"
                    )
                }
        }

        addButton(content, "BACK TO WALLET", green) {
            showWallet()
        }
    }

    // WITHDRAWAL HISTORY

    private fun showWithdrawalHistory() {
        content.removeAllViews()

        addText(content, "Withdrawal History", 24f, white, true)
        addSpace(content, 15)

        val user = auth.currentUser

        if (user == null) {
            notify("Please login first")
            showLogin()
            return
        }

        val loading = addText(
            content,
            "Loading withdrawal history...",
            14f,
            grey
        )

        firestore.collection("withdrawals")
            .whereEqualTo("userId", user.uid)
            .get()
            .addOnSuccessListener { result ->

                content.removeView(loading)

                if (result.isEmpty) {
                    addText(
                        content,
                        "No withdrawal requests found.",
                        14f,
                        grey
                    )
                } else {

                    val sorted = result.documents.sortedByDescending {
                        it.getTimestamp("createdAt")?.toDate()?.time ?: 0L
                    }

                    for (document in sorted) {

                        val method =
                            document.getString("method") ?: "Unknown"

                        val status =
                            document.getString("status") ?: "Pending"

                        val name =
                            document.getString("accountName") ?: "Member"

                        val number =
                            document.getString("accountNumber") ?: ""

                        val maskedNumber =
                            if (number.length >= 4) {
                                "••••${number.takeLast(4)}"
                            } else {
                                "••••"
                            }

                        val requestedAmount =
                            (document.get("amount") as? Number)?.toDouble() ?: 0.0

                        val timestamp =
                            document.getTimestamp("createdAt")

                        val dateText = timestamp?.let {
                            SimpleDateFormat(
                                "dd MMM yyyy, hh:mm a",
                                Locale.getDefault()
                            ).format(it.toDate())
                        } ?: "Date unavailable"

                        val historyCard = LinearLayout(this).apply {
                            orientation = LinearLayout.VERTICAL
                            setPadding(dp(16), dp(15), dp(16), dp(15))
                            background = bg(panel, 16)
                        }

                        addText(
                            historyCard,
                            "Rs. ${String.format(Locale.US, "%.2f", requestedAmount)}",
                            20f,
                            green,
                            true
                        )

                        addSpace(historyCard, 7)

                        addText(
                            historyCard,
                            "Method: $method",
                            13f,
                            white
                        )

                        addText(
                            historyCard,
                            "Account: $name",
                            13f,
                            grey
                        )

                        addText(
                            historyCard,
                            "Number: $maskedNumber",
                            13f,
                            grey
                        )

                        addText(
                            historyCard,
                            "Status: $status",
                            14f,
                            blue,
                            true
                        )

                        addText(
                            historyCard,
                            dateText,
                            12f,
                            grey
                        )

                        val params = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        )

                        params.setMargins(0, dp(6), 0, dp(6))

                        content.addView(historyCard, params)
                    }
                }
            }
            .addOnFailureListener { error ->
                loading.text =
                    error.localizedMessage ?: "Unable to load history"
            }

        addSpace(content, 15)

        addButton(content, "BACK TO WALLET", green) {
            showWallet()
        }
    }

    private fun showProfile() {
        content.removeAllViews()

        val user = auth.currentUser

        addText(content, "My Profile", 25f, white, true)
        addSpace(content, 20)

        val profileCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(20), dp(18), dp(20))
            background = bg(panel, 18)
        }

        addText(profileCard, "ACCOUNT INFORMATION", 13f, blue, true)
        addSpace(profileCard, 18)

        addText(profileCard, "Name", 12f, grey)
        addText(
            profileCard,
            user?.displayName ?: "Member",
            17f,
            white,
            true
        )

        addSpace(profileCard, 14)

        addText(profileCard, "Email Address", 12f, grey)
        addText(
            profileCard,
            user?.email ?: "Not available",
            15f,
            white
        )

        addSpace(profileCard, 14)

        addText(profileCard, "Account ID", 12f, grey)
        addText(
            profileCard,
            user?.uid ?: "Not available",
            11f,
            grey
        )

        content.addView(
            profileCard,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        addSpace(content, 20)

        addButton(content, "HELP & SUPPORT") {
            showHelpSupport()
        }

        addButton(content, "ABOUT APP") {
            showAbout()
        }

        addButton(content, "PRIVACY POLICY") {
            openWebPage(privacyUrl)
        }

        addButton(content, "TERMS & CONDITIONS") {
            openWebPage(termsUrl)
        }

        addButton(content, "LOG OUT", Color.rgb(180, 55, 65)) {
            auth.signOut()
            googleSignInClient.signOut()
                .addOnCompleteListener {
                    showLogin()
                }
        }
    }

    private fun showHelpSupport() {
        content.removeAllViews()

        addText(content, "Help & Support", 25f, blue, true)
        addSpace(content, 8)

        addText(
            content,
            "We are here to help you with Easy Earn PK.",
            14f,
            grey
        )

        addSpace(content, 20)

        card(
            content,
            "Contact Support",
            "Send your question or report an issue to our support email.",
            green
        )

        addText(content, "Support Email", 15f, white, true)
        addSpace(content, 5)
        addText(content, supportEmail, 14f, blue)

        addButton(content, "CONTACT SUPPORT") {
            openSupportEmail()
        }

        addSpace(content, 22)
        addText(content, "Frequently Asked Questions", 20f, white, true)
        addSpace(content, 10)

        card(
            content,
            "1. How do I create an account?",
            "Open the app, select Create Account, enter your name, email and password, then submit the form.",
            blue
        )

        card(
            content,
            "2. I cannot log in. What should I do?",
            "Check your email and password. If you forgot your password, use Forgot Password on the login screen.",
            green
        )

        card(
            content,
            "3. How can I reset my password?",
            "Use Forgot Password on the login screen or Reset Password in your Profile.",
            blue
        )

        card(
            content,
            "4. Where are the earning tasks?",
            "Tasks and offers are currently under development. They will appear here when they are ready.",
            green
        )

        card(
            content,
            "5. Why is my wallet balance zero?",
            "Wallet balance is displayed from your wallet record. Earnings are not automatically credited yet.",
            blue
        )

        card(
            content,
            "6. How do I withdraw?",
            "Open Wallet, select Request Withdrawal and submit your Easypaisa or JazzCash details. Requests need admin review.",
            green
        )

        card(
            content,
            "7. How can I report a problem?",
            "Tap Contact Support above to send an email describing your issue.",
            blue
        )

        addSpace(content, 15)

        addButton(content, "BACK TO PROFILE") {
            showProfile()
        }

        addButton(content, "BACK TO HOME", green) {
            dashboardHome()
        }

        addLegalLinks(content)
    }

    private fun showAbout() {
        content.removeAllViews()

        addText(content, "About Easy Earn PK", 24f, blue, true)
        addSpace(content, 15)

        card(
            content,
            "Easy Earn PK",
            "A platform designed to bring opportunities and useful features together.",
            green
        )

        card(
            content,
            "Developed by",
            "Kinetix Digital",
            blue
        )

        addButton(content, "HELP & SUPPORT") {
            showHelpSupport()
        }

        addButton(content, "PRIVACY POLICY") {
            openWebPage(privacyUrl)
        }

        addButton(content, "TERMS & CONDITIONS", green) {
            openWebPage(termsUrl)
        }

        addButton(content, "BACK TO PROFILE") {
            showProfile()
        }

        addLegalLinks(content)
    }
}
