package com.mylopaws

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.widget.Autocomplete
import com.google.android.libraries.places.widget.AutocompleteActivity
import com.google.android.libraries.places.widget.model.AutocompleteActivityMode
import com.razorpay.Checkout
import com.razorpay.PaymentResultListener
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

class DermacareProductsActivity : AppCompatActivity(), PaymentResultListener {

    private lateinit var productsRecycler: RecyclerView
    private lateinit var cartBar: androidx.cardview.widget.CardView
    private lateinit var cartItemsText: TextView
    private lateinit var cartItemCount: TextView
    private lateinit var placeOrderButton: TextView
    private lateinit var headerImage: ImageView
    private lateinit var customerNameText: TextView
    private lateinit var customerEmailText: TextView
    private lateinit var customerPhoneText: TextView

    // Bottom tabs accessed directly

    // Track selected products with quantities
    private val cartItems = mutableMapOf<ProductItem, Int>()

    // Store products list as class property
    private lateinit var productsList: List<ProductItem>

    // Add property
    private lateinit var closeCartButton: ImageView

    // Location selection
    private var selectedLocation: Place? = null
    private var selectedLocationAddress: String? = null

    // Dialog references
    private var currentDialog: android.app.AlertDialog? = null
    private var currentPhoneEditText: android.widget.EditText? = null
    private var currentLocationEditText: android.widget.EditText? = null

    // Pending order data
    private var pendingCustomerName: String? = null
    private var pendingCustomerEmail: String? = null
    private var pendingPhoneNumber: String? = null

    // Store booking data temporarily while payment is processing
    private var pendingOrderData: OrderData? = null

    companion object {
        private const val GOOGLE_MAPS_API_KEY = "AIzaSyAda7BgwK1m2Iegg4HdakQZsCj-zGURwrk"
        private const val AUTOCOMPLETE_REQUEST_CODE = 2001
        private const val CART_REQUEST_CODE = 2003
        private const val SUPABASE_URL = "https://wbstkukejdhsyohtuvht.supabase.co"
        private const val SUPABASE_ANON_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Indic3RrdWtlamRoc3lvaHR1dmh0Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3NjMyODgyMjEsImV4cCI6MjA3ODg2NDIyMX0.Gercr6z7Q7-d9VkSWv-7jjEAZ4IWDUHpF0W9D0TJGZo"
        private const val RAZORPAY_KEY_ID = "rzp_live_RvqbZwI15O5n56"
    }

    data class OrderData(
        val customerName: String,
        val customerEmail: String,
        val customerPhone: String,
        val location: String,
        val latitude: Double?,
        val longitude: Double?,
        val cartItems: Map<ProductItem, Int>
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.dermacare_product_screen_layout)

        // Init Places API
        if (!Places.isInitialized()) {
            Places.initialize(applicationContext, GOOGLE_MAPS_API_KEY)
        }

        // Find views
        productsRecycler = findViewById(R.id.productsRecycler)
        cartBar = findViewById(R.id.enquireBar)
        cartItemsText = findViewById(R.id.cartItemsText)
        placeOrderButton = findViewById(R.id.enquireButton)
        headerImage = findViewById(R.id.headerImage)
        customerNameText = findViewById(R.id.customerNameText)
        customerEmailText = findViewById(R.id.customerEmailText)
        customerPhoneText = findViewById(R.id.customerPhoneText)
        cartItemCount = findViewById(R.id.cartItemCount)
        closeCartButton = findViewById(R.id.closeCartButton)

        // Setup bottom tabs
        val tabAssistant = findViewById<android.view.View>(R.id.tabAssistant)
        val tabTravel = findViewById<android.view.View>(R.id.tabTravel)
        val tabDermacare = findViewById<android.view.View>(R.id.tabDermacare)
        val tabOrders = findViewById<android.view.View>(R.id.tabOrders)

        val tabAssistantLabel = findViewById<TextView>(R.id.tabAssistantLabel)
        val tabTravelLabel = findViewById<TextView>(R.id.tabTravelLabel)
        val tabDermacareLabel = findViewById<TextView>(R.id.tabDermacareLabel)
        val tabOrdersLabel = findViewById<TextView>(R.id.tabOrdersLabel)

        val tabDermacareIcon = findViewById<TextView>(R.id.tabDermacareIcon)

        // Highlight current tab (Dermacare)
        tabDermacareLabel.setTextColor(android.graphics.Color.parseColor("#691a47"))
        tabDermacareLabel.textSize = 12f
        tabDermacareIcon.setBackgroundResource(R.drawable.tab_icon_bg_active)

        tabAssistantLabel.setTextColor(android.graphics.Color.parseColor("#808080"))
        tabTravelLabel.setTextColor(android.graphics.Color.parseColor("#808080"))
        tabOrdersLabel.setTextColor(android.graphics.Color.parseColor("#808080"))

        // Tab click listeners
        tabAssistant.setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java))
        }

        tabTravel.setOnClickListener {
            startActivity(Intent(this, ProductsActivity::class.java))
        }

        tabDermacare.setOnClickListener {
            // Already here
        }

        tabOrders.setOnClickListener {
            startActivity(Intent(this, OrdersActivity::class.java))
        }

        closeCartButton.setOnClickListener {
            // Clear cart
            cartItems.clear()
            updateCartView()
            productsRecycler.adapter?.notifyDataSetChanged()
            Toast.makeText(this, "Cart cleared", Toast.LENGTH_SHORT).show()
        }

        // Read user info from SharedPreferences
        val prefs = getSharedPreferences("mylopaws_prefs", MODE_PRIVATE)
        val customerName = prefs.getString("user_name", "Mylopaws Parent") ?: "Mylopaws Parent"
        val customerEmail = prefs.getString("user_email", "hello@example.com") ?: "hello@example.com"
        val customerPhone = prefs.getString("user_phone", "") ?: ""
        val userEmail = prefs.getString("user_email", "hello@example.com") ?: "hello@example.com"

        customerNameText.text = customerName
        customerEmailText.text = customerEmail
        customerPhoneText.text = if (customerPhone.isNotBlank()) customerPhone else "+91-XXXXXXXXXX"

        // Header from Supabase
        val headerImageUrl =
            "https://wbstkukejdhsyohtuvht.supabase.co/storage/v1/object/public/Adoptions%20Assistant/Mylopaws%20Adoptions%20Assistant%20App%20Top%20Image%20(1).png"

        Glide.with(this)
            .load(headerImageUrl)
            .centerCrop()
            .into(headerImage)

        // Products from Supabase - store as class property
        productsList = listOf(
            ProductItem(
                id = "full_service",
                title = "Full Service",
                subtitle = "INR 1,500",
                imageUrl = "https://wbstkukejdhsyohtuvht.supabase.co/storage/v1/object/public/Adoptions%20Assistant/9.png"
            ),
            ProductItem(
                id = "minor_service",
                title = "Minor Service",
                subtitle = "INR 1,300",
                imageUrl = "https://wbstkukejdhsyohtuvht.supabase.co/storage/v1/object/public/Adoptions%20Assistant/7.png"
            ),
            ProductItem(
                id = "spa_bath",
                title = "Spa Bath",
                subtitle = "INR 750",
                imageUrl = "https://wbstkukejdhsyohtuvht.supabase.co/storage/v1/object/public/Adoptions%20Assistant/8.png"
            ),
            ProductItem(
                id = "medicated_bath",
                title = "Medicated Bath",
                subtitle = "INR 1000",
                imageUrl = "https://wbstkukejdhsyohtuvht.supabase.co/storage/v1/object/public/Adoptions%20Assistant/Mylopaws%20Adoptions%20Assistant%20App%20Icons%20.png"
            )
        )

        productsRecycler.layoutManager = GridLayoutManager(this, 2)
        productsRecycler.adapter = DermacareProductsAdapter(
            items = productsList,
            onAddItem = { item ->
                addItemToCart(item)
            },
            onRemoveItem = { item ->
                removeItemFromCart(item)
            },
            getItemCount = { item -> cartItems[item] ?: 0 }
        )

        placeOrderButton.text = "View Cart & Place Order"

        placeOrderButton.setOnClickListener {
            if (cartItems.isEmpty()) {
                Toast.makeText(this, "Please add at least one product.", Toast.LENGTH_SHORT).show()
            } else {
                openCartActivity()
            }
        }

        // Initial state
        updateCartView()
    }

    private fun openCartActivity() {
        val cartItemsList = ArrayList<CartActivity.CartItemData>()

        cartItems.forEach { (item, quantity) ->
            // Set price to 0 since we're only collecting booking fee
            val pricePerUnit = 0

            cartItemsList.add(
                CartActivity.CartItemData(
                    productId = item.id,
                    title = item.title,
                    subtitle = item.subtitle,
                    quantity = quantity,
                    pricePerUnit = pricePerUnit,
                    isBestseller = item.id == "full_service"
                )
            )
        }

        val intent = Intent(this, CartActivity::class.java).apply {
            putExtra(CartActivity.EXTRA_CART_ITEMS, cartItemsList)
        }
        startActivityForResult(intent, CART_REQUEST_CODE)
    }

    private fun addItemToCart(item: ProductItem) {
        val currentCount = cartItems[item] ?: 0
        cartItems[item] = currentCount + 1
        updateCartView()
        productsRecycler.adapter?.notifyDataSetChanged()
    }

    private fun removeItemFromCart(item: ProductItem) {
        val currentCount = cartItems[item] ?: 0
        if (currentCount > 0) {
            if (currentCount == 1) {
                cartItems.remove(item)
            } else {
                cartItems[item] = currentCount - 1
            }
            updateCartView()
            productsRecycler.adapter?.notifyDataSetChanged()
        }
    }

    private fun updateCartView() {
        if (cartItems.isEmpty()) {
            cartBar.visibility = View.GONE
        } else {
            cartBar.visibility = View.VISIBLE

            // Calculate total items
            val totalItems = cartItems.values.sum()

            // Update badge count
            cartItemCount.text = totalItems.toString()

            // Build cart summary text
            val itemsSummary = cartItems.entries.joinToString(", ") { (item, count) ->
                "${item.title} (${count}x)"
            }

            cartItemsText.text = if (totalItems == 1) {
                "1 item: $itemsSummary"
            } else {
                "$totalItems items: $itemsSummary"
            }
        }
    }

    private fun showPhoneLocationDialog(customerName: String, customerEmail: String) {
        // Store for later use after location selection
        pendingCustomerName = customerName
        pendingCustomerEmail = customerEmail

        val dialog = android.app.AlertDialog.Builder(this).create()
        val dialogView = layoutInflater.inflate(R.layout.dialog_phone_location, null)
        dialog.setView(dialogView)
        dialog.setCancelable(true)

        val phoneEditText = dialogView.findViewById<android.widget.EditText>(R.id.phoneEditText)
        val locationEditText =
            dialogView.findViewById<android.widget.EditText>(R.id.locationEditText)
        val submitButton = dialogView.findViewById<TextView>(R.id.submitButton)
        val cancelButton = dialogView.findViewById<TextView>(R.id.cancelButton)
        // Pre-fill phone if available
        val prefs = getSharedPreferences("mylopaws_prefs", MODE_PRIVATE)
        val savedPhone = prefs.getString("user_phone", "")
        if (!savedPhone.isNullOrBlank()) {
            phoneEditText.setText(savedPhone)
        }

        // Pre-fill location if already selected
        if (selectedLocation != null) {
            locationEditText.setText(selectedLocationAddress)
        }

        locationEditText.isFocusable = false
        locationEditText.isClickable = true
        locationEditText.setOnClickListener {
            // Store phone number before opening location picker
            pendingPhoneNumber = phoneEditText.text.toString().trim()

            // Open Places API
            openPlaceAutocomplete()
        }

        submitButton.setOnClickListener {
            val phone = phoneEditText.text.toString().trim()
            val location = locationEditText.text.toString().trim()

            if (phone.isEmpty()) {
                Toast.makeText(this, "Please enter your phone number", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (location.isEmpty()) {
                Toast.makeText(this, "Please select your location", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Save phone to SharedPreferences
            prefs.edit().putString("user_phone", phone).apply()

            dialog.dismiss()

            // Clear pending data
            pendingPhoneNumber = null

            // Store order data temporarily before payment
            pendingOrderData = OrderData(
                customerName = customerName,
                customerEmail = customerEmail,
                customerPhone = phone,
                location = location,
                latitude = selectedLocation?.latLng?.latitude,
                longitude = selectedLocation?.latLng?.longitude,
                cartItems = cartItems.toMap() // Create a copy
            )

            // Start Razorpay Payment
            startRazorpayPayment(customerName, customerEmail, phone)
        }

        cancelButton.setOnClickListener {
            dialog.dismiss()
            selectedLocation = null
            pendingCustomerName = null
            pendingCustomerEmail = null
        }

        dialog.show()
    }

    private fun openPlaceAutocomplete() {
        val fields = listOf(
            Place.Field.ID,
            Place.Field.NAME,
            Place.Field.ADDRESS,
            Place.Field.LAT_LNG
        )

        val intent = Autocomplete.IntentBuilder(
            AutocompleteActivityMode.OVERLAY,
            fields
        ).build(this)

        startActivityForResult(intent, AUTOCOMPLETE_REQUEST_CODE)
    }

    private fun startRazorpayPayment(name: String, email: String, phone: String) {
        val checkout = Checkout()
        checkout.setKeyID(RAZORPAY_KEY_ID)

        try {
            val options = JSONObject()
            options.put("name", "Mylopaws")
            options.put("description", "Dermacare Booking Fee")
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
            pendingOrderData = null
        }
    }

    // Razorpay callback - SUCCESS
    override fun onPaymentSuccess(razorpayPaymentId: String?) {
        android.util.Log.d("DermacareActivity", "Payment Success: $razorpayPaymentId")

        val orderData = pendingOrderData
        if (orderData != null && razorpayPaymentId != null) {
            saveOrderToSupabase(
                customerName = orderData.customerName,
                customerEmail = orderData.customerEmail,
                customerPhone = orderData.customerPhone,
                location = orderData.location,
                latitude = orderData.latitude,
                longitude = orderData.longitude,
                paymentId = razorpayPaymentId,
                orderCartItems = orderData.cartItems
            )
        } else {
            Toast.makeText(this, "Payment successful but order data missing", Toast.LENGTH_LONG).show()
        }

        pendingOrderData = null
    }

    // Razorpay callback - FAILURE
    override fun onPaymentError(code: Int, response: String?) {
        android.util.Log.e("DermacareActivity", "Payment Error: Code $code, Response: $response")

        val errorMessage = when (code) {
            Checkout.NETWORK_ERROR -> "Network error. Please check your internet connection."
            Checkout.INVALID_OPTIONS -> "Invalid payment options."
            Checkout.PAYMENT_CANCELED -> "Payment cancelled."
            Checkout.TLS_ERROR -> "Security error. Please try again."
            else -> response ?: "Payment failed. Please try again."
        }

        Toast.makeText(this, "Payment failed: $errorMessage", Toast.LENGTH_LONG).show()
        pendingOrderData = null
    }

    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        // Handle cart checkout
        if (requestCode == CART_REQUEST_CODE && resultCode == RESULT_OK && data != null) {
            val proceedToCheckout = data.getBooleanExtra("PROCEED_TO_CHECKOUT", false)
            if (proceedToCheckout) {
                val prefs = getSharedPreferences("mylopaws_prefs", MODE_PRIVATE)
                val customerName = prefs.getString("user_name", "Mylopaws Parent") ?: "Mylopaws Parent"
                val customerEmail = prefs.getString("user_email", "hello@example.com") ?: "hello@example.com"
                showPhoneLocationDialog(customerName, customerEmail)
            }
            return
        }

        // Handle product added from detail page
        if (requestCode == DermacareProductsAdapter.DETAIL_REQUEST_CODE && resultCode == RESULT_OK && data != null) {
            val productId = data.getStringExtra("PRODUCT_ID")
            val quantity = data.getIntExtra("QUANTITY", 1)

            // Find the product in the main products list
            val product = productsList.find { it.id == productId }
            if (product != null) {
                cartItems[product] = (cartItems[product] ?: 0) + quantity
                updateCartView()
                productsRecycler.adapter?.notifyDataSetChanged()
                Toast.makeText(this, "Cart updated!", Toast.LENGTH_SHORT).show()
            } else {
                android.util.Log.e("DermacareActivity", "Product not found with ID: $productId")
                Toast.makeText(this, "Error adding product to cart", Toast.LENGTH_SHORT).show()
            }
            return
        }

        if (requestCode == AUTOCOMPLETE_REQUEST_CODE) {
            when (resultCode) {
                RESULT_OK -> {
                    data?.let {
                        selectedLocation = Autocomplete.getPlaceFromIntent(it)
                        selectedLocationAddress = selectedLocation?.address ?: selectedLocation?.name

                        Toast.makeText(
                            this,
                            "Location selected: $selectedLocationAddress",
                            Toast.LENGTH_SHORT
                        ).show()

                        // Reopen dialog with both phone and location filled
                        if (pendingCustomerName != null && pendingCustomerEmail != null) {
                            showPhoneLocationDialog(pendingCustomerName!!, pendingCustomerEmail!!)
                        }
                    }
                }
                AutocompleteActivity.RESULT_ERROR -> {
                    data?.let {
                        val status = Autocomplete.getStatusFromIntent(it)
                        Toast.makeText(this, "Error: ${status.statusMessage}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private fun saveOrderToSupabase(
        customerName: String,
        customerEmail: String,
        customerPhone: String,
        location: String,
        latitude: Double?,
        longitude: Double?,
        paymentId: String,
        orderCartItems: Map<ProductItem, Int>
    ) {
        // Generate Google Maps link
        val locationMapsLink = MapsLinkHelper.generateMapsLink(selectedLocation)

        // Build JSON array of cart items from the order data
        val productsArray = JSONArray()
        orderCartItems.forEach { (item, quantity) ->
            val productObj = JSONObject().apply {
                put("id", item.id)
                put("title", item.title)
                put("subtitle", item.subtitle)
                put("quantity", quantity)
            }
            productsArray.put(productObj)
        }

        // Build JSON body
        val json = JSONObject().apply {
            put("pawparent_name", customerName)
            put("phone_number", customerPhone)
            put("email", customerEmail)
            put("location", location)
            if (latitude != null) put("latitude", latitude)
            if (longitude != null) put("longitude", longitude)
            if (locationMapsLink != null) put("location_maps_link", locationMapsLink)
            put("selected_products", productsArray)

            // ⭐ NEW: Payment information
            put("payment_id", paymentId)
            put("payment_amount", 250)
            put("payment_status", "paid")

            put("status", "pending")
        }

        val mediaType = "application/json; charset=utf-8".toMediaType()
        val body = json.toString().toRequestBody(mediaType)

        val request = Request.Builder()
            .url("$SUPABASE_URL/rest/v1/dermacare_orders")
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
                        this@DermacareProductsActivity,
                        "Could not place order. Please try again.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val responseBody = response.body?.string() ?: "No response body"
                runOnUiThread {
                    if (response.isSuccessful) {
                        showSuccessDialog()
                    } else {
                        Toast.makeText(
                            this@DermacareProductsActivity,
                            "Error ${response.code}: $responseBody",
                            Toast.LENGTH_LONG
                        ).show()
                        android.util.Log.e("DermacareActivity", "Supabase error: $responseBody")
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
            clearCart()
        }

        dialog.show()
    }

    private fun clearCart() {
        cartItems.clear()
        selectedLocation = null
        selectedLocationAddress = null
        pendingCustomerName = null
        pendingCustomerEmail = null
        pendingPhoneNumber = null
        productsRecycler.adapter?.notifyDataSetChanged()
        updateCartView()
    }
}