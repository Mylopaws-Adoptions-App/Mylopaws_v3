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
import com.razorpay.Checkout
import com.razorpay.PaymentResultListener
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

class ProductsActivity : AppCompatActivity(), PaymentResultListener {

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

    // Bottom tabs not needed as lateinit, just accessed directly

    private var fromPlace: Place? = null
    private var toPlace: Place? = null

    // Store booking data temporarily while payment is processing
    private var pendingBookingData: BookingData? = null

    companion object {
        private const val GOOGLE_MAPS_API_KEY = "AIzaSyAda7BgwK1m2Iegg4HdakQZsCj-zGURwrk"
        private const val AUTOCOMPLETE_REQUEST_FROM = 1001
        private const val AUTOCOMPLETE_REQUEST_TO = 1002
        private const val SUPABASE_URL = "https://wbstkukejdhsyohtuvht.supabase.co"
        private const val SUPABASE_ANON_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Indic3RrdWtlamRoc3lvaHR1dmh0Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3NjMyODgyMjEsImV4cCI6MjA3ODg2NDIyMX0.Gercr6z7Q7-d9VkSWv-7jjEAZ4IWDUHpF0W9D0TJGZo"
        private const val RAZORPAY_KEY_ID = "rzp_live_RvqbZwI15O5n56" // TODO: Replace with your actual key
    }

    // Data class to temporarily store booking info
    data class BookingData(
        val pawparentName: String,
        val phone: String,
        val fromLocation: String,
        val toLocation: String,
        val travelDate: String,
        val travelTime: String,
        val breed: String,
        val aggressive: Boolean,
        val rescue: Boolean,
        val critical: Boolean,
        val pickupLat: Double?,
        val pickupLng: Double?,
        val dropLat: Double?,
        val dropLng: Double?
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_products)

        // Init Places
        if (!Places.isInitialized()) {
            Places.initialize(applicationContext, GOOGLE_MAPS_API_KEY)
        }

        // Find views
        headerImage = findViewById(R.id.headerImage)
        customerNameText = findViewById(R.id.customerNameText)
        customerEmailText = findViewById(R.id.customerEmailText)
        customerPhoneText = findViewById(R.id.customerPhoneText)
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

        // Setup bottom tabs
        val tabAssistant = findViewById<android.view.View>(R.id.tabAssistant)
        val tabTravel = findViewById<android.view.View>(R.id.tabTravel)
        val tabDermacare = findViewById<android.view.View>(R.id.tabDermacare)
        val tabOrders = findViewById<android.view.View>(R.id.tabOrders)

        val tabAssistantLabel = findViewById<TextView>(R.id.tabAssistantLabel)
        val tabTravelLabel = findViewById<TextView>(R.id.tabTravelLabel)
        val tabDermacareLabel = findViewById<TextView>(R.id.tabDermacareLabel)
        val tabOrdersLabel = findViewById<TextView>(R.id.tabOrdersLabel)

        val tabTravelIcon = findViewById<TextView>(R.id.tabTravelIcon)

        // Highlight current tab (Travel)
        tabTravelLabel.setTextColor(android.graphics.Color.parseColor("#691a47"))
        tabTravelLabel.textSize = 12f
        tabTravelIcon.setBackgroundResource(R.drawable.tab_icon_bg_active)

        tabAssistantLabel.setTextColor(android.graphics.Color.parseColor("#808080"))
        tabDermacareLabel.setTextColor(android.graphics.Color.parseColor("#808080"))
        tabOrdersLabel.setTextColor(android.graphics.Color.parseColor("#808080"))

        // Tab click listeners
        tabAssistant.setOnClickListener { startActivity(Intent(this, MainActivity::class.java)) }
        tabTravel.setOnClickListener { /* already here */ }
        tabDermacare.setOnClickListener { startActivity(Intent(this, DermacareProductsActivity::class.java)) }
        tabOrders.setOnClickListener { startActivity(Intent(this, OrdersActivity::class.java)) }

        // Read user info
        val prefs = getSharedPreferences("mylopaws_prefs", MODE_PRIVATE)
        val headerName = prefs.getString("user_name", "Mylopaws Parent") ?: "Mylopaws Parent"
        val headerEmail = prefs.getString("user_email", "hello@example.com") ?: "hello@example.com"
        val headerPhone = prefs.getString("user_phone", "+91-XXXXXXXXXX") ?: "+91-XXXXXXXXXX"

        customerNameText.text = headerName
        customerEmailText.text = headerEmail
        customerPhoneText.text = headerPhone

        nameEditText.setText(headerName.takeIf { it.isNotBlank() })
        phoneEditText.setText(headerPhone.takeIf { it.isNotBlank() && it != "+91-XXXXXXXXXX" })

        // Header image
        val headerImageUrl = "https://wbstkukejdhsyohtuvht.supabase.co/storage/v1/object/public/Adoptions%20Assistant/Mylopaws%20Adoptions%20Assistant%20App%20Top%20Image.png"
        Glide.with(this).load(headerImageUrl).centerCrop().into(headerImage)

        // Location pickers
        fromLocationEditText.setOnClickListener { openPlaceAutocomplete(AUTOCOMPLETE_REQUEST_FROM) }
        toLocationEditText.setOnClickListener { openPlaceAutocomplete(AUTOCOMPLETE_REQUEST_TO) }

        // Date & Time pickers
        dateTextView.setOnClickListener { showDatePicker() }
        timeTextView.setOnClickListener { showTimePicker() }

        // Book Now button
        enquireButton.text = "Book Now with ₹250"
        enquireButton.setOnClickListener {
            val pawParentName = nameEditText.text.toString().trim()
            val pawParentPhone = phoneEditText.text.toString().trim()
            val fromLocation = fromLocationEditText.text.toString().trim()
            val toLocation = toLocationEditText.text.toString().trim()
            val breed = breedEditText.text.toString().trim()
            val travelDate = dateTextView.text.toString().trim()
            val travelTime = timeTextView.text.toString().trim()

            // Validation
            if (pawParentName.isEmpty()) {
                Toast.makeText(this, "Please enter your name.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (pawParentPhone.isEmpty()) {
                Toast.makeText(this, "Please enter your phone number.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (fromLocation.isEmpty() || toLocation.isEmpty()) {
                Toast.makeText(this, "Please select both From and To locations.", Toast.LENGTH_SHORT).show()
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

            // Store booking data temporarily
            pendingBookingData = BookingData(
                pawparentName = pawParentName,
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
                dropLng = toPlace?.latLng?.longitude
            )

            // Start Razorpay payment
            startRazorpayPayment(pawParentName, headerEmail, pawParentPhone)
        }
    }

    private fun startRazorpayPayment(name: String, email: String, phone: String) {
        val checkout = Checkout()
        checkout.setKeyID(RAZORPAY_KEY_ID)

        try {
            val options = JSONObject()
            options.put("name", "Mylopaws")
            options.put("description", "Pet Travel Booking Fee")
            options.put("currency", "INR")
            options.put("amount", 25000) // 250 INR in paise

            val prefill = JSONObject()
            prefill.put("email", email)
            prefill.put("contact", phone)
            prefill.put("name", name)
            options.put("prefill", prefill)

            val theme = JSONObject()
            theme.put("color", "#691a47")
            options.put("theme", theme)

            checkout.open(this, options)

        } catch (e: Exception) {
            Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    // Razorpay callback - SUCCESS
    override fun onPaymentSuccess(razorpayPaymentId: String?) {
        android.util.Log.d("ProductsActivity", "Payment Success: $razorpayPaymentId")

        val bookingData = pendingBookingData
        if (bookingData != null && razorpayPaymentId != null) {
            val prefs = getSharedPreferences("mylopaws_prefs", MODE_PRIVATE)
            val userEmail = prefs.getString("user_email", null)

            saveBookingToSupabase(
                pawparent_name = bookingData.pawparentName,
                phone = bookingData.phone,
                email = userEmail,
                fromLocation = bookingData.fromLocation,
                toLocation = bookingData.toLocation,
                travelDate = bookingData.travelDate,
                travelTime = bookingData.travelTime,
                breed = bookingData.breed,
                aggressive = bookingData.aggressive,
                rescue = bookingData.rescue,
                critical = bookingData.critical,
                pickupLat = bookingData.pickupLat,
                pickupLng = bookingData.pickupLng,
                dropLat = bookingData.dropLat,
                dropLng = bookingData.dropLng,
                paymentId = razorpayPaymentId
            )
        } else {
            Toast.makeText(this, "Payment successful but booking data missing", Toast.LENGTH_LONG).show()
        }

        pendingBookingData = null
    }

    // Razorpay callback - FAILURE
    override fun onPaymentError(code: Int, response: String?) {
        android.util.Log.e("ProductsActivity", "Payment Error: Code $code, Response: $response")

        Toast.makeText(this, "Payment failed: ${response ?: "Unknown error"}", Toast.LENGTH_LONG).show()
        pendingBookingData = null
    }

    private fun openPlaceAutocomplete(requestCode: Int) {
        val fields = listOf(Place.Field.ID, Place.Field.NAME, Place.Field.ADDRESS, Place.Field.LAT_LNG)
        val intent = Autocomplete.IntentBuilder(AutocompleteActivityMode.OVERLAY, fields).build(this)
        startActivityForResult(intent, requestCode)
    }

    @Deprecated("Deprecated but works fine")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (data == null) return

        when (requestCode) {
            AUTOCOMPLETE_REQUEST_FROM -> {
                when (resultCode) {
                    RESULT_OK -> {
                        fromPlace = Autocomplete.getPlaceFromIntent(data)
                        val displayText = fromPlace?.name ?: fromPlace?.address?.split(",")?.firstOrNull() ?: fromPlace?.address ?: ""
                        fromLocationEditText.setText(displayText)
                    }
                    AutocompleteActivity.RESULT_ERROR -> {
                        val status = Autocomplete.getStatusFromIntent(data)
                        Toast.makeText(this, "Error: ${status.statusMessage}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            AUTOCOMPLETE_REQUEST_TO -> {
                when (resultCode) {
                    RESULT_OK -> {
                        toPlace = Autocomplete.getPlaceFromIntent(data)
                        val displayText = toPlace?.name ?: toPlace?.address?.split(",")?.firstOrNull() ?: toPlace?.address ?: ""
                        toLocationEditText.setText(displayText)
                    }
                    AutocompleteActivity.RESULT_ERROR -> {
                        val status = Autocomplete.getStatusFromIntent(data)
                        Toast.makeText(this, "Error: ${status.statusMessage}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private fun showDatePicker() {
        val calendar = Calendar.getInstance()
        DatePickerDialog(this, { _, y, m, d ->
            dateTextView.text = String.format("%04d-%02d-%02d", y, m + 1, d)
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
    }

    private fun showTimePicker() {
        val calendar = Calendar.getInstance()
        TimePickerDialog(this, { _, h, m ->
            timeTextView.text = String.format("%02d:%02d", h, m)
        }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), true).show()
    }

    private fun saveBookingToSupabase(
        pawparent_name: String, phone: String, email: String?, fromLocation: String, toLocation: String,
        travelDate: String, travelTime: String, breed: String, aggressive: Boolean,
        rescue: Boolean, critical: Boolean, pickupLat: Double?, pickupLng: Double?,
        dropLat: Double?, dropLng: Double?, paymentId: String
    ) {
        val pickupMapsLink = MapsLinkHelper.generateMapsLink(fromPlace)
        val dropMapsLink = MapsLinkHelper.generateMapsLink(toPlace)
        val directionsLink = MapsLinkHelper.generateDirectionsLink(fromPlace, toPlace)

        val json = JSONObject().apply {
            put("pawparent_name", pawparent_name)
            put("phone_number", phone)
            if (!email.isNullOrBlank()) put("email", email)
            put("pickup_address", fromLocation)
            put("drop_address", toLocation)
            put("date_of_travel", travelDate)
            put("time_of_travel", travelTime)
            put("breed", breed)
            put("aggressive", aggressive)
            put("rescue", rescue)
            put("critical", critical)
            put("payment_id", paymentId)
            put("payment_amount", 250)
            put("payment_status", "paid")
            if (pickupLat != null) put("pickup_lat", pickupLat)
            if (pickupLng != null) put("pickup_lng", pickupLng)
            if (dropLat != null) put("drop_lat", dropLat)
            if (dropLng != null) put("drop_lng", dropLng)
            if (pickupMapsLink != null) put("pickup_maps_link", pickupMapsLink)
            if (dropMapsLink != null) put("drop_maps_link", dropMapsLink)
            if (directionsLink != null) put("directions_link", directionsLink)
        }

        val body = json.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder()
            .url("$SUPABASE_URL/rest/v1/orders")
            .post(body)
            .addHeader("apikey", SUPABASE_ANON_KEY)
            .addHeader("Authorization", "Bearer $SUPABASE_ANON_KEY")
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "return=minimal")
            .build()

        OkHttpClient().newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                runOnUiThread {
                    Toast.makeText(this@ProductsActivity, "Could not save booking. Please try again.", Toast.LENGTH_LONG).show()
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val responseBody = response.body?.string() ?: "No response body"
                runOnUiThread {
                    if (response.isSuccessful) {
                        showSuccessDialog()
                    } else {
                        Toast.makeText(this@ProductsActivity, "Error ${response.code}: $responseBody", Toast.LENGTH_LONG).show()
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

        dialogView.findViewById<TextView>(R.id.successButton).setOnClickListener {
            dialog.dismiss()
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