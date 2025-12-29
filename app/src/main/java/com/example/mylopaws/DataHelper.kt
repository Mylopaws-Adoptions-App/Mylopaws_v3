package com.mylopaws

import android.content.Context
import android.util.Log
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONArray
import java.io.IOException

object UserDataHelper {

    private const val SUPABASE_URL = "https://wbstkukejdhsyohtuvht.supabase.co"
    private const val SUPABASE_ANON_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Indic3RrdWtlamRoc3lvaHR1dmh0Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3NjMyODgyMjEsImV4cCI6MjA3ODg2NDIyMX0.Gercr6z7Q7-d9VkSWv-7jjEAZ4IWDUHpF0W9D0TJGZo"

    /**
     * Fetch user's last order details from Supabase
     * Checks both travel orders and dermacare orders
     */
    fun fetchUserLastDetails(
        context: Context,
        userEmail: String,
        onSuccess: (phone: String?, location: String?) -> Unit,
        onFailure: () -> Unit
    ) {
        // First try travel orders
        fetchFromTable(
            tableName = "orders",
            emailColumn = "pawparent_name", // Adjust if you store email differently
            userEmail = userEmail,
            onSuccess = { phone, location ->
                if (phone != null) {
                    // Save to SharedPreferences for future use
                    val prefs = context.getSharedPreferences("mylopaws_prefs", Context.MODE_PRIVATE)
                    prefs.edit()
                        .putString("user_phone", phone)
                        .putString("last_location", location)
                        .apply()

                    onSuccess(phone, location)
                } else {
                    // Try dermacare orders
                    fetchFromTable(
                        tableName = "dermacare_orders",
                        emailColumn = "email",
                        userEmail = userEmail,
                        onSuccess = onSuccess,
                        onFailure = onFailure
                    )
                }
            },
            onFailure = {
                // Try dermacare orders
                fetchFromTable(
                    tableName = "dermacare_orders",
                    emailColumn = "email",
                    userEmail = userEmail,
                    onSuccess = onSuccess,
                    onFailure = onFailure
                )
            }
        )
    }

    private fun fetchFromTable(
        tableName: String,
        emailColumn: String,
        userEmail: String,
        onSuccess: (phone: String?, location: String?) -> Unit,
        onFailure: () -> Unit
    ) {
        val client = OkHttpClient()

        // Query: Get latest order for this email
        val url = "$SUPABASE_URL/rest/v1/$tableName?" +
                "$emailColumn=eq.$userEmail&" +
                "order=created_at.desc&" +
                "limit=1"

        val request = Request.Builder()
            .url(url)
            .addHeader("apikey", SUPABASE_ANON_KEY)
            .addHeader("Authorization", "Bearer $SUPABASE_ANON_KEY")
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Log.e("UserDataHelper", "Failed to fetch: ${e.message}")
                onFailure()
            }

            override fun onResponse(call: Call, response: Response) {
                try {
                    val body = response.body?.string()
                    if (response.isSuccessful && body != null) {
                        val jsonArray = JSONArray(body)

                        if (jsonArray.length() > 0) {
                            val order = jsonArray.getJSONObject(0)
                            val phone = order.optString("phone_number", null)
                            val location = when (tableName) {
                                "orders" -> order.optString("pickup_address", null)
                                "dermacare_orders" -> order.optString("location", null)
                                else -> null
                            }

                            Log.d("UserDataHelper", "Found data: phone=$phone, location=$location")
                            onSuccess(phone, location)
                        } else {
                            onFailure()
                        }
                    } else {
                        onFailure()
                    }
                } catch (e: Exception) {
                    Log.e("UserDataHelper", "Parse error: ${e.message}")
                    onFailure()
                }
                response.close()
            }
        })
    }
}