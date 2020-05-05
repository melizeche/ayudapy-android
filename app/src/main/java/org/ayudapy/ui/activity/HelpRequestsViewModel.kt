package org.ayudapy.ui.activity

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import org.ayudapy.Repository
import org.ayudapy.api.HelpRequests
import org.ayudapy.db.AppDatabase
import org.ayudapy.db.CompletedItem
import org.ayudapy.db.SavedItem

class HelpRequestsViewModel : ViewModel() {

    private val repository = Repository()
    private val dao = AppDatabase.get().appDao()

    fun getHelpRequests(boundary: String): LiveData<HelpRequests> {
        return repository.getHelpRequests(boundary)
    }

    fun getSavedItems(): LiveData<List<SavedItem>> {
        return dao.getSavedItems()
    }

    fun getCompletedItems(): LiveData<List<CompletedItem>> {
        return dao.getCompletedItems()
    }
}