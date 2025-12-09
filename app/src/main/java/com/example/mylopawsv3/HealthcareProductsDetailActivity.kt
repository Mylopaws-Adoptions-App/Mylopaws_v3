package com.mylopawsv3

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.Serializable
import com.shopify.buy3.GraphClient
import com.shopify.buy3.GraphCall
import com.shopify.buy3.GraphError
import com.shopify.buy3.GraphResponse
import com.shopify.buy3.Storefront
import com.shopify.graphql.support.ID
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException



class HealthcareProductsDetailActivity : AppCompatActivity() {

    private lateinit var productImage: ImageView
    private lateinit var productTitle: TextView
    private lateinit var productDescription: TextView
    private lateinit var productPrice: TextView
    private lateinit var buyNowButton: TextView
    private lateinit var backButton: TextView
    private lateinit var progressBar: ProgressBar

    private lateinit var graphClient: GraphClient
    private lateinit var product: ShopifyProduct

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_product_detail)

        initViews()
        initShopifyClient()

        // Get product data from intent
        product = intent.getSerializableExtra("product") as? ShopifyProduct
            ?: run {
                Toast.makeText(this, "Product not found", Toast.LENGTH_SHORT).show()
                finish()
                return
            }

        displayProduct()
        setupClickListeners()
    }

    private fun initViews() {
        productImage = findViewById(R.id.productDetailImage)
        productTitle = findViewById(R.id.productDetailTitle)
        productDescription = findViewById(R.id.productDetailDescription)
        productPrice = findViewById(R.id.productDetailPrice)
        buyNowButton = findViewById(R.id.buyNowButton)
        backButton = findViewById(R.id.backButton)
        progressBar = findViewById(R.id.progressBar)
    }

    private fun initShopifyClient() {
        // Initialize Shopify GraphClient using AppConfig
        graphClient = GraphClient.build(
            this,
            AppConfig.SHOPIFY_DOMAIN,
            AppConfig.SHOPIFY_STOREFRONT_ACCESS_TOKEN
        )
    }

    private fun displayProduct() {
        // Set product details
        productTitle.text = product.title
        productDescription.text = product.description.ifEmpty { "No description available" }
        productPrice.text = "${product.currencyCode} ${product.price}"

        // Load product image
        if (!product.imageUrl.isNullOrEmpty()) {
            Glide.with(this)
                .load(product.imageUrl)
                .centerCrop()
                .placeholder(R.drawable.ic_launcher_background)
                .into(productImage)
        } else {
            productImage.setImageResource(R.drawable.ic_launcher_background)
        }

        // Handle out of stock products
        if (!product.availableForSale) {
            buyNowButton.text = "Out of Stock"
            buyNowButton.isEnabled = false
            buyNowButton.alpha = 0.5f
            buyNowButton.setBackgroundColor(android.graphics.Color.parseColor("#999999"))
        }
    }

    private fun setupClickListeners() {
        backButton.setOnClickListener {
            finish()
        }

        buyNowButton.setOnClickListener {
            if (product.availableForSale) {
                createCheckoutAndBuy()
            }
        }
    }

    private fun createCheckoutAndBuy() {
        // Show loading state
        progressBar.visibility = View.VISIBLE
        buyNowButton.isEnabled = false
        buyNowButton.text = "Processing..."

        // Here I assume you already have product.variantId as a String that is the GraphQL ID
        // e.g. "Z2lkOi8vc2hvcGlmeS9Qcm9kdWN0VmFyaWFudC80MDIwOTc1NjQzMA=="
        val variantGraphQlId = product.variantId  // adjust this to whatever field you use

        createCheckout(variantGraphQlId) { checkoutUrl, error ->
            runOnUiThread {
                progressBar.visibility = View.GONE
                buyNowButton.isEnabled = true
                buyNowButton.text = "Buy Now"

                if (error != null) {
                    Toast.makeText(
                        this,
                        "Failed to create checkout: ${error.message}",
                        Toast.LENGTH_LONG
                    ).show()
                    Log.e("ProductDetail", "Checkout error", error)
                    return@runOnUiThread
                }

                if (checkoutUrl.isNullOrEmpty()) {
                    Toast.makeText(
                        this,
                        "Failed to get checkout URL",
                        Toast.LENGTH_LONG
                    ).show()
                    return@runOnUiThread
                }

                // Open Shopify checkout in browser / Chrome Custom Tab
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(checkoutUrl))
                startActivity(intent)
            }
        }
    }

    private fun createCheckout(
        variantGraphQlId: String,
        callback: (checkoutUrl: String?, error: Exception?) -> Unit
    ) {
        // Build the checkout input
        val checkoutInput = Storefront.CheckoutCreateInput()
            .setLineItemsInput(
                Input.value(
                    listOf(
                        // quantity = 1, variant ID
                        Storefront.CheckoutLineItemInput(
                            1,
                            ID(variantGraphQlId)
                        )
                    )
                )
            )

        // Build the mutation
        val mutation = Storefront.mutation { mutationQuery ->
            mutationQuery.checkoutCreate(checkoutInput) { payloadQuery ->
                payloadQuery
                    .checkout { checkoutQuery ->
                        checkoutQuery.webUrl()
                    }
                    .checkoutUserErrors { errorQuery ->
                        errorQuery.field().message()
                    }
            }
        }

        // Execute using the *new* GraphCallResult API
        graphClient.mutateGraph(mutation).enqueue { result ->
            when (result) {
                is GraphCallResult.Success -> {
                    val response = result.response

                    // GraphQL errors (top-level)
                    val errors = response.errors
                    if (errors.isNotEmpty()) {
                        callback(
                            null,
                            Exception(errors.first().message())
                        )
                        return@enqueue
                    }

                    // Mutation-level user errors
                    val userErrors = response.data
                        ?.checkoutCreate
                        ?.checkoutUserErrors
                        ?.map { it.message }

                    if (!userErrors.isNullOrEmpty()) {
                        callback(
                            null,
                            Exception(userErrors.first())
                        )
                        return@enqueue
                    }

                    val webUrl = response.data
                        ?.checkoutCreate
                        ?.checkout
                        ?.webUrl

                    if (webUrl.isNullOrEmpty()) {
                        callback(null, Exception("Checkout URL is null"))
                    } else {
                        callback(webUrl, null)
                    }
                }

                is GraphCallResult.Failure -> {
                    callback(
                        null,
                        Exception(result.error.message ?: "Unknown Shopify error")
                    )
                }
            }
        }
    }