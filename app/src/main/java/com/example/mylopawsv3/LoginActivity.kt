package com.mylopawsv3

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import com.auth0.android.Auth0
import com.auth0.android.authentication.AuthenticationException
import com.auth0.android.callback.Callback
import com.auth0.android.provider.WebAuthProvider
import com.auth0.android.result.Credentials
import com.bumptech.glide.Glide
import android.widget.Toast
import com.auth0.android.jwt.JWT

class LoginActivity : AppCompatActivity() {

    private lateinit var auth0: Auth0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        // 1) Load Supabase background image (you already added Glide + URL)
        val backgroundImage: ImageView = findViewById(R.id.loginBackground)
        val supabaseImageUrl =
            "https://wbstkukejdhsyohtuvht.supabase.co/storage/v1/object/public/Adoptions%20Assistant/Adoptions%20Assistant%20Images.png"
        Glide.with(this)
            .load(supabaseImageUrl)
            .centerCrop()
            .into(backgroundImage)

        // 2) Init Auth0 with values from strings.xml
        auth0 = Auth0.getInstance(
            "hNHJxqfiJO0h3XJUaxTAQyiN5FCG4FtP",
            "dev-goyhh11axb3e3l7w.us.auth0.com",
        )

        // 3) Find views
        val getStartedButton: Button = findViewById(R.id.getStartedButton)
        val privacyPolicyLink: TextView = findViewById(R.id.privacyPolicyLink)
        val termsLink: TextView = findViewById(R.id.termsLink)
        val contactLink: TextView = findViewById(R.id.contactLink)

        // 4) Wire "Get Started" to start OAuth login
        getStartedButton.setOnClickListener {
            loginwithauth()
        }

        // 5) Wire footer links to open your webpages
        privacyPolicyLink.setOnClickListener {
            openUrl("https://mylopaws.com/privacy-policy/")
        }
        termsLink.setOnClickListener {
            openUrl("https://mylopaws.com/ctc-cancellation-refund-policy/")
        }
        contactLink.setOnClickListener {
            openUrl("https://wa.me/919887445671")
        }
    }

    private fun loginwithauth() {
        WebAuthProvider.login(auth0)
            .withScheme(getString(R.string.com_auth0_scheme)) // "mylopaws"
            .withScope("openid profile email")
            .start(this, object : Callback<Credentials, AuthenticationException> {
                override fun onSuccess(credentials: Credentials) {
                        val idToken = credentials.idToken

                        var name: String? = null
                        var email: String? = null
                        var phone: String? = null

                        if (!idToken.isNullOrEmpty()) {
                            val jwt = JWT(idToken)
                            name = jwt.getClaim("name").asString()
                            email = jwt.getClaim("email").asString()
                            phone = jwt.getClaim("phone_number").asString()
                        }

                        // Save in SharedPreferences
                        val prefs = getSharedPreferences("mylopaws_prefs", MODE_PRIVATE)
                        prefs.edit()
                            .putString("user_name", name ?: "")
                            .putString("user_email", email ?: "")
                            .putString("user_phone", phone ?: "")
                            .apply()
                    // User authenticated → go to main assistant screen
                    Toast.makeText(
                        this@LoginActivity,
                        "Login success! 🎉",
                        Toast.LENGTH_SHORT
                    ).show()

                    // 🔹 Go to the voice assistant screen
                    goToMain()
                }

                override fun onFailure(error: AuthenticationException) {
                    Toast.makeText(
                        this@LoginActivity,
                        "Login failed: ${error.message ?: "Unknown error"}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            })
    }
    private fun goToMain() {
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
        // Finish login screen so back button doesn't return here
        finish()
    }

    private fun openUrl(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        startActivity(intent)
    }
}