package org.ayudapy.ui.fragment

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import org.ayudapy.Repository
import org.ayudapy.api.HelpRequest
import org.ayudapy.db.AppDatabase
import org.ayudapy.db.CompletedItem
import org.ayudapy.db.SavedItem

class HelpRequestViewModel : ViewModel() {

    private val repository = Repository()
    private val dao = AppDatabase.get().appDao()

    fun getHelpRequest(id: Int) : LiveData<HelpRequest> {
        return repository.getHelpRequest(id)
    }

    fun getSavedItem(id: Int) : LiveData<SavedItem?> {
        return dao.getSavedItem(id)
    }

    fun getCompletedItem(id: Int) : LiveData<CompletedItem?> {
        return dao.getCompletedItem(id)
    }

    fun addFavorite(helpRequest: HelpRequest) {
        viewModelScope.launch {
            dao.insert(SavedItem(helpRequest))
        }
    }

    fun removeFavorite(item: SavedItem) {
        viewModelScope.launch {
            dao.delete(item)
        }
    }

    fun addCompleted(id: Int) {
        viewModelScope.launch {
            dao.insert(CompletedItem(id))
        }
    }

    fun removeCompleted(item: CompletedItem) {
        viewModelScope.launch {
            dao.delete(item)
        }
    }
}