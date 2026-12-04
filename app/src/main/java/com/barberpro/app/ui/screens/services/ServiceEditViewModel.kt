package com.barberpro.app.ui.screens.services

import android.app.Application
import android.content.Context
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.barberpro.app.data.local.entities.ServiceEntity
import com.barberpro.app.data.repository.ServiceRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class ServiceEditViewModel(app: Application, val serviceId: Long) : AndroidViewModel(app) {
    private val container = (app as com.barberpro.app.BarberProApp).container
    private val repo = ServiceRepository(container)

    val name = mutableStateOf("")
    val description = mutableStateOf("")
    val price = mutableStateOf("")
    val duration = mutableStateOf("30")
    val category = mutableStateOf("General")

    init {
        viewModelScope.launch {
            repo.getById(serviceId)?.let { s ->
                name.value = s.name
                description.value = s.description
                price.value = s.price.toString()
                duration.value = s.durationMinutes.toString()
                category.value = s.category
            }
        }
    }

    suspend fun save(): Boolean {
        val existing = repo.getById(serviceId) ?: return false
        val p = price.value.toDoubleOrNull() ?: existing.price
        val d = duration.value.toIntOrNull() ?: existing.durationMinutes
        repo.update(existing.copy(name = name.value, description = description.value, price = p, durationMinutes = d, category = category.value))
        return true
    }

    suspend fun delete() {
        repo.getById(serviceId)?.let { repo.delete(it) }
    }
}

class ServiceEditViewModelFactory(private val serviceId: Long, private val context: Context) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val app = context.applicationContext as Application
        @Suppress("UNCHECKED_CAST")
        return ServiceEditViewModel(app, serviceId) as T
    }
}