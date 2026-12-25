package com.easyearnpk.app

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.*
import android.text.InputType
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest

class MainActivity : Activity() {

    private lateinit var auth: FirebaseAuth
    private val navy = Color.rgb(8, 15, 38)
    private val blue = Color.rgb(0, 170, 255)
    private val green = Color.rgb(0, 230, 150)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        auth = FirebaseAuth.getInstance()

        if (auth.currentUser != null) {
            showDashboard()
        } else {
            showLogin()
        }
    }

    private fun baseLayout(): LinearLayout {
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.gravity = Gravity.CENTER
        layout.setPadding(26, 30, 26, 30)
        layout.setBackgroundColor(navy)
        return layout
    }

    private fun heading(parent: LinearLayout, title: String, subtitle: String) {
        val titleView = TextView(this)
        titleView.text = title
        titleView.textSize = 30f
        titleView.setTextColor(Color.WHITE)
        titleView.typeface = Typeface.DEFAULT_BOLD
        titleView.gravity = Gravity.CENTER
        parent.addView(titleView)

        val sub = TextView(this)
        sub.text = subtitle
        sub.textSize = 14f
        sub.setTextColor(Color.LTGRAY)
        sub.gravity = Gravity.CENTER
        sub.setPadding(0, 8, 0, 28)
        parent.addView(sub)
    }

    private fun field(hintText: String, password: Boolean = false): EditText {
        val edit = EditText(this)
        edit.hint = hintText
        edit.setHintTextColor(Color.LTGRAY)
        edit.setTextColor(Color.WHITE)
        edit.textSize = 16f
        edit.setSingleLine(true)
        edit.setPadding(18, 12, 18, 12)
        edit.setBackgroundColor(Color.rgb(25, 38, 70))

        if (password) {
            edit.inputType =
                InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_VARIATION_PASSWORD
        } else {
            edit.inputType = InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        }

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 58
        )
        params.setMargins(0, 8, 0, 8)
        edit.layoutParams = params
        return edit
    }

    private fun actionButton(text: String, color: Int): TextView {
        val button = TextView(this)
        button.text = text
        button.textSize = 16f
        button.typeface = Typeface.DEFAULT_BOLD
        button.setTextColor(Color.WHITE)
        button.gravity = Gravity.CENTER
        button.setPadding(16, 15, 16, 15)
        button.setBackgroundColor(color)

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 55
        )
        params.setMargins(0, 10, 0, 10)
        button.layoutParams = params
        return button
    }

    private fun message(text: String) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show()
    }

    private fun showLogin() {
        val page = baseLayout()
        heading(page, "Easy Earn PK", "Welcome back! Login to continue.")

        val email = field("Email address")
        val password = field("Password", true)

        page.addView(email)
        page.addView(password)

        val login = actionButton("LOGIN", blue)
        page.addView(login)

        val signup = actionButton("CREATE ACCOUNT", green)
        page.addView(signup)

        val forgot = TextView(this)
        forgot.text = "Forgot Password?"
        forgot.textSize = 15f
        forgot.setTextColor(blue)
        forgot.gravity = Gravity.CENTER
        forgot.setPadding(15, 18, 15, 18)
        page.addView(forgot)

        login.setOnClickListener {
            val e = email.text.toString().trim()
            val p = password.text.toString()

            if (e.isEmpty() || p.isEmpty()) {
                message("Please enter email and password")
                return@setOnClickListener
            }

            login.isEnabled = false
            auth.signInWithEmailAndPassword(e, p)
                .addOnCompleteListener { task ->
                    login.isEnabled = true
                    if (task.isSuccessful) {
                        showDashboard()
                    } else {
                        message(task.exception?.localizedMessage ?: "Login failed")
                    }
                }
        }

        signup.setOnClickListener { showSignup() }
        forgot.setOnClickListener { showForgotPassword() }

        setContentView(page)
    }

    private fun showSignup() {
        val page = baseLayout()
        heading(page, "Create Account", "Join Easy Earn PK today")

        val name = field("Full name")
        name.inputType = InputType.TYPE_CLASS_TEXT or
            InputType.TYPE_TEXT_VARIATION_PERSON_NAME

        val email = field("Email address")
        val password = field("Password (minimum 6 characters)", true)

        page.addView(name)
        page.addView(email)
        page.addView(password)

        val create = actionButton("SIGN UP", blue)
        page.addView(create)

        val back = actionButton("BACK TO LOGIN", green)
        page.addView(back)

        create.setOnClickListener {
            val n = name.text.toString().trim()
            val e = email.text.toString().trim()
            val p = password.text.toString()

            if (n.isEmpty() || e.isEmpty() || p.isEmpty()) {
                message("Please fill all fields")
                return@setOnClickListener
            }

            if (p.length < 6) {
                message("Password must be at least 6 characters")
                return@setOnClickListener
            }

            create.isEnabled = false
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
                        create.isEnabled = true
                        message(task.exception?.localizedMessage ?: "Signup failed")
                    }
                }
        }

        back.setOnClickListener { showLogin() }
        setContentView(page)
    }

    private fun showForgotPassword() {
        val page = baseLayout()
        heading(page, "Reset Password", "Enter your registered email")

        val email = field("Email address")
        page.addView(email)

        val send = actionButton("SEND RESET EMAIL", blue)
        page.addView(send)

        val back = actionButton("BACK TO LOGIN", green)
        page.addView(back)

        send.setOnClickListener {
            val e = email.text.toString().trim()

            if (e.isEmpty()) {
                message("Please enter your email")
                return@setOnClickListener
            }

            auth.sendPasswordResetEmail(e)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        message("Password reset email sent")
                        showLogin()
                    } else {
                        message(task.exception?.localizedMessage ?: "Could not send email")
                    }
                }
        }

        back.setOnClickListener { showLogin() }
        setContentView(page)
    }

    private fun showDashboard() {
        val page = baseLayout()
        heading(page, "Easy Earn PK", "Your earning journey starts here")

        val welcome = TextView(this)
        welcome.text = "Welcome, ${auth.currentUser?.displayName ?: "Member"}"
        welcome.textSize = 20f
        welcome.typeface = Typeface.DEFAULT_BOLD
        welcome.setTextColor(Color.WHITE)
        welcome.gravity = Gravity.CENTER
        page.addView(welcome)

        val balance = TextView(this)
        balance.text = "WALLET BALANCE\nRs. 0.00"
        balance.textSize = 23f
        balance.typeface = Typeface.DEFAULT_BOLD
        balance.setTextColor(green)
        balance.gravity = Gravity.CENTER
        balance.setPadding(20, 35, 20, 35)
        page.addView(balance)

        val info = TextView(this)
        info.text = "Dashboard\n\nTasks  •  Offers  •  Referrals\n\nComing Soon"
        info.textSize = 17f
        info.setTextColor(Color.WHITE)
        info.gravity = Gravity.CENTER
        page.addView(info)

        val logout = actionButton("LOG OUT", blue)
        page.addView(logout)

        logout.setOnClickListener {
            auth.signOut()
            showLogin()
        }

        setContentView(page)
    }
}
