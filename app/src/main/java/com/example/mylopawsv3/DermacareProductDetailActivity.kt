package com.mylopaws

import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide

class DermacareProductDetailActivity : AppCompatActivity() {

    private lateinit var backButton: ImageView
    private lateinit var productImage: ImageView
    private lateinit var productTitle: TextView
    private lateinit var productSubtitle: TextView
    private lateinit var productPrice: TextView
    private lateinit var productRating: TextView
    private lateinit var productDescription: TextView
    private lateinit var includesRecycler: androidx.recyclerview.widget.RecyclerView
    private lateinit var addButton: TextView
    private lateinit var quantityText: TextView
    private lateinit var minusButton: TextView
    private lateinit var plusButton: TextView

    private var quantity = 1
    private var productItem: ProductItem? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dermacare_detail)

        // Get product data from intent
        val productId = intent.getStringExtra("PRODUCT_ID")
        val productTitle = intent.getStringExtra("PRODUCT_TITLE")
        val productSubtitle = intent.getStringExtra("PRODUCT_SUBTITLE")
        val productImageUrl = intent.getStringExtra("PRODUCT_IMAGE_URL")

        // Initialize views
        backButton = findViewById(R.id.backButton)
        productImage = findViewById(R.id.productDetailImage)
        this.productTitle = findViewById(R.id.productDetailTitle)
        this.productSubtitle = findViewById(R.id.productDetailSubtitle)
        productPrice = findViewById(R.id.productDetailPrice)
        productRating = findViewById(R.id.productDetailRating)
        productDescription = findViewById(R.id.productDetailDescription)
        includesRecycler = findViewById(R.id.includesRecycler)
        addButton = findViewById(R.id.addToCartButton)
        quantityText = findViewById(R.id.quantityText)
        minusButton = findViewById(R.id.minusButton)
        plusButton = findViewById(R.id.plusButton)

        // Set product data
        this.productTitle.text = productTitle
        this.productSubtitle.text = productSubtitle

        if (productImageUrl != null) {
            Glide.with(this)
                .load(productImageUrl)
                .centerCrop()
                .into(productImage)
        }

        // Set product-specific details based on ID
        setProductDetails(productId)

        // Back button
        backButton.setOnClickListener {
            finish()
        }

        // Quantity controls
        minusButton.setOnClickListener {
            if (quantity > 1) {
                quantity--
                quantityText.text = quantity.toString()
            }
        }

        plusButton.setOnClickListener {
            if (quantity < 10) {
                quantity++
                quantityText.text = quantity.toString()
            }
        }

        // Add to cart
        addButton.setOnClickListener {
            Toast.makeText(
                this,
                "Added $quantity x $productTitle to cart",
                Toast.LENGTH_SHORT
            ).show()
            finish()
        }
    }

    private fun setProductDetails(productId: String?) {
        when (productId) {
            "shampoo" -> {
                productPrice.text = "₹350"
                productRating.text = "4.8"
                productDescription.text = "Premium pet shampoo service using high-quality, pet-safe products. Our gentle formula cleanses thoroughly while maintaining your pet's natural skin oils, leaving their coat soft, shiny, and smelling fresh."

                val includes = listOf(
                    "Medicated or regular shampoo",
                    "Conditioner treatment",
                    "Gentle massage",
                    "Complete rinse and dry",
                    "Brush out"
                )
                setupIncludesList(includes)
            }
            "pet_cab" -> {
                productPrice.text = "₹500"
                productRating.text = "4.9"
                productDescription.text = "Safe and comfortable pet transportation service with trained handlers. We ensure your furry friend travels stress-free with proper ventilation, safety measures, and care throughout the journey."

                val includes = listOf(
                    "Door-to-door service",
                    "Trained pet handler",
                    "Climate controlled vehicle",
                    "Safety harness/crate",
                    "Real-time tracking"
                )
                setupIncludesList(includes)
            }
            "vaccination" -> {
                productPrice.text = "₹800"
                productRating.text = "4.7"
                productDescription.text = "Complete vaccination service by certified veterinarians. We follow proper immunization schedules and use high-quality vaccines to protect your pet from common diseases and ensure their long-term health."

                val includes = listOf(
                    "Vet consultation",
                    "Age-appropriate vaccine",
                    "Health check-up",
                    "Vaccination certificate",
                    "Follow-up reminders"
                )
                setupIncludesList(includes)
            }
            "grooming" -> {
                productPrice.text = "₹1200"
                productRating.text = "4.9"
                productDescription.text = "Full grooming session by professional pet stylists. We provide comprehensive care including bathing, trimming, nail care, and styling to keep your pet looking and feeling their best."

                val includes = listOf(
                    "Bath with premium shampoo",
                    "Hair cut and styling",
                    "Nail trimming and filing",
                    "Ear cleaning",
                    "Teeth brushing",
                    "Paw pad care"
                )
                setupIncludesList(includes)
            }
        }
    }

    private fun setupIncludesList(includes: List<String>) {
        includesRecycler.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(this)
        includesRecycler.adapter = IncludesAdapter(includes)
    }
}

// Adapter for "What's Included" list
class IncludesAdapter(private val items: List<String>) :
    androidx.recyclerview.widget.RecyclerView.Adapter<IncludesAdapter.ViewHolder>() {

    class ViewHolder(view: android.view.View) : androidx.recyclerview.widget.RecyclerView.ViewHolder(view) {
        val includeText: TextView = view.findViewById(R.id.includeItemText)
        val checkIcon: ImageView = view.findViewById(R.id.includeCheckIcon)
    }

    override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): ViewHolder {
        val view = android.view.LayoutInflater.from(parent.context)
            .inflate(R.layout.item_include, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.includeText.text = items[position]
    }

    override fun getItemCount() = items.size
}