package com.mylopaws

import android.app.Activity
import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide

class DermacareProductsAdapter(
    private val items: List<ProductItem>,
    private val onAddItem: (ProductItem) -> Unit,
    private val onRemoveItem: (ProductItem) -> Unit,
    private val getItemCount: (ProductItem) -> Int
) : RecyclerView.Adapter<DermacareProductsAdapter.ProductViewHolder>() {

    companion object {
        const val DETAIL_REQUEST_CODE = 2002
    }

    inner class ProductViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val image: ImageView = view.findViewById(R.id.productImage)
        val title: TextView = view.findViewById(R.id.productTitle)
        val subtitle: TextView = view.findViewById(R.id.productSubtitle)
        val description: TextView = view.findViewById(R.id.productDescription)
        val rating: TextView = view.findViewById(R.id.productRating)
        val bestsellerBadge: TextView = view.findViewById(R.id.bestsellerBadge)
        val brandBadge: TextView = view.findViewById(R.id.brandBadge)
        val addButton: TextView = view.findViewById(R.id.addPill)
        val quantityBadge: TextView = view.findViewById(R.id.quantityBadge)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.dermacare_product_layout, parent, false)
        return ProductViewHolder(view)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: ProductViewHolder, position: Int) {
        val item = items[position]
        val quantity = getItemCount(item)

        holder.title.text = item.title
        holder.subtitle.text = item.subtitle

        // Set description based on service type
        val description = when(item.id) {
            "full_service" -> "Complete grooming package including bath, haircut, and nail care"
            "minor_service" -> "Essential grooming with bath and basic trimming"
            "spa_bath" -> "Luxurious spa bath with premium products"
            "medicated_bath" -> "Therapeutic medicated bath for skin conditions"
            else -> "Premium pet care service"
        }
        holder.description.text = description

        // Set rating
        val ratingText = when(item.id) {
            "full_service" -> "⭐ 4.9"
            "minor_service" -> "⭐ 4.8"
            "spa_bath" -> "⭐ 4.7"
            "medicated_bath" -> "⭐ 4.8"
            else -> "⭐ 4.5"
        }
        holder.rating.text = ratingText

        // Hide bestseller badge
        holder.bestsellerBadge.visibility = View.GONE

        Glide.with(holder.itemView.context)
            .load(item.imageUrl)
            .centerCrop()
            .into(holder.image)

        // Update add button and quantity badge
        if (quantity > 0) {
            holder.addButton.text = "Added ✓"
            holder.addButton.alpha = 0.8f
            holder.quantityBadge.visibility = View.VISIBLE
            holder.quantityBadge.text = "+$quantity"
        } else {
            holder.addButton.text = "Add"
            holder.addButton.alpha = 1f
            holder.quantityBadge.visibility = View.GONE
        }

        holder.addButton.setOnClickListener {
            onAddItem(item)
        }

        // Click card to view details
        holder.itemView.setOnClickListener {
            val context = holder.itemView.context
            if (context is Activity) {
                val intent = Intent(context, DermacareProductDetailActivity::class.java).apply {
                    putExtra("PRODUCT_ID", item.id)
                    putExtra("PRODUCT_TITLE", item.title)
                    putExtra("PRODUCT_SUBTITLE", item.subtitle)
                    putExtra("PRODUCT_IMAGE_URL", item.imageUrl)
                }
                context.startActivityForResult(intent, DETAIL_REQUEST_CODE)
            }
        }

        // Long click to remove
        holder.itemView.setOnLongClickListener {
            if (quantity > 0) {
                onRemoveItem(item)
            }
            true
        }
    }
}