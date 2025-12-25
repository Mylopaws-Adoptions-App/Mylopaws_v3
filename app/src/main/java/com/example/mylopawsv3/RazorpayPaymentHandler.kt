package com.mylopaws

import android.app.Activity
import android.util.Log
import com.razorpay.Checkout
import com.razorpay.PaymentResultListener
import org.json.JSONObject

class RazorpayPaymentHandler(
    private val activity: Activity,
    private val onPaymentSuccess: (String) -> Unit,
    private val onPaymentFailure: (String) -> Unit
) : PaymentResultListener {

    companion object {
        // Replace with your actual Razorpay Key ID
        private const val RAZORPAY_KEY_ID = "rzp_test_YOUR_KEY_ID" // TODO: Replace this
        private const val BOOKING_AMOUNT = 25000 // Amount in paise (250 INR = 25000 paise)
    }

    fun startPayment(
        customerName: String,
        customerEmail: String,
        customerPhone: String,
        orderType: String // "travel" or "dermacare"
    ) {
        val checkout = Checkout()
        checkout.setKeyID(RAZORPAY_KEY_ID)

        try {
            val options = JSONObject()
            options.put("name", "Mylopaws")
            options.put("description", "Booking Fee - $orderType")
            options.put("image", "https://wbstkukejdhsyohtuvht.supabase.co/storage/v1/object/public/Adoptions%20Assistant/mylopaws_logo.png")
            options.put("currency", "INR")
            options.put("amount", BOOKING_AMOUNT) // Amount in paise

            // Customer details
            val prefill = JSONObject()
            prefill.put("email", customerEmail)
            prefill.put("contact", customerPhone)
            prefill.put("name", customerName)
            options.put("prefill", prefill)

            // Theme
            val theme = JSONObject()
            theme.put("color", "#691a47") // Your brand color
            options.put("theme", theme)

            // Payment methods
            val method = JSONObject()
            method.put("netbanking", true)
            method.put("card", true)
            method.put("upi", true)
            method.put("wallet", true)
            options.put("method", method)

            checkout.open(activity, options)

        } catch (e: Exception) {
            Log.e("RazorpayHandler", "Error starting payment: ${e.message}")
            onPaymentFailure("Error initializing payment: ${e.message}")
        }
    }

    override fun onPaymentSuccess(razorpayPaymentId: String?) {
        Log.d("RazorpayHandler", "Payment Success: $razorpayPaymentId")
        onPaymentSuccess(razorpayPaymentId ?: "")
    }

    override fun onPaymentError(code: Int, response: String?) {
        Log.e("RazorpayHandler", "Payment Error: Code $code, Response: $response")

        val errorMessage = when (code) {
            Checkout.NETWORK_ERROR -> "Network error. Please check your internet connection."
            Checkout.INVALID_OPTIONS -> "Invalid payment options."
            Checkout.PAYMENT_CANCELED -> "Payment cancelled by user."
            Checkout.TLS_ERROR -> "Security error. Please try again."
            else -> response ?: "Payment failed. Please try again."
        }

        onPaymentFailure(errorMessage)
    }
}