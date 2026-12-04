package com.barberpro.app.ui.screens.clients

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.barberpro.app.data.local.entities.ClientEntity
import com.barberpro.app.data.repository.ClientRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class ClientDetailViewModel(app: Application, val clientId: Long) : AndroidViewModel(app) {
    private val container = (app as com.barberpro.app.BarberProApp).container
    private val repo = ClientRepository(container)
    val client: StateFlow<ClientEntity?> = flow { emit(repo.getById(clientId)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        viewModelScope.launch {
            // refresh
        }
    }
}

class ClientDetailViewModelFactory(private val clientId: Long, private val context: Context) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val app = context.applicationContext as Application
        @Suppress("UNCHECKED_CAST")
        return ClientDetailViewModel(app, clientId) as T
    }
}