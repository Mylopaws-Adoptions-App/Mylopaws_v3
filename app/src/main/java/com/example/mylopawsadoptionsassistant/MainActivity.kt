package com.mylopawsv3

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import io.elevenlabs.ClientTool
import io.elevenlabs.ClientToolResult
import io.elevenlabs.ConversationClient
import io.elevenlabs.ConversationConfig
import io.elevenlabs.ConversationSession
import io.elevenlabs.models.ConversationMode
import io.elevenlabs.models.ConversationStatus
import kotlinx.coroutines.launch
import com.bumptech.glide.Glide
import android.widget.ImageView
import com.auth0.android.Auth0
import com.auth0.android.authentication.AuthenticationException
import com.auth0.android.callback.Callback
import com.auth0.android.provider.WebAuthProvider
import com.auth0.android.result.Credentials
import android.content.Intent
import android.graphics.Color


class MainActivity : AppCompatActivity() {
    private lateinit var auth0: Auth0
    private lateinit var talkButton: Button
    private lateinit var statusText: TextView

    private var session: ConversationSession? = null
    private var isSessionActive = false

    private val ELEVEN_AGENT_ID = "agent_9501ka16zka0e8jsct7dqtvvmvkc"

    private val requestMicPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) startElevenLabsSession()
            else Toast.makeText(this, "Microphone permission required.", Toast.LENGTH_SHORT).show()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        // Initialize Auth0
        auth0 = Auth0.getInstance(
            "hNHJxqfiJO0h3XJUaxTAQyiN5FCG4FtP",
            "dev-goyhh11axb3e3l7w.us.auth0.com",
        )
        // 1. Load the hero image via Glide
        val heroImage = findViewById<ImageView>(R.id.heroImage)

        Glide.with(this)
            .load("https://wbstkukejdhsyohtuvht.supabase.co/storage/v1/object/public/Adoptions%20Assistant/mylopaws_hero.jpeg")  // <-- Replace with your remote image URL
            .centerCrop()
            .placeholder(R.drawable.ic_launcher_background) // temporary placeholder
            .into(heroImage)
        talkButton = findViewById(R.id.talkButton)
        statusText = findViewById(R.id.statusText)
        statusText.text = "Tap the mic to talk"
        // Bottom bar tabs
        val tabAssistant = findViewById<TextView>(R.id.tabAssistant)
        val tabTravel = findViewById<TextView>(R.id.tabTravel)
        val tabDermacare = findViewById<TextView>(R.id.tabDermacare)
        val tabHealthcare = findViewById<TextView>(R.id.tabHealthcare)

// Highlight current tab (Assistant)
        tabAssistant.setTextColor(Color.parseColor("#691a47"))
        tabTravel.setTextColor(Color.parseColor("#808080"))
        tabDermacare.setTextColor(Color.parseColor("#808080"))
        tabHealthcare.setTextColor(Color.parseColor("#808080"))

// Clicking Assistant does nothing (we’re already here)
        tabAssistant.setOnClickListener {
            // no-op or maybe scroll to top
        }

// Clicking Travel opens ProductsActivity
        tabTravel.setOnClickListener {
            startActivity(Intent(this, "ProductsActivity"::class.java))
        }

        tabDermacare.setOnClickListener {
            startActivity(Intent(this,cls="DermacareProductsActivity"::class.java))
        }

        tabHealthcare.setOnClickListener {
            startActivity(Intent(this, "HealthcareShopifyActivity"::class.java))
        }

        talkButton.setOnClickListener {
            if (!isSessionActive) checkMicPermission()
            else endElevenLabsSession()
        }
    }

    private fun login () {
        WebAuthProvider.login(auth0)
            .withScheme("https")
            .withScope("openid profile email offline_access")
            .start(this, object : Callback<Credentials, AuthenticationException> {
                override fun onSuccess(credentials: Credentials) {
                    // Save the credentials
                    // User is authenticated
                }

                override fun onFailure(exception: AuthenticationException) {
                    // Handle error cases
                }
            })
    }

    private fun checkMicPermission() {
        val permission = Manifest.permission.RECORD_AUDIO

        when {
            ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED ->
                startElevenLabsSession()

            shouldShowRequestPermissionRationale(permission) -> {
                Toast.makeText(
                    this,
                    "Please allow microphone access.",
                    Toast.LENGTH_LONG
                ).show()
                requestMicPermission.launch(permission)
            }

            else -> requestMicPermission.launch(permission)
        }
    }

    private fun startElevenLabsSession() {
        statusText.text = "Connecting..."
        isSessionActive = true

        val config = ConversationConfig(
            agentId = ELEVEN_AGENT_ID,
            userId = "mylopaws-user",

            onConnect = { conversationId ->
                runOnUiThread { statusText.text = "Connected! (Tap to stop)" }
            },

            onMessage = { source, messageJson ->
                Log.d("ElevenLabs", "Message from $source: $messageJson")
            },

            onModeChange = { mode ->
                runOnUiThread {
                    statusText.text = when (mode) {
                        ConversationMode.SPEAKING -> "Mylopaws is speaking..."
                        ConversationMode.LISTENING -> "Listening..."
                        else -> "Connected"
                    }
                }
            },

            onStatusChange = { status ->
                Log.d("ElevenLabs", "Status: $status")
                if (status == ConversationStatus.DISCONNECTED) {
                    runOnUiThread {
                        statusText.text = "Disconnected. Tap to start."
                        isSessionActive = false
                    }
                }
            },

            onCanSendFeedbackChange = { canSend ->
                Log.d("ElevenLabs", "Can Send Feedback: $canSend")
            },

            onUnhandledClientToolCall = { call ->
                Log.w("ElevenLabs", "Unhandled Tool Call: $call")
            },

            onVadScore = { score ->
                Log.d("ElevenLabs", "VAD Score: $score")
            },

            clientTools = mapOf(
                "logMessage" to object : ClientTool {
                    override suspend fun execute(parameters: Map<String, Any>): ClientToolResult {
                        val msg = parameters["message"] as? String
                        Log.d("Tool", "logMessage: $msg")
                        return ClientToolResult.success("Logged!")
                    }
                }
            )
        )

        // startSession() is suspend → must be inside coroutine
        lifecycleScope.launch {
            session = ConversationClient.startSession(config, this@MainActivity)
        }
    }

    private fun endElevenLabsSession() {
        statusText.text = "Stopping..."

        lifecycleScope.launch {
            session?.endSession()
            session = null
            isSessionActive = false
            runOnUiThread { statusText.text = "Tap the mic to talk" }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        lifecycleScope.launch { session?.endSession() }
    }

    private fun logout() {
        WebAuthProvider.logout(auth0)
            .withScheme("https")
            .start(this, object : Callback<Void?, AuthenticationException> {
                override fun onSuccess(result: Void?) {
                    // Clear saved credentials
                    // User is logged out
                }

                override fun onFailure(exception: AuthenticationException) {
                    // Handle error
                }
            })
    }
}
