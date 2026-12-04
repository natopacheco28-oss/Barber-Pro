package com.barberpro.app.ui.screens.clients

import android.app.Application
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.barberpro.app.data.local.entities.ClientEntity
import com.barberpro.app.data.repository.ClientRepository
import kotlinx.coroutines.launch

class NewClientViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as com.barberpro.app.BarberProApp).container
    private val repo = ClientRepository(container)

    val name = mutableStateOf("")
    val phone = mutableStateOf("")
    val preferences = mutableStateOf("")
    val notes = mutableStateOf("")

    suspend fun save(): Boolean {
        if (name.value.isBlank()) return false
        repo.insert(ClientEntity(fullName = name.value, phone = phone.value, preferences = preferences.value, notes = notes.value))
        return true
    }
}