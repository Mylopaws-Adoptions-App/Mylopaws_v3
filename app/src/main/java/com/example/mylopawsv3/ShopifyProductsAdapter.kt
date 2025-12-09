package com.mylopawsv3

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import java.io.Serializable

class ShopifyProductsAdapter(
    private val products: List<ShopifyProduct>,
    private val onProductClick: (ShopifyProduct) -> Unit,
    private val onAddToCart: (ShopifyProduct) -> Unit
) : RecyclerView.Adapter<ShopifyProductsAdapter.ProductViewHolder>() {

    inner class ProductViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val productImage: ImageView = view.findViewById(R.id.productImage)
        val productTitle: TextView = view.findViewById(R.id.productTitle)
        val productDescription: TextView = view.findViewById(R.id.productDescription)
        val productPrice: TextView = view.findViewById(R.id.productPrice)
        val addToCartButton: TextView = view.findViewById(R.id.addToCartButton)
        val availabilityBadge: TextView = view.findViewById(R.id.availabilityBadge)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.activity_product_detail, parent, false)
        return ProductViewHolder(view)
    }

    override fun getItemCount(): Int = products.size

    override fun onBindViewHolder(holder: ProductViewHolder, position: Int) {
        val product = products[position]

        holder.productTitle.text = product.title

        // Truncate description to 100 characters
        holder.productDescription.text = if (product.description.length > 100) {
            product.description.take(100) + "..."
        } else {
            product.description
        }

        holder.productPrice.text = "${product.currencyCode} ${product.price}"

        // Load product image with Glide
        if (!product.imageUrl.isNullOrEmpty()) {
            Glide.with(holder.itemView.context)
                .load(product.imageUrl)
                .centerCrop()
                .placeholder(R.drawable.ic_launcher_background)
                .into(holder.productImage)
        } else {
            // Set a default placeholder if no image
            holder.productImage.setImageResource(R.drawable.ic_launcher_background)
        }

        // Set availability badge and button state
        if (product.availableForSale) {
            holder.availabilityBadge.text = "In Stock"
            holder.availabilityBadge.setBackgroundColor(
                android.graphics.Color.parseColor("#4CAF50")
            )
            holder.addToCartButton.isEnabled = true
            holder.addToCartButton.alpha = 1f
            holder.addToCartButton.text = "Add to Cart"
        } else {
            holder.availabilityBadge.text = "Out of Stock"
            holder.availabilityBadge.setBackgroundColor(
                android.graphics.Color.parseColor("#F44336")
            )
            holder.addToCartButton.isEnabled = false
            holder.addToCartButton.alpha = 0.5f
            holder.addToCartButton.text = "Unavailable"
        }

        // Click on entire card opens product details
        holder.itemView.setOnClickListener {
            onProductClick(product)
        }

        // Click on "Add to Cart" button
        holder.addToCartButton.setOnClickListener {
            if (product.availableForSale) {
                onAddToCart(product)
            }
        }
    }
}