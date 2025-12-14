package com.mylopawsv3   // match your app package

import android.content.Intent
import android.net.Uri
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

class DermacareProductsActivity : AppCompatActivity() {

    private lateinit var productsRecycler: RecyclerView
    private lateinit var enquireBar: LinearLayout
    private lateinit var enquireButton: TextView
    private lateinit var headerImage: ImageView
    private lateinit var customerNameText: TextView
    private lateinit var customerEmailText: TextView
    private lateinit var customerPhoneText: TextView

    private lateinit var tabAssistant: TextView
    private lateinit var tabTravel: TextView
    private lateinit var tabDermacare: TextView

    // track selected products
    private val selectedItems = mutableSetOf<ProductItem>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.dermacare_product_screen_layout)

        // find views
        productsRecycler = findViewById(R.id.productsRecycler)
        enquireBar = findViewById(R.id.enquireBar)
        enquireButton = findViewById(R.id.enquireButton)
        headerImage = findViewById(R.id.headerImage)
        customerNameText = findViewById(R.id.customerNameText)
        customerEmailText = findViewById(R.id.customerEmailText)
        customerPhoneText = findViewById(R.id.customerPhoneText)
        tabAssistant = findViewById(R.id.tabAssistant)
        tabDermacare = findViewById(R.id.tabDermacare)

        // highlight current tab
        tabAssistant.setTextColor(android.graphics.Color.parseColor("#808080"))
        tabTravel.setTextColor(android.graphics.Color.parseColor("#808080"))
        tabDermacare.setTextColor(android.graphics.Color.parseColor("#691a47"))

        tabAssistant.setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java))
        }

        tabTravel.setOnClickListener {
            startActivity(Intent(this, ProductsActivity::class.java))
        }

        tabDermacare.setOnClickListener {
            // already here
        }

        // TODO: pull from Auth0 user profile later
        val customerName = "Mylopaws Parent"
        val customerEmail = "hello@example.com"
        val customerPhone = "+91-XXXXXXXXXX"

        customerNameText.text = customerName
        customerEmailText.text = customerEmail
        customerPhoneText.text = customerPhone

        // header from Supabase
        val headerImageUrl =
            "https://wbstkukejdhsyohtuvht.supabase.co/storage/v1/object/public/Adoptions%20Assistant/app_top_header_1.png"

        Glide.with(this)
            .load(headerImageUrl)
            .centerCrop()
            .into(headerImage)

        // products from Supabase
        val products = listOf(
            ProductItem(
                id = "shampoo",
                title = "Shampoos",
                subtitle = "Trusted Brands",
                imageUrl = "https://wbstkukejdhsyohtuvht.supabase.co/storage/v1/object/public/Adoptions%20Assistant/3.png"
            ),
            ProductItem(
                id = "pet_cab",
                title = "Pet Cabs",
                subtitle = "Mylopaws",
                imageUrl = "https://wbstkukejdhsyohtuvht.supabase.co/storage/v1/object/public/Adoptions%20Assistant/5.png"
            ),
            ProductItem(
                id = "vaccination",
                title = "Vaccinations",
                subtitle = "Trusted Vet",
                imageUrl = "https://wbstkukejdhsyohtuvht.supabase.co/storage/v1/object/public/Adoptions%20Assistant/1.png"
            ),
            ProductItem(
                id = "grooming",
                title = "Grooming",
                subtitle = "Mylopaws",
                imageUrl = "https://wbstkukejdhsyohtuvht.supabase.co/storage/v1/object/public/Adoptions%20Assistant/2.png"
            )
        )

        productsRecycler.layoutManager = GridLayoutManager(this, 2)
        productsRecycler.adapter = DermacareProductsAdapter(
            items = products,
            onToggleSelected = { item ->
                if (selectedItems.contains(item)) {
                    selectedItems.remove(item)
                } else {
                    selectedItems.add(item)
                }
                updateEnquireBarVisibility()
            },
            isSelected = { item -> selectedItems.contains(item) }
        )

        enquireButton.setOnClickListener {
            if (selectedItems.isEmpty()) {
                Toast.makeText(this, "Please add at least one product.", Toast.LENGTH_SHORT).show()
            } else {
                sendWhatsAppEnquiry(
                    customerName = customerName,
                    customerPhone = customerPhone,
                    selected = selectedItems.toList()
                )
            }
        }

        // initial state
        updateEnquireBarVisibility()
    }

    private fun updateEnquireBarVisibility() {
        enquireBar.visibility = if (selectedItems.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun sendWhatsAppEnquiry(
        customerName: String,
        customerPhone: String,
        selected: List<ProductItem>
    ) {
        val productsList = selected.joinToString(separator = ", ") { it.title }

        val message = """
            This customer $customerName with phone number $customerPhone has requested for the following product(s)/service(s): $productsList.
            Please contact them from the dedicated Mylopaws number: +91 9148935441.
        """.trimIndent()

        try {
            val encoded = Uri.encode(message)
            val uri = Uri.parse("https://wa.me/919148935441?text=$encoded")
            val intent = Intent(Intent.ACTION_VIEW, uri)
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "WhatsApp not available on this device.", Toast.LENGTH_LONG).show()
        }
    }
}