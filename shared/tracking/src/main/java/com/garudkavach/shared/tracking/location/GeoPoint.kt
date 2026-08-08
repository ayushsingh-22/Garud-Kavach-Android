package com.garudkavach.shared.tracking.location

/** Plain lat/lng pair — kept independent of any Maps SDK type so `shared:tracking` stays lightweight. */
data class GeoPoint(val lat: Double, val lng: Double)
