package org.ayudapy.api

import android.util.Log
import android.widget.Toast
import androidx.lifecycle.MutableLiveData
import org.ayudapy.AyudaPyApplication
import org.ayudapy.R
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class ApiCallback<T>(
    private val liveData: MutableLiveData<T>,
    private val onFinished: (() -> Unit)? = null
) : Callback<T> {

    override fun onResponse(call: Call<T>, response: Response<T>) {
        if (response.isSuccessful) {
            response.body()?.let { liveData.value = it }
        } else {
            showErrorMessage()
            Log.e("ApiCallback", response.message())
        }
        onFinished?.invoke()
    }

    override fun onFailure(call: Call<T>, t: Throwable) {
        showErrorMessage()
        Log.e("ApiCallback", "Request Failure", t)
        onFinished?.invoke()
    }

    private fun showErrorMessage() {
        val context = AyudaPyApplication.getApplicationContext()
        Toast.makeText(context, R.string.api_error, Toast.LENGTH_LONG).show()
    }
}
