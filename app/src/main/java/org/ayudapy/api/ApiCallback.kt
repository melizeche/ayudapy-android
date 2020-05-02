package org.ayudapy.api

import android.content.Context
import android.util.Log
import android.widget.Toast
import org.ayudapy.R
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class ApiCallback<T>(private val context: Context, private val callback: (T) -> Unit) : Callback<T> {

    override fun onResponse(call: Call<T>, response: Response<T>) {
        if (response.isSuccessful) {
            callback(response.body()!!)
        } else {
            Toast.makeText(context , R.string.api_error, Toast.LENGTH_LONG).show()
            Log.e("ApiCallback", response.message())
        }
    }

    override fun onFailure(call: Call<T>, t: Throwable) {
        Toast.makeText(context , R.string.api_error, Toast.LENGTH_LONG).show()
        Log.e("ApiCallback", "Request error", t)
    }
}