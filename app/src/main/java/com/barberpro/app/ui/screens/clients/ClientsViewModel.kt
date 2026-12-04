package com.barberpro.app.ui.screens.clients

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.barberpro.app.data.repository.ClientRepository
import com.barberpro.app.data.local.entities.ClientEntity
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@kotlinx.coroutines.ExperimentalCoroutinesApi
class ClientsViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as com.barberpro.app.BarberProApp).container
    private val repo = ClientRepository(container)

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query

    val clients: StateFlow<List<ClientEntity>> = _query.flatMapLatest { q ->
        if (q.isBlank()) repo.getAll() else repo.search(q)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setQuery(q: String) { _query.value = q }
}