package org.ayudapy.api

import retrofit2.Call
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface Api {

    @GET("helprequestsgeo/")
    suspend fun getHelpRequests(@Query("in_bbox") boundaryBox: String): Response<HelpRequests>

    @GET("helprequests/{pk}")
    suspend fun getHelpRequest(@Path("pk") primaryKey: Int): Response<HelpRequest>
}

