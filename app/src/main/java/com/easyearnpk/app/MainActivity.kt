package com.easyearnpk.app
import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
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

class MainActivity : Activity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var googleSignInClient: GoogleSignInClient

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

    private fun dp(v: Int): Int =
        (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        auth = FirebaseAuth.getInstance()

        // Google Sign-In setup
        val gso = GoogleSignInOptions.Builder(
            GoogleSignInOptions.DEFAULT_SIGN_IN
        )
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()

        googleSignInClient = GoogleSignIn.getClient(this, gso)

        if (auth.currentUser != null) {
            showDashboard()
        } else {
            showLogin()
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
                            notify("Google Sign-In successful!")
                            showDashboard()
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
                        showDashboard()
                    } else {
                        notify(
                            task.exception?.localizedMessage ?: "Login failed"
                        )
                    }
                }
        }

        // Google Sign-In button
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
                            ?.addOnCompleteListener {
                                showDashboard()
                            } ?: showDashboard()
                    } else {
                        notify(
                            task.exception?.localizedMessage ?: "Signup failed"
                        )
                    }
                }
        }

        // Google Sign-In option on signup screen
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
        navItem(nav, "Wallet") { comingSoon("Wallet") }
        navItem(nav, "Profile") { showProfile() }

        dashboardHome()
    }

    private fun navItem(
        parent: LinearLayout,
        label: String,
        action: () -> Unit
    ) {
        val item = TextView(this).apply {
            text = label
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
            gravity = Gravity.CENTER
            setPadding(dp(5), dp(8), dp(5), dp(8))
        }

        parent.addView(
            item,
            LinearLayout.LayoutParams(0, dp(45), 1f)
        )

        item.setOnClickListener { action() }
    }

    private fun card(
        parent: LinearLayout,
        title: String,
        subtitle: String,
        color: Int = blue,
        action: (() -> Unit)? = null
    ) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(17), dp(16), dp(17), dp(16))
            background = bg(panel, 17)
        }

        val t = text(title, 18f, color, true)
        box.addView(t)

        val s = text(subtitle, 13f, grey)
        s.setPadding(0, dp(7), 0, 0)
        box.addView(s)

        val p = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        p.setMargins(0, dp(7), 0, dp(7))
        parent.addView(box, p)

        if (action != null) {
            box.setOnClickListener { action() }
        }
    }

    private fun dashboardHome() {
        content.removeAllViews()

        val name = auth.currentUser?.displayName ?: "Member"

        addText(content, "EASY EARN PK", 23f, blue, true)
        addSpace(content, 5)
        addText(content, "Welcome back, $name", 17f, white, true)
        addSpace(content, 20)

        val wallet = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(22), dp(20), dp(22))
            background = bg(Color.rgb(12, 47, 79), 20)
        }

        wallet.addView(text("TOTAL WALLET BALANCE", 13f, grey, true))
        addSpace(wallet, 12)
        wallet.addView(text("Rs. 0.00", 31f, green, true))
        addSpace(wallet, 8)
        wallet.addView(text("Your balance will appear here.", 12f, grey))

        val wp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        wp.setMargins(0, 0, 0, dp(16))
        content.addView(wallet, wp)

        addText(content, "Quick Access", 20f, white, true)
        addSpace(content, 8)

        card(content, "Tasks", "Explore available earning tasks", blue) {
            comingSoon("Tasks")
        }

        card(content, "Offers", "Discover opportunities and offers", green) {
            comingSoon("Offers")
        }

        card(content, "Referrals", "Invite friends — coming soon", blue) {
            comingSoon("Referrals")
        }

        card(content, "Wallet", "Your wallet and transactions", green) {
            comingSoon("Wallet")
        }

        card(content, "Help & Support", "Get help with your account", blue) {
            showHelpSupport()
        }

        addSpace(content, 12)
        addText(content, "Account Status", 18f, white, true)
        addSpace(content, 5)
        addText(content, "Your account is connected.", 13f, grey)

        addLegalLinks(content)
    }

    private fun comingSoon(section: String) {
        content.removeAllViews()

        addText(content, section, 25f, blue, true)
        addSpace(content, 15)

        card(
            content,
            "$section Coming Soon",
            "This section will be available in a future update.",
            green
        )

        addSpace(content, 12)

        addButton(content, "BACK TO DASHBOARD") {
            dashboardHome()
        }

        addLegalLinks(content)
    }

    private fun showProfile() {
        content.removeAllViews()

        addText(content, "My Profile", 25f, blue, true)
        addSpace(content, 18)

        card(
            content,
            auth.currentUser?.displayName ?: "Member",
            auth.currentUser?.email ?: "No email",
            green
        )

        addSpace(content, 15)

        card(
            content,
            "Settings",
            "Account settings and preferences",
            blue
        )

        addButton(content, "HELP & SUPPORT", blue) {
            showHelpSupport()
        }

        addButton(content, "RESET PASSWORD") {
            val email = auth.currentUser?.email

            if (email == null) {
                notify("Email address not found")
            } else {
                auth.sendPasswordResetEmail(email)
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            notify("Password reset email sent")
                        } else {
                            notify("Could not send reset email")
                        }
                    }
            }
        }

        addButton(content, "ABOUT APP", green) {
            showAbout()
        }

        addButton(content, "LOG OUT") {
            googleSignInClient.signOut().addOnCompleteListener {
                auth.signOut()
                showLogin()
            }
        }

        addLegalLinks(content)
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
            "The wallet and reward features are not active yet. No earnings are being credited at this stage.",
            blue
        )

        card(
            content,
            "6. How can I report a problem?",
            "Tap Contact Support above to send an email describing your issue.",
            green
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
