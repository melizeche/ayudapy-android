package org.ayudapy

import retrofit2.Call
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface Api {

    @GET("helprequestsgeo/")
    fun getHelpRequests(@Query("in_bbox") boundaryBox: String): Call<HelpRequests>

    @GET("helprequests/{pk}")
    fun getHelpRequest(@Path("pk") primaryKey: Int): Call<HelpRequest>
}

object ApiBuilder {
    fun build(): Api {
        return Retrofit.Builder()
            .baseUrl("https://ayudapy.org/api/v1/")
            .addConverterFactory(MoshiConverterFactory.create())
            .build().create(Api::class.java)
    }
}

data class HelpRequests(var type: String, var features: List<Feature>)

data class Feature(var type: String, var geometry: Geometry, var properties: Properties)

data class Geometry(var type: String, var coordinates: List<Double>)

data class Properties(var pk: Int, var title: String, var name: String, var added: String)

data class HelpRequest(
    var id: Int,
    var title: String,
    var message: String,
    var name: String,
    var phone: String,
    var address: String,
    var city: String,
    var location: Geometry,
    var active: Boolean,
    var added: String
)