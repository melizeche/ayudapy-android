package org.ayudapy.api

import com.squareup.moshi.Json

data class DonationCenters(
    var type: String,
    var features: List<DonationCenterFeature>
)

data class DonationCenterFeature(
    var type: String,
    var geometry: Geometry,
    var properties: DonationCenterProperties
)

data class DonationCenterProperties(
    var pk: Int,
    var name: String,
    var description: String? = null,
    @param:Json(name = "contact_name") var contactName: String? = null,
    var phone: String? = null,
    var schedule: String? = null,
    @param:Json(name = "source_url") var sourceUrl: String? = null,
    @param:Json(name = "end_date") var endDate: String? = null,
    var address: String? = null,
    var city: String? = null,
    @param:Json(name = "city_code") var cityCode: String? = null,
    var active: Boolean = true,
    var added: String? = null
)
