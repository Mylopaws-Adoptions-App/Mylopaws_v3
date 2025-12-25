package com.mylopaws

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

    inner class ProductViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val image: ImageView = view.findViewById(R.id.productImage)
        val title: TextView = view.findViewById(R.id.productTitle)
        val subtitle: TextView = view.findViewById(R.id.productSubtitle)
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

        Glide.with(holder.itemView.context)
            .load(item.imageUrl)
            .centerCrop()
            .into(holder.image)

        // Update add button and quantity badge
        if (quantity > 0) {
            holder.addButton.text = "Added"
            holder.addButton.alpha = 0.8f
            holder.quantityBadge.visibility = View.VISIBLE
            holder.quantityBadge.text = "+$quantity"
        } else {
            holder.addButton.text = "+ Add"
            holder.addButton.alpha = 1f
            holder.quantityBadge.visibility = View.GONE
        }

        holder.addButton.setOnClickListener {
            onAddItem(item)
        }

        // Click card to view details
        holder.itemView.setOnClickListener {
            val context = holder.itemView.context
            val intent = android.content.Intent(context, DermacareProductDetailActivity::class.java).apply {
                putExtra("PRODUCT_ID", item.id)
                putExtra("PRODUCT_TITLE", item.title)
                putExtra("PRODUCT_SUBTITLE", item.subtitle)
                putExtra("PRODUCT_IMAGE_URL", item.imageUrl)
            }
            context.startActivity(intent)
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