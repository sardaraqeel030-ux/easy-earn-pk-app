package com.easyearnpk.app
import android.app.Activity
import android.app.AlertDialog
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

    private fun formatPkr(amount: Double): String =
        "PKR " + String.format("%.2f", amount)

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
                    val updates = mutableMapOf<String, Any>(
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (!document.contains("balance")) {
                        updates["balance"] = 0.0
                    }
                    ref.update(updates)
                        .addOnSuccessListener { onSuccess() }
                        .addOnFailureListener {
                            notify(it.localizedMessage ?: "Profile update failed")
                        }
                } else {
                    val profile = hashMapOf(
                        "name" to name,
                        "email" to email,
                        "balance" to 0.0,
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
        addSpace(parent,
