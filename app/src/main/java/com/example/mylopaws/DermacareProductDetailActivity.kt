package com.mylopaws

import android.content.Intent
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
    private var currentProductId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dermacare_detail)

        // Get product data from intent
        currentProductId = intent.getStringExtra("PRODUCT_ID")
        val productTitleStr = intent.getStringExtra("PRODUCT_TITLE")
        val productSubtitleStr = intent.getStringExtra("PRODUCT_SUBTITLE")
        val productImageUrl = intent.getStringExtra("PRODUCT_IMAGE_URL")

        // Initialize views
        backButton = findViewById(R.id.backButton)
        productImage = findViewById(R.id.productDetailImage)
        productTitle = findViewById(R.id.productDetailTitle)
        productSubtitle = findViewById(R.id.productDetailSubtitle)
        productPrice = findViewById(R.id.productDetailPrice)
        productRating = findViewById(R.id.productDetailRating)
        productDescription = findViewById(R.id.productDetailDescription)
        includesRecycler = findViewById(R.id.includesRecycler)
        addButton = findViewById(R.id.addToCartButton)
        quantityText = findViewById(R.id.quantityText)
        minusButton = findViewById(R.id.minusButton)
        plusButton = findViewById(R.id.plusButton)

        // Set product data
        productTitle.text = productTitleStr
        productSubtitle.text = productSubtitleStr

        if (productImageUrl != null) {
            Glide.with(this)
                .load(productImageUrl)
                .centerCrop()
                .into(productImage)
        }

        // Set product-specific details based on ID
        setProductDetails(currentProductId)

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

        // Add to cart - return result to parent activity
        addButton.setOnClickListener {
            val resultIntent = Intent().apply {
                putExtra("PRODUCT_ID", currentProductId)
                putExtra("QUANTITY", quantity)
            }
            setResult(RESULT_OK, resultIntent)

            Toast.makeText(
                this,
                "Added $quantity x $productTitleStr to cart",
                Toast.LENGTH_SHORT
            ).show()
            finish()
        }
    }

    private fun setProductDetails(productId: String?) {
        when (productId) {
            "full_service" -> {
                productPrice.text = "₹1,500"
                productRating.text = "4.9"
                productDescription.text = "Complete grooming package including bath, haircut, nail trimming, ear cleaning, and teeth brushing. Our professional stylists provide full-service care to keep your pet looking and feeling their best."

                val includes = listOf(
                    "Premium bath with medicated shampoo",
                    "Professional haircut and styling",
                    "Nail trimming and filing",
                    "Ear cleaning and hygiene",
                    "Teeth brushing",
                    "Paw pad care and massage"
                )
                setupIncludesList(includes)
            }
            "minor_service" -> {
                productPrice.text = "₹1,300"
                productRating.text = "4.8"
                productDescription.text = "Essential grooming service including bath, basic trimming, and nail care. Perfect for regular maintenance of your pet's hygiene and appearance."

                val includes = listOf(
                    "Bath with quality shampoo",
                    "Basic trimming",
                    "Nail clipping",
                    "Ear cleaning",
                    "Brush out"
                )
                setupIncludesList(includes)
            }
            "spa_bath" -> {
                productPrice.text = "₹750"
                productRating.text = "4.7"
                productDescription.text = "Luxurious spa bath experience for your pet with premium products and gentle massage. Includes thorough cleaning and conditioning to leave your pet's coat soft and shiny."

                val includes = listOf(
                    "Premium spa shampoo",
                    "Deep conditioning treatment",
                    "Relaxing massage",
                    "Complete rinse and blow dry",
                    "Brush and de-shed"
                )
                setupIncludesList(includes)
            }
            "medicated_bath" -> {
                productPrice.text = "₹1000"
                productRating.text = "4.8"
                productDescription.text = "Therapeutic medicated bath treatment for pets with skin conditions. Uses veterinary-approved medicated solutions to treat and soothe various skin issues while providing deep cleansing."

                val includes = listOf(
                    "Veterinary-approved formula",
                    "Treatment for skin conditions",
                    "Anti-fungal and antibacterial",
                    "Soothing and healing",
                    "Professional application"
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