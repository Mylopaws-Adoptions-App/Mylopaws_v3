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
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.shopify.buy3.GraphClient
import com.shopify.buy3.GraphCall
import com.shopify.buy3.Storefront
import com.shopify.graphql.support.ID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext


class HealthcareShopifyActivity : AppCompatActivity() {

    private lateinit var productsRecycler: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var emptyStateText: TextView
    private lateinit var headerImage: ImageView
    private lateinit var customerNameText: TextView
    private lateinit var customerEmailText: TextView
    private lateinit var customerPhoneText: TextView
    private lateinit var tabAssistant: TextView
    private lateinit var tabHealthcare: TextView

    private lateinit var graphClient: GraphClient
    private val productsList = mutableListOf<ShopifyProduct>()
    private lateinit var adapter: ShopifyProductsAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_products)

        initViews()
        setupTabs()
        loadUserInfo()
        initShopifyClient()
        setupRecyclerView()
        loadProducts()
    }

    private fun initViews() {
        productsRecycler = findViewById(R.id.productsRecycler)
        progressBar = findViewById(R.id.progressBar)
        emptyStateText = findViewById(R.id.emptyStateText)
        headerImage = findViewById(R.id.headerImage)
        customerNameText = findViewById(R.id.customerNameText)
        customerEmailText = findViewById(R.id.customerEmailText)
        customerPhoneText = findViewById(R.id.customerPhoneText)
        tabAssistant = findViewById(R.id.tabAssistant)
        tabHealthcare = findViewById(R.id.tabHealthcare)
    }

    private fun setupTabs() {
        // Highlight current tab
        tabAssistant.setTextColor(android.graphics.Color.parseColor("#808080"))
        tabHealthcare.setTextColor(android.graphics.Color.parseColor("#691a47"))

        tabAssistant.setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }

        tabHealthcare.setOnClickListener {
            // Already on this screen
        }
    }

    private fun loadUserInfo() {
        // Load user info from SharedPreferences (saved after Auth0 login)
        val prefs = getSharedPreferences("mylopaws_prefs", MODE_PRIVATE)
        val customerName = prefs.getString("user_name", "Mylopaws Parent") ?: "Mylopaws Parent"
        val customerEmail = prefs.getString("user_email", "hello@example.com") ?: "hello@example.com"
        val customerPhone = prefs.getString("user_phone", "+91-XXXXXXXXXX") ?: "+91-XXXXXXXXXX"

        customerNameText.text = customerName
        customerEmailText.text = customerEmail
        customerPhoneText.text = customerPhone

        // Load header image
        val headerImageUrl = "https://wbstkukejdhsyohtuvht.supabase.co/storage/v1/object/public/Adoptions%20Assistant/app_top_header_1.png"
        Glide.with(this)
            .load(headerImageUrl)
            .centerCrop()
            .into(headerImage)
    }

    private fun initShopifyClient() {
        // Initialize Shopify GraphClient using AppConfig
        graphClient = GraphClient.build(
            this,
            AppConfig."shopwithshy.myshopify.com",
            AppConfig."8768ccf79e514312bf8a4d866b1001a0"
        )
    }

    private fun setupRecyclerView() {
        adapter = ShopifyProductsAdapter(
            products = productsList,
            onProductClick = { product -> showProductDetails(product) },
            onAddToCart = { product -> addToCart(product) }
        )

        productsRecycler.layoutManager = LinearLayoutManager(this)
        productsRecycler.adapter = adapter
    }

    private fun loadProducts() {
        // Show loading state
        progressBar.visibility = View.VISIBLE
        emptyStateText.visibility = View.GONE
        productsRecycler.visibility = View.GONE

        lifecycleScope.launch {
            try {
                val products = fetchProductsFromShopify()

                withContext(Dispatchers.Main) {
                    progressBar.visibility = View.GONE

                    if (products.isEmpty()) {
                        emptyStateText.visibility = View.VISIBLE
                        emptyStateText.text = "No products available at the moment"
                    } else {
                        productsRecycler.visibility = View.VISIBLE
                        productsList.clear()
                        productsList.addAll(products)
                        adapter.notifyDataSetChanged()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    progressBar.visibility = View.GONE
                    emptyStateText.visibility = View.VISIBLE
                    emptyStateText.text = "Error loading products. Please try again."
                    Log.e("ShopifyError", "Failed to load products", e)

                    Toast.makeText(
                        this@HealthcareShopifyActivity,
                        "Failed to load products: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private suspend fun fetchProductsFromShopify(): List<ShopifyProduct> = withContext(Dispatchers.IO) {
        val products = mutableListOf<ShopifyProduct>()

        // Build GraphQL query to fetch products
        val query = Storefront.query { root ->
            root.products({ args -> args.first(20) }) { connection ->
                connection.edges { edge ->
                    edge.node { product ->
                        product
                            .id()
                            .title()
                            .description()
                            .images({ args -> args.first(1) }) { images ->
                                images.edges { imageEdge ->
                                    imageEdge.node { image ->
                                        image.url()
                                    }
                                }
                            }
                            .variants({ args -> args.first(1) }) { variants ->
                                variants.edges { variantEdge ->
                                    variantEdge.node { variant ->
                                        variant
                                            .id()
                                            .price { price ->
                                                price.amount().currencyCode()
                                            }
                                            .availableForSale()
                                    }
                                }
                            }
                    }
                }
            }
        }

        try {
            // Execute GraphQL query
            val response = graphClient.queryGraph(query).execute()

            // Check for GraphQL errors
            if (response.hasErrors()) {
                val errors = response.errors.joinToString(separator = ", ") { it.message() }
                throw Exception("GraphQL errors: $errors")
            }

            // Parse products from response
            response.data?.products?.edges?.forEach { edge ->
                val productNode = edge.node
                val firstVariant = productNode.variants.edges.firstOrNull()?.node
                val firstImage = productNode.images.edges.firstOrNull()?.node

                if (firstVariant != null) {
                    products.add(
                        ShopifyProduct(
                            id = productNode.id.toString(),
                            title = productNode.title,
                            description = productNode.description ?: "",
                            imageUrl = firstImage?.url,
                            price = firstVariant.price.amount.toString(),
                            currencyCode = firstVariant.price.currencyCode.toString(),
                            variantId = firstVariant.id.toString(),
                            availableForSale = firstVariant.availableForSale
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Log.e("ShopifyError", "Error fetching products", e)
            throw e
        }

        products
    }

    private fun showProductDetails(product: ShopifyProduct) {
        val intent = Intent(this, ProductDetailActivity::class.java)
        intent.putExtra("product", product)
        startActivity(intent)
    }

    private fun addToCart(product: ShopifyProduct) {
        // Show loading
        progressBar.visibility = View.VISIBLE

        lifecycleScope.launch {
            try {
                val checkoutUrl = createCheckoutWithProduct(product)

                withContext(Dispatchers.Main) {
                    progressBar.visibility = View.GONE

                    // Open Shopify checkout in browser
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(checkoutUrl))
                    startActivity(intent)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    progressBar.visibility = View.GONE
                    Toast.makeText(
                        this@HealthcareShopifyActivity,
                        "Failed to add to cart: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                    Log.e("ShopifyError", "Failed to create checkout", e)
                }
            }
        }
    }

    private suspend fun createCheckoutWithProduct(product: ShopifyProduct): String = withContext(Dispatchers.IO) {
        // Create checkout input with the product
        val input = Storefront.CheckoutCreateInput().apply {
            lineItems = listOf(
                Storefront.CheckoutLineItemInput(product.variantId, 1)
            )
        }

        // Build GraphQL mutation to create checkout
        val mutation = Storefront.mutation { root ->
            root.checkoutCreate(input) { payload ->
                payload.checkout { checkout ->
                    checkout.webUrl()
                }
                payload.checkoutUserErrors { error ->
                    error.field().message()
                }
            }
        }

        // Execute mutation
        val response = graphClient.mutateGraph(mutation).execute()

        // Check for errors
        if (response.hasErrors()) {
            throw Exception(response.errors.joinToString { it.message() })
        }

        val checkoutErrors = response.data?.checkoutCreate?.checkoutUserErrors
        if (checkoutErrors?.isNotEmpty() == true) {
            throw Exception(checkoutErrors.joinToString { it.message })
        }

        // Return checkout URL
        response.data?.checkoutCreate?.checkout?.webUrl
            ?: throw Exception("Failed to create checkout")
    }
}