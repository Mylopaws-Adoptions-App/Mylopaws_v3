package com.mylopaws

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.widget.Autocomplete
import com.google.android.libraries.places.widget.AutocompleteActivity
import com.google.android.libraries.places.widget.model.AutocompleteActivityMode
import java.util.Calendar
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Response
import org.json.JSONObject
import java.io.IOException

class ProductsActivity : AppCompatActivity() {

    private lateinit var headerImage: ImageView
    private lateinit var customerNameText: TextView
    private lateinit var customerEmailText: TextView
    private lateinit var customerPhoneText: TextView

    private lateinit var nameEditText: EditText
    private lateinit var phoneEditText: EditText
    private lateinit var fromLocationEditText: EditText
    private lateinit var toLocationEditText: EditText
    private lateinit var breedEditText: EditText
    private lateinit var switchAggressive: Switch
    private lateinit var switchRescue: Switch
    private lateinit var switchCritical: Switch
    private lateinit var dateTextView: TextView
    private lateinit var timeTextView: TextView

    private lateinit var enquireBar: LinearLayout
    private lateinit var enquireButton: TextView

    private lateinit var tabAssistant: TextView
    private lateinit var tabTravel: TextView
    private lateinit var tabDermacare: TextView

    private var fromPlace: Place? = null
    private var toPlace: Place? = null

    companion object {
        private const val GOOGLE_MAPS_API_KEY = "AIzaSyAda7BgwK1m2Iegg4HdakQZsCj-zGURwrk"
        private const val AUTOCOMPLETE_REQUEST_FROM = 1001
        private const val AUTOCOMPLETE_REQUEST_TO = 1002
        private const val SUPABASE_URL = "https://wbstkukejdhsyohtuvht.supabase.co"
        private const val SUPABASE_ANON_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Indic3RrdWtlamRoc3lvaHR1dmh0Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3NjMyODgyMjEsImV4cCI6MjA3ODg2NDIyMX0.Gercr6z7Q7-d9VkSWv-7jjEAZ4IWDUHpF0W9D0TJGZo"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_products)

        // Init Places
        if (!Places.isInitialized()) {
            Places.initialize(applicationContext, GOOGLE_MAPS_API_KEY)
        }

        // Header + user overlay
        headerImage = findViewById(R.id.headerImage)
        customerNameText = findViewById(R.id.customerNameText)
        customerEmailText = findViewById(R.id.customerEmailText)
        customerPhoneText = findViewById(R.id.customerPhoneText)

        // Form fields
        nameEditText = findViewById(R.id.nameEditText)
        phoneEditText = findViewById(R.id.phoneEditText)
        fromLocationEditText = findViewById(R.id.fromLocationEditText)
        toLocationEditText = findViewById(R.id.toLocationEditText)
        breedEditText = findViewById(R.id.breedEditText)
        switchAggressive = findViewById(R.id.switchAggressive)
        switchRescue = findViewById(R.id.switchRescue)
        switchCritical = findViewById(R.id.switchCritical)
        dateTextView = findViewById(R.id.dateTextView)
        timeTextView = findViewById(R.id.timeTextView)

        enquireBar = findViewById(R.id.enquireBar)
        enquireButton = findViewById(R.id.enquireButton)

        tabAssistant = findViewById(R.id.tabAssistant)
        tabTravel = findViewById(R.id.tabTravel)
        tabDermacare = findViewById(R.id.tabDermacare)

        // Bottom tabs styling
        tabAssistant.setTextColor(android.graphics.Color.parseColor("#808080"))
        tabTravel.setTextColor(android.graphics.Color.parseColor("#691a47"))
        tabDermacare.setTextColor(android.graphics.Color.parseColor("#808080"))

        tabAssistant.setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java))
        }
        tabTravel.setOnClickListener {
            // already here
        }
        tabDermacare.setOnClickListener {
            startActivity(Intent(this, DermacareProductsActivity::class.java))
        }

        // Read user info from SharedPreferences (saved after Auth0 login)
        val prefs = getSharedPreferences("mylopaws_prefs", MODE_PRIVATE)
        val headerName = prefs.getString("user_name", "Mylopaws Parent") ?: "Mylopaws Parent"
        val headerEmail = prefs.getString("user_email", "hello@example.com") ?: "hello@example.com"
        val headerPhone = prefs.getString("user_phone", "+91-XXXXXXXXXX") ?: "+91-XXXXXXXXXX"

        customerNameText.text = headerName
        customerEmailText.text = headerEmail
        customerPhoneText.text = headerPhone

        // Also prefill form fields (nice UX)
        nameEditText.setText(headerName.takeIf { it.isNotBlank() })
        phoneEditText.setText(headerPhone.takeIf { it.isNotBlank() })

        // Header image from Supabase
        val headerImageUrl =
            "https://wbstkukejdhsyohtuvht.supabase.co/storage/v1/object/public/Adoptions%20Assistant/Mylopaws%20Adoptions%20Assistant%20App%20Top%20Image.png"

        Glide.with(this)
            .load(headerImageUrl)
            .centerCrop()
            .into(headerImage)

        // FROM location → open Places autocomplete
        fromLocationEditText.setOnClickListener {
            openPlaceAutocomplete(AUTOCOMPLETE_REQUEST_FROM)
        }

        // TO location → open Places autocomplete
        toLocationEditText.setOnClickListener {
            openPlaceAutocomplete(AUTOCOMPLETE_REQUEST_TO)
        }

        // Date picker
        dateTextView.setOnClickListener {
            showDatePicker()
        }

        // Time picker
        timeTextView.setOnClickListener {
            showTimePicker()
        }

        // "Place the booking" button
        enquireButton.text = "Book with INR 250"
        enquireButton.setOnClickListener {
            val pawParentName = nameEditText.text.toString().trim()
            val pawParentPhone = phoneEditText.text.toString().trim()
            val fromLocation = fromLocationEditText.text.toString().trim()
            val toLocation = toLocationEditText.text.toString().trim()
            val breed = breedEditText.text.toString().trim()
            val travelDate = dateTextView.text.toString().trim()
            val travelTime = timeTextView.text.toString().trim()

            if (pawParentName.isEmpty()) {
                Toast.makeText(this, "Please enter your name.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (pawParentPhone.isEmpty()) {
                Toast.makeText(this, "Please enter your phone number.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (fromLocation.isEmpty() || toLocation.isEmpty()) {
                Toast.makeText(
                    this,
                    "Please select both From and To locations.",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }
            if (travelDate == "Tap to select date" || travelDate.isEmpty()) {
                Toast.makeText(this, "Please select date of travel.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (travelTime == "Tap to select time" || travelTime.isEmpty()) {
                Toast.makeText(this, "Please select time of travel.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val aggressive = switchAggressive.isChecked
            val rescue = switchRescue.isChecked
            val critical = switchCritical.isChecked

            // ⭐ NEW: Start Razorpay Payment
            val paymentHandler = RazorpayPaymentHandler(
                activity = this,
                onPaymentSuccess = { paymentId ->
                    // Payment successful, now save booking
                    saveBookingToSupabase(
                        pawparent_name = pawParentName,
                        phone = pawParentPhone,
                        fromLocation = fromLocation,
                        toLocation = toLocation,
                        travelDate = travelDate,
                        travelTime = travelTime,
                        breed = breed,
                        aggressive = aggressive,
                        rescue = rescue,
                        critical = critical,
                        pickupLat = fromPlace?.latLng?.latitude,
                        pickupLng = fromPlace?.latLng?.longitude,
                        dropLat = toPlace?.latLng?.latitude,
                        dropLng = toPlace?.latLng?.longitude,
                        paymentId = paymentId
                    )
                },
                onPaymentFailure = { error ->
                    Toast.makeText(this, "Payment failed: $error", Toast.LENGTH_LONG).show()
                }
            )

            paymentHandler.startPayment(
                customerName = pawParentName,
                customerEmail = headerEmail,
                customerPhone = pawParentPhone,
                orderType = "travel"
            )
        }
    }

    private fun openPlaceAutocomplete(requestCode: Int) {
        val fields = listOf(
            Place.Field.ID,
            Place.Field.NAME,
            Place.Field.ADDRESS,
            Place.Field.LAT_LNG  // IMPORTANT: Add this to get coordinates
        )

        val intent = Autocomplete.IntentBuilder(
            AutocompleteActivityMode.OVERLAY,
            fields
        ).build(this)

        startActivityForResult(intent, requestCode)
    }

    @Deprecated("onActivityResult is deprecated but fine for this simple use")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (data == null) return

        when (requestCode) {
            AUTOCOMPLETE_REQUEST_FROM -> {
                when (resultCode) {
                    RESULT_OK -> {
                        fromPlace = Autocomplete.getPlaceFromIntent(data)
                        val address = fromPlace?.address ?: fromPlace?.name
                        fromLocationEditText.setText(address)
                    }
                    AutocompleteActivity.RESULT_ERROR -> {
                        val status = Autocomplete.getStatusFromIntent(data)
                        Toast.makeText(this, "Error: ${status.statusMessage}", Toast.LENGTH_SHORT).show()
                    }
                    RESULT_CANCELED -> { /* user cancelled */ }
                }
            }

            AUTOCOMPLETE_REQUEST_TO -> {
                when (resultCode) {
                    RESULT_OK -> {
                        toPlace = Autocomplete.getPlaceFromIntent(data)
                        val address = toPlace?.address ?: toPlace?.name
                        toLocationEditText.setText(address)
                    }
                    AutocompleteActivity.RESULT_ERROR -> {
                        val status = Autocomplete.getStatusFromIntent(data)
                        Toast.makeText(this, "Error: ${status.statusMessage}", Toast.LENGTH_SHORT).show()
                    }
                    RESULT_CANCELED -> { /* user cancelled */ }
                }
            }
        }
    }

    private fun showDatePicker() {
        val calendar = Calendar.getInstance()
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        val dialog = DatePickerDialog(
            this,
            { _, y, m, d ->
                val monthDisplay = m + 1
                // Store as YYYY-MM-DD for Supabase
                val text = String.format("%04d-%02d-%02d", y, monthDisplay, d)
                dateTextView.text = text
            },
            year,
            month,
            day
        )
        dialog.show()
    }

    private fun showTimePicker() {
        val calendar = Calendar.getInstance()
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val minute = calendar.get(Calendar.MINUTE)

        val dialog = TimePickerDialog(
            this,
            { _, h, m ->
                val text = String.format("%02d:%02d", h, m)
                timeTextView.text = text
            },
            hour,
            minute,
            true
        )
        dialog.show()
    }

    private fun saveBookingToSupabase(
        pawparent_name: String,
        phone: String,
        fromLocation: String,
        toLocation: String,
        travelDate: String,
        travelTime: String,
        breed: String,
        aggressive: Boolean,
        rescue: Boolean,
        critical: Boolean,
        pickupLat: Double?,
        pickupLng: Double?,
        dropLat: Double?,
        dropLng: Double?,
        paymentId: String
    ) {

        // Generate Google Maps links
        val pickupMapsLink = MapsLinkHelper.generateMapsLink(fromPlace)
        val dropMapsLink = MapsLinkHelper.generateMapsLink(toPlace)
        val directionsLink = MapsLinkHelper.generateDirectionsLink(fromPlace, toPlace)

        // Build JSON body
        val json = JSONObject().apply {
            put("pawparent_name", pawparent_name)
            put("phone_number", phone)
            put("pickup_address", fromLocation)
            put("drop_address", toLocation)
            put("date_of_travel", travelDate)
            put("time_of_travel", travelTime)
            put("breed", breed)
            put("aggressive", aggressive)
            put("rescue", rescue)
            put("critical", critical)

            // ⭐ NEW: Payment information
            put("payment_id", paymentId)
            put("payment_amount", 250)
            put("payment_status", "paid")

            // Add coordinates if available
            if (pickupLat != null) put("pickup_lat", pickupLat)
            if (pickupLng != null) put("pickup_lng", pickupLng)
            if (dropLat != null) put("drop_lat", dropLat)
            if (dropLng != null) put("drop_lng", dropLng)

            // Add Google Maps links
            if (pickupMapsLink != null) put("pickup_maps_link", pickupMapsLink)
            if (dropMapsLink != null) put("drop_maps_link", dropMapsLink)
            if (directionsLink != null) put("directions_link", directionsLink)
        }

        val mediaType = "application/json; charset=utf-8".toMediaType()
        val body = json.toString().toRequestBody(mediaType)

        val request = Request.Builder()
            .url("$SUPABASE_URL/rest/v1/orders")
            .post(body)
            .addHeader("apikey", SUPABASE_ANON_KEY)
            .addHeader("Authorization", "Bearer $SUPABASE_ANON_KEY")
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "return=minimal")
            .build()

        val client = OkHttpClient()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                runOnUiThread {
                    Toast.makeText(
                        this@ProductsActivity,
                        "Could not save booking. Please try again.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val responseBody = response.body?.string() ?: "No response body"
                runOnUiThread {
                    if (response.isSuccessful) {
                        // Show dialog instead of Toast
                        showSuccessDialog()
                    } else {
                        Toast.makeText(
                            this@ProductsActivity,
                            "Error ${response.code}: $responseBody",
                            Toast.LENGTH_LONG
                        ).show()
                        android.util.Log.e("ProductsActivity", "Supabase error: $responseBody")
                    }
                }
                response.close()
            }
        })
    }
    private fun showSuccessDialog() {
        val dialog = android.app.AlertDialog.Builder(this).create()
        val dialogView = layoutInflater.inflate(R.layout.dialog_booking_success, null)
        dialog.setView(dialogView)
        dialog.setCancelable(false)

        val btnOk = dialogView.findViewById<TextView>(R.id.successButton)
        btnOk.setOnClickListener {
            dialog.dismiss()
            // Optional: Clear the form or navigate back
            clearForm()
        }

        dialog.show()
    }

    private fun clearForm() {
        nameEditText.setText("")
        phoneEditText.setText("")
        fromLocationEditText.setText("")
        toLocationEditText.setText("")
        breedEditText.setText("")
        dateTextView.text = "Tap to select date"
        timeTextView.text = "Tap to select time"
        switchAggressive.isChecked = false
        switchRescue.isChecked = false
        switchCritical.isChecked = false
        fromPlace = null
        toPlace = null
    }

}