package org.ayudapy.ui.activity

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import org.ayudapy.api.ApiBuilder
import org.ayudapy.api.ApiCallback
import org.ayudapy.api.DonationCenters
import org.ayudapy.api.HelpRequests
import org.ayudapy.db.AppDatabase
import org.ayudapy.db.CompletedItem
import org.ayudapy.db.SavedItem
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class HelpRequestsViewModel : ViewModel() {

    companion object {
        private const val DEFAULT_MONTHS_WINDOW = 6
    }

    private val api = ApiBuilder.build()
    private val dao = AppDatabase.get().appDao()
    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading
    private var activeRequests = 0

    fun getHelpRequests(boundary: String, months: Int = DEFAULT_MONTHS_WINDOW): LiveData<HelpRequests> {
        val liveData = MutableLiveData<HelpRequests>()
        activeRequests++
        _isLoading.value = true
        api.getHelpRequests(boundary, addedSinceIsoUtc(months)).enqueue(
            ApiCallback(liveData) {
                activeRequests = (activeRequests - 1).coerceAtLeast(0)
                if (activeRequests == 0) {
                    _isLoading.value = false
                }
            }
        )
        return liveData
    }

    fun getDonationCenters(boundary: String): LiveData<DonationCenters> {
        val liveData = MutableLiveData<DonationCenters>()
        activeRequests++
        _isLoading.value = true
        api.getDonationCenters(boundary).enqueue(
            ApiCallback(liveData) {
                activeRequests = (activeRequests - 1).coerceAtLeast(0)
                if (activeRequests == 0) {
                    _isLoading.value = false
                }
            }
        )
        return liveData
    }

    private fun addedSinceIsoUtc(monthsAgo: Int): String {
        val utc = TimeZone.getTimeZone("UTC")
        val calendar = Calendar.getInstance(utc).apply {
            add(Calendar.MONTH, -monthsAgo)
        }
        val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = utc
        }
        return format.format(calendar.time)
    }

    fun getSavedItems(): LiveData<List<SavedItem>> {
        return dao.getSavedItems()
    }

    fun getCompletedItems(): LiveData<List<CompletedItem>> {
        return dao.getCompletedItems()
    }
}
