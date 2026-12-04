package com.barberpro.app.ui.screens.services

import android.app.Application
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.barberpro.app.data.local.entities.ServiceEntity
import com.barberpro.app.data.repository.ServiceRepository
import kotlinx.coroutines.launch

class NewServiceViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as com.barberpro.app.BarberProApp).container
    private val repo = ServiceRepository(container)

    val name = mutableStateOf("")
    val description = mutableStateOf("")
    val price = mutableStateOf("")
    val duration = mutableStateOf("30")
    val category = mutableStateOf("General")

    suspend fun save(): Boolean {
        if (name.value.isBlank()) return false
        val p = price.value.toDoubleOrNull() ?: 0.0
        val d = duration.value.toIntOrNull() ?: 30
        repo.insert(ServiceEntity(name = name.value, description = description.value, price = p, durationMinutes = d, category = category.value))
        return true
    }
}