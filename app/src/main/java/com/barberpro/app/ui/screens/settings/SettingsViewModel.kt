package com.barberpro.app.ui.screens.settings

import android.app.Application
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.barberpro.app.data.local.entities.BusinessEntity
import com.barberpro.app.data.repository.BusinessRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class SettingsViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as com.barberpro.app.BarberProApp).container
    private val repo = BusinessRepository(container)

    val name = mutableStateOf("")
    val address = mutableStateOf("")
    val phone = mutableStateOf("")
    val whatsapp = mutableStateOf("")
    val email = mutableStateOf("")

    init {
        viewModelScope.launch {
            repo.get().collect { b ->
                b?.let {
                    name.value = it.name
                    address.value = it.address
                    phone.value = it.phone
                    whatsapp.value = it.whatsapp
                    email.value = it.email
                }
            }
        }
    }

    suspend fun save() {
        val existing = repo.get().firstOrNull()
        val b = (existing ?: BusinessEntity()).copy(
            name = name.value.ifBlank { "Barber Pro" },
            address = address.value,
            phone = phone.value,
            whatsapp = whatsapp.value,
            email = email.value
        )
        repo.upsert(b)
    }
}