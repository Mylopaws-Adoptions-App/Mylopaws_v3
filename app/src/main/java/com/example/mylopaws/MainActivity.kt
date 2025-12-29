package com.mylopaws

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
import android.net.Uri
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import android.app.AlertDialog
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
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
    private lateinit var speakButton: Button
    private lateinit var terminateButton: Button
    private lateinit var uploadPrescriptionButton: Button
    private lateinit var statusText: TextView

    private var session: ConversationSession? = null
    private var isSessionActive = false
    private var prescriptionText: String? = null
    private var currentPhotoUri: Uri? = null

    private val ELEVEN_AGENT_ID = "agent_9501ka16zka0e8jsct7dqtvvmvkc"

    private val requestMicPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) startElevenLabsSession()
            else Toast.makeText(this, "Microphone permission required.", Toast.LENGTH_SHORT).show()
        }

    private val requestCameraPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) openCamera()
            else Toast.makeText(this, "Camera permission required.", Toast.LENGTH_SHORT).show()
        }

    private val takePicture =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
            if (success && currentPhotoUri != null) {
                processImageForOCR(currentPhotoUri!!)
            }
        }

    private val pickImage =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            uri?.let { processImageForOCR(it) }
        }

    private val pickDocument =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let { processPDFForOCR(it) }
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
            .load("https://wbstkukejdhsyohtuvht.supabase.co/storage/v1/object/public/Adoptions%20Assistant/mylopaws_hero.jpeg")
            .centerCrop()
            .placeholder(R.drawable.ic_launcher_background)
            .into(heroImage)

        speakButton = findViewById(R.id.speakButton)
        terminateButton = findViewById(R.id.terminateButton)
        uploadPrescriptionButton = findViewById(R.id.uploadPrescriptionButton)
        statusText = findViewById(R.id.statusText)
        statusText.text = "Tap 'Speak' to start a conversation"

        // Bottom bar tabs
        val tabAssistant = findViewById<android.view.View>(R.id.tabAssistant)
        val tabTravel = findViewById<android.view.View>(R.id.tabTravel)
        val tabDermacare = findViewById<android.view.View>(R.id.tabDermacare)
        val tabOrders = findViewById<android.view.View>(R.id.tabOrders)

        val tabAssistantLabel = findViewById<TextView>(R.id.tabAssistantLabel)
        val tabTravelLabel = findViewById<TextView>(R.id.tabTravelLabel)
        val tabDermacareLabel = findViewById<TextView>(R.id.tabDermacareLabel)
        val tabOrdersLabel = findViewById<TextView>(R.id.tabOrdersLabel)

        val tabAssistantIcon = findViewById<TextView>(R.id.tabAssistantIcon)
        val tabTravelIcon = findViewById<TextView>(R.id.tabTravelIcon)
        val tabDermacareIcon = findViewById<TextView>(R.id.tabDermacareIcon)
        val tabOrdersIcon = findViewById<TextView>(R.id.tabOrdersIcon)

        // Highlight current tab (Assistant)
        tabAssistantLabel.setTextColor(Color.parseColor("#691a47"))
        tabAssistantLabel.textSize = 12f
        tabAssistantIcon.setBackgroundResource(R.drawable.tab_icon_bg_active)

        tabTravelLabel.setTextColor(Color.parseColor("#808080"))
        tabDermacareLabel.setTextColor(Color.parseColor("#808080"))
        tabOrdersLabel.setTextColor(Color.parseColor("#808080"))

        // Tab click listeners
        tabAssistant.setOnClickListener {
            // Already on this tab
        }

        tabTravel.setOnClickListener {
            startActivity(Intent(this, ProductsActivity::class.java))
        }

        tabDermacare.setOnClickListener {
            startActivity(Intent(this, DermacareProductsActivity::class.java))
        }

        tabOrders.setOnClickListener {
            startActivity(Intent(this, OrdersActivity::class.java))
        }

        // Voice AI button listeners
        speakButton.setOnClickListener {
            checkMicPermission()
        }

        terminateButton.setOnClickListener {
            endElevenLabsSession()
        }

        // Prescription upload button listener
        uploadPrescriptionButton.setOnClickListener {
            showPrescriptionUploadOptions()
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
        speakButton.isEnabled = false
        terminateButton.isEnabled = true

        val config = ConversationConfig(
            agentId = ELEVEN_AGENT_ID,
            userId = "mylopaws-user",

            onConnect = { conversationId ->
                runOnUiThread { statusText.text = "Connected! Speak now..." }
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
                        statusText.text = "Disconnected. Tap 'Speak' to start."
                        isSessionActive = false
                        speakButton.isEnabled = true
                        terminateButton.isEnabled = false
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
                },
                "getPrescription" to object : ClientTool {
                    override suspend fun execute(parameters: Map<String, Any>): ClientToolResult {
                        return if (!prescriptionText.isNullOrBlank()) {
                            Log.d("Tool", "Providing prescription text to AI: $prescriptionText")
                            ClientToolResult.success(prescriptionText!!)
                        } else {
                            ClientToolResult.success("No prescription has been uploaded yet. Please ask the user to upload a veterinary prescription using the upload button.")
                        }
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
        terminateButton.isEnabled = false

        lifecycleScope.launch {
            session?.endSession()
            session = null
            isSessionActive = false
            runOnUiThread {
                statusText.text = "Session terminated. Tap 'Speak' to start again."
                speakButton.isEnabled = true
                terminateButton.isEnabled = false
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        lifecycleScope.launch { session?.endSession() }
    }

    // Prescription Upload Methods

    private fun showPrescriptionUploadOptions() {
        val options = arrayOf("Take Photo", "Choose from Gallery", "Select PDF")
        AlertDialog.Builder(this)
            .setTitle("Upload Veterinary Prescription")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> checkCameraPermission()
                    1 -> pickImage.launch("image/*")
                    2 -> pickDocument.launch(arrayOf("application/pdf"))
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun checkCameraPermission() {
        when {
            ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED -> openCamera()
            else -> requestCameraPermission.launch(Manifest.permission.CAMERA)
        }
    }

    private fun openCamera() {
        val photoFile = File.createTempFile("prescription_", ".jpg", cacheDir)
        currentPhotoUri = FileProvider.getUriForFile(
            this,
            "${applicationContext.packageName}.fileprovider",
            photoFile
        )
        takePicture.launch(currentPhotoUri)
    }

    private fun processImageForOCR(uri: Uri) {
        try {
            val image = InputImage.fromFilePath(this, uri)
            performOCR(image)
        } catch (e: Exception) {
            Log.e("MainActivity", "Error processing image", e)
            Toast.makeText(this, "Error reading image: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun processPDFForOCR(uri: Uri) {
        try {
            contentResolver.openFileDescriptor(uri, "r")?.use { parcelFileDescriptor ->
                PdfRenderer(parcelFileDescriptor).use { pdfRenderer ->
                    if (pdfRenderer.pageCount > 0) {
                        // Process first page only for now
                        pdfRenderer.openPage(0).use { page ->
                            val bitmap = Bitmap.createBitmap(
                                page.width,
                                page.height,
                                Bitmap.Config.ARGB_8888
                            )
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                            val image = InputImage.fromBitmap(bitmap, 0)
                            performOCR(image)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("MainActivity", "Error processing PDF", e)
            Toast.makeText(this, "Error reading PDF: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun performOCR(image: InputImage) {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

        recognizer.process(image)
            .addOnSuccessListener { visionText ->
                prescriptionText = visionText.text

                if (prescriptionText.isNullOrBlank()) {
                    Toast.makeText(this, "No text found in prescription", Toast.LENGTH_SHORT).show()
                } else {
                    Log.d("MainActivity", "OCR extracted text: $prescriptionText")
                    Toast.makeText(
                        this,
                        "Prescription uploaded! Text will be shared with AI consultant.",
                        Toast.LENGTH_LONG
                    ).show()

                    // Update button text to indicate prescription is uploaded
                    uploadPrescriptionButton.text = "✓ Prescription Uploaded"
                    uploadPrescriptionButton.alpha = 0.8f
                }
            }
            .addOnFailureListener { e ->
                Log.e("MainActivity", "OCR failed", e)
                Toast.makeText(this, "Failed to read prescription: ${e.message}", Toast.LENGTH_SHORT).show()
            }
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
