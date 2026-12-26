package com.easyearnpk.app
import android.app.Activity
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
                        "earning" to 0.0,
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
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            setStroke(dp(1), Color.rgb(37, 75, 115))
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
            val subject = Uri.encode("Easy Earn PK Support")
            val body = Uri.encode(
                "Hello Easy Earn PK Support Team,\n\nPlease help me with this issue:\n\n"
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
            setBackgroundColor(navy)
        }
        val scroll = ScrollView(this)
        scroll.addView(page)
        setContentView(scroll)
        return page
    }

    private fun brand(parent: LinearLayout, subtitle: String) {
        val logo = text("EASY EARN PK", 27f, blue, true).apply {
            gravity = Gravity.CENTER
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
        brand(page, "Create your Easy Earn PK account")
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
        val item = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
        }
        item.addView(NavIconView(label), LinearLayout.LayoutParams(dp(24), dp(24)))
        val title = text(label, 12f, white, true)
        item.addView(title)
        val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
        parent.addView(item, params)
        item.setOnClickListener { action() }
    }

    private fun dashboardHome() {
        content.removeAllViews()
        val user = auth.currentUser
        val name = user?.displayName ?: user?.email?.substringBefore("@") ?: "Member"
        addText(content, "Welcome, $name", 24f, white, true)
        addSpace(content, 8)
        addText(content, "Easy Earn PK Dashboard", 14f, grey)
        addSpace(content, 16)
        if (isAdmin()) {
            addButton(content, "ADMIN: EDIT USER EARNING", green) { showAdminPanel() }
        }
    }

    private fun comingSoon(section: String) {
        content.removeAllViews()
        addText(content, section, 24f, white, true)
        addSpace(content, 10)
        addText(content, "Coming soon", 15f, grey)
    }

    private fun showWallet() {
        content.removeAllViews()
        addText(content, "Wallet", 24f, white, true)
        addSpace(content, 12)
        val balanceView = addText(content, "Current Earning: PKR 0.00", 18f, green, true)
        val uid = auth.currentUser?.uid ?: return
        firestore.collection("users").document(uid).get()
            .addOnSuccessListener { doc ->
                val earning = doc.getDouble("earning") ?: 0.0
                balanceView.text = "Current Earning: PKR $earning"
            }
    }

    private fun showProfile() {
        content.removeAllViews()
        val user = auth.currentUser
        addText(content, "Profile", 24f, white, true)
        addSpace(content, 10)
        addText(content, "Name: ${user?.displayName ?: "Member"}", 15f, white)
        addText(content, "Email: ${user?.email ?: ""}", 15f, grey)
        addSpace(content, 14)

        if (isAdmin()) {
            addButton(content, "ADMIN: EDIT USER EARNING", green) { showAdminPanel() }
        }

        addButton(content, "SUPPORT", blue) { openSupportEmail() }
        addButton(content, "SIGN OUT", Color.rgb(160, 45, 55)) {
            auth.signOut()
            googleSignInClient.signOut()
            showLogin()
        }
        addLegalLinks(content)
    }

    private fun showAdminPanel() {
        content.removeAllViews()
        if (!isAdmin()) {
            addText(content, "Access denied", 20f, Color.RED, true)
            return
        }

        addText(content, "Admin Earning Control", 24f, green, true)
        addSpace(content, 10)
        addText(content, "Search user by UID or Email to edit earning", 14f, grey)
        addSpace(content, 8)

        val targetInput = input("User UID or Email address").apply {
            inputType = InputType.TYPE_CLASS_TEXT
        }
        content.addView(targetInput)

        val infoView = addText(content, "No user loaded", 14f, grey)
        addSpace(content, 6)

        val earningInput = input("New earning amount (e.g. 1500)").apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        content.addView(earningInput)

        var loadedDocId: String? = null

        addButton(content, "LOAD USER", blue) {
            val query = targetInput.text.toString().trim()
            if (query.isBlank()) {
                notify("Enter User UID or Email")
                return@addButton
            }

            if (query.contains("@")) {
                firestore.collection("users")
                    .whereEqualTo("email", query)
                    .limit(1)
                    .get()
                    .addOnSuccessListener { snap ->
                        val doc = snap.documents.firstOrNull()
                        if (doc == null) {
                            loadedDocId = null
                            infoView.text = "User not found"
                            notify("User not found")
                        } else {
                            loadedDocId = doc.id
                            val currentEarning = doc.getDouble("earning") ?: 0.0
                            earningInput.setText(currentEarning.toString())
                            infoView.text =
                                "Loaded: ${doc.getString("email") ?: doc.id} | Earning: $currentEarning"
                        }
                    }
                    .addOnFailureListener {
                        notify(it.localizedMessage ?: "Failed to load user")
                    }
            } else {
                firestore.collection("users").document(query).get()
                    .addOnSuccessListener { doc ->
                        if (!doc.exists()) {
                            loadedDocId = null
                            infoView.text = "User not found"
                            notify("User not found")
                        } else {
                            loadedDocId = doc.id
                            val currentEarning = doc.getDouble("earning") ?: 0.0
                            earningInput.setText(currentEarning.toString())
                            infoView.text =
                                "Loaded: ${doc.getString("email") ?: doc.id} | Earning: $currentEarning"
                        }
                    }
                    .addOnFailureListener {
                        notify(it.localizedMessage ?: "Failed to load user")
                    }
            }
        }

        addButton(content, "SAVE EARNING", green) {
            val docId = loadedDocId ?: targetInput.text.toString().trim()
            val newEarning = earningInput.text.toString().trim().toDoubleOrNull()
            if (docId.isBlank() || docId.contains("@")) {
                notify("Load a valid user first")
                return@addButton
            }
            if (newEarning == null || newEarning < 0.0) {
                notify("Enter a valid earning amount")
                return@addButton
            }

            firestore.collection("users").document(docId)
                .update(
                    mapOf(
                        "earning" to newEarning,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .addOnSuccessListener {
                    infoView.text = "Updated UID: $docId | Earning: $newEarning"
                    notify("User earning updated")
                }
                .addOnFailureListener {
                    notify(it.localizedMessage ?: "Failed to update earning")
                }
        }
    }
}
