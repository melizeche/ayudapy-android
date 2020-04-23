package org.ayudapy.ui

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import org.ayudapy.api.HelpRequest
import org.ayudapy.db.AppDatabase
import org.ayudapy.db.HelpItem

class HelpItemsViewModel : ViewModel() {

    private val dao = AppDatabase.get().helpItemDao()

    suspend fun getSavedHelpItems() : List<HelpItem> {
        return dao.getAll()
    }

    fun getHelpItems(): LiveData<List<HelpItem>> {
        return dao.observeAll()
    }

    fun getHelpItem(pk: Int): LiveData<HelpItem?> {
        return dao.observe(pk)
    }

    fun addToFavorites(helpRequest: HelpRequest) {
        val item = HelpItem(
            helpRequest.id,
            helpRequest.title,
            helpRequest.message,
            helpRequest.name,
            helpRequest.phone,
            helpRequest.address,
            helpRequest.city,
            helpRequest.location.coordinates[0],
            helpRequest.location.coordinates[1],
            helpRequest.active,
            helpRequest.added,
            false
        )
        viewModelScope.launch {
            dao.insert(item)
        }
    }

    fun removeFromFavorites(helpItem: HelpItem) {
        viewModelScope.launch {
            dao.delete(helpItem)
        }
    }
}