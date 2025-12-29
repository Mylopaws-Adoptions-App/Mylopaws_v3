package com.mylopaws

import com.google.android.libraries.places.api.model.Place

/**
 * Helper object to generate Google Maps links from Place objects
 */
object MapsLinkHelper {

    /**
     * Generate Google Maps link from Place object
     * Uses coordinates if available, otherwise uses place ID
     *
     * Examples:
     * - With coordinates: https://www.google.com/maps/search/?api=1&query=12.9716,77.5946
     * - With place ID: https://www.google.com/maps/place/?q=place_id:ChIJN1t_tDeuEmsRUsoyG83frY4
     */
    fun generateMapsLink(place: Place?): String? {
        if (place == null) return null

        // Prefer coordinates (more accurate)
        val latLng = place.latLng
        if (latLng != null) {
            return "https://www.google.com/maps/search/?api=1&query=${latLng.latitude},${latLng.longitude}"
        }

        // Fallback to place ID
        val placeId = place.id
        if (placeId != null) {
            return "https://www.google.com/maps/place/?q=place_id:$placeId"
        }

        // Last resort: use address for search
        val address = place.address
        if (address != null) {
            val encodedAddress = java.net.URLEncoder.encode(address, "UTF-8")
            return "https://www.google.com/maps/search/?api=1&query=$encodedAddress"
        }

        return null
    }

    /**
     * Generate Google Maps link from coordinates
     */
    fun generateMapsLink(latitude: Double, longitude: Double): String {
        return "https://www.google.com/maps/search/?api=1&query=$latitude,$longitude"
    }

    /**
     * Generate Google Maps directions link from pickup to drop location
     */
    fun generateDirectionsLink(fromPlace: Place?, toPlace: Place?): String? {
        val fromLatLng = fromPlace?.latLng ?: return null
        val toLatLng = toPlace?.latLng ?: return null

        return "https://www.google.com/maps/dir/?api=1" +
                "&origin=${fromLatLng.latitude},${fromLatLng.longitude}" +
                "&destination=${toLatLng.latitude},${toLatLng.longitude}" +
                "&travelmode=driving"
    }
}