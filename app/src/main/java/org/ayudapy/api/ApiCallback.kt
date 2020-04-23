package org.ayudapy.api

import android.util.Log
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class ApiCallback<T>(private val tag: String, private val callback: (T) -> Unit) : Callback<T> {

    override fun onResponse(call: Call<T>, response: Response<T>) {
        if (response.isSuccessful) {
            callback(response.body()!!)
        } else {
            Log.e(tag, response.message())
        }
    }

    override fun onFailure(call: Call<T>, t: Throwable) {
        Log.e(tag, "Request error", t)
    }
}