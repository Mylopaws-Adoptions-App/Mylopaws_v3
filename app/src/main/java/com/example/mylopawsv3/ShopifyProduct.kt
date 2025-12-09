// file: app/src/main/java/com/mylopawsv3/ShopifyProduct.kt
package com.mylopawsv3

import java.io.Serializable

data class ShopifyProduct(
    val title: String,
    val description: String,
    val subtitle: String?,
    val imageUrl: String?,
    val price: String,
    val currencyCode: String,
    val availableForSale: Boolean,
    val variantId: String   // Shopify variant ID, as String
) : Serializable
