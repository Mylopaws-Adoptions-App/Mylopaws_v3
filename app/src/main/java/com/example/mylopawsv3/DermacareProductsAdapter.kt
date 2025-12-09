package com.mylopawsv3  // match your package

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide

class DermacareProductsAdapter(
    private val items: List<ProductItem>,
    private val onToggleSelected: (ProductItem) -> Unit,
    private val isSelected: (ProductItem) -> Boolean
) : RecyclerView.Adapter<DermacareProductsAdapter.ProductViewHolder>() {

    inner class ProductViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val image: ImageView = view.findViewById(R.id.productImage)
        val title: TextView = view.findViewById(R.id.productTitle)
        val subtitle: TextView = view.findViewById(R.id.productSubtitle)
        val addButton: TextView = view.findViewById(R.id.addPill)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.dermacare_product_layout, parent, false)
        return ProductViewHolder(view)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: ProductViewHolder, position: Int) {
        val item = items[position]

        holder.title.text = item.title
        holder.subtitle.text = item.subtitle

        Glide.with(holder.itemView.context)
            .load(item.imageUrl)
            .centerCrop()
            .into(holder.image)

        // Update +Add button state
        val selected = isSelected(item)
        if (selected) {
            holder.addButton.text = "Added"
            holder.addButton.alpha = 0.8f
        } else {
            holder.addButton.text = "+ Add"
            holder.addButton.alpha = 1f
        }

        holder.addButton.setOnClickListener {
            onToggleSelected(item)
        }

        // (Optional) tap anywhere on card to toggle
        holder.itemView.setOnClickListener {
            onToggleSelected(item)
        }
    }
}
