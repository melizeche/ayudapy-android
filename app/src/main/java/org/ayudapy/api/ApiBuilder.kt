package org.ayudapy.api

import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

object ApiBuilder {
    fun build(): Api {
        return Retrofit.Builder()
            .baseUrl("https://ayudapy.org/api/v1/")
            .addConverterFactory(MoshiConverterFactory.create())
            .build().create(Api::class.java)
    }
}