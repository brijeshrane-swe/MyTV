package com.mrappmaker.mytv.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mrappmaker.mytv.data.WebsiteDao
import com.mrappmaker.mytv.data.WebsiteEntry
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val websiteDao: WebsiteDao
) : ViewModel() {

    val websites: StateFlow<List<WebsiteEntry>> = websiteDao.getAll()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun addWebsite(title: String, url: String) {
        viewModelScope.launch {
            websiteDao.insert(WebsiteEntry(title = title, url = url))
        }
    }
    
    fun deleteWebsite(entry: WebsiteEntry) {
        viewModelScope.launch {
            websiteDao.delete(entry)
        }
    }

    fun deleteWebsiteByUrl(url: String) {
        viewModelScope.launch {
            websiteDao.deleteByUrl(url)
        }
    }

    fun editWebsiteByUrl(oldUrl: String, newTitle: String, newUrl: String) {
        viewModelScope.launch {
            websiteDao.updateByUrl(oldUrl, newTitle, newUrl)
        }
    }
}
