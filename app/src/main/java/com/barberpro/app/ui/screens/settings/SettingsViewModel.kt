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
    val currency = mutableStateOf("MXN")
    val taxRate = mutableStateOf("0")
    val defaultDuration = mutableStateOf("30")
    val bufferMinutes = mutableStateOf("5")
    val openTime = mutableStateOf("09:00")
    val closeTime = mutableStateOf("20:00")
    val workingDays = mutableStateOf("1,2,3,4,5,6")
    val loyaltyEnabled = mutableStateOf(true)

    val saving = mutableStateOf(false)
    val message = mutableStateOf<String?>(null)

    init {
        viewModelScope.launch {
            repo.get().collect { b ->
                b?.let {
                    name.value = it.name
                    address.value = it.address
                    phone.value = it.phone
                    whatsapp.value = it.whatsapp
                    email.value = it.email
                    currency.value = it.currency
                    taxRate.value = it.taxRate.toString()
                    defaultDuration.value = it.defaultAppointmentDuration.toString()
                    bufferMinutes.value = it.bufferMinutes.toString()
                    openTime.value = it.openTime
                    closeTime.value = it.closeTime
                    workingDays.value = it.workingDays
                    loyaltyEnabled.value = it.loyaltyEnabled
                } ?: run {
                    repo.upsert(BusinessEntity())
                }
            }
        }
    }

    fun save() {
        viewModelScope.launch {
            saving.value = true
            val existing = repo.get().firstOrNull()
            val b = (existing ?: BusinessEntity()).copy(
                name = name.value.ifBlank { "Barber Pro" },
                address = address.value,
                phone = phone.value,
                whatsapp = whatsapp.value,
                email = email.value,
                currency = currency.value.ifBlank { "MXN" },
                taxRate = taxRate.value.toDoubleOrNull() ?: 0.0,
                defaultAppointmentDuration = defaultDuration.value.toIntOrNull() ?: 30,
                bufferMinutes = bufferMinutes.value.toIntOrNull() ?: 5,
                openTime = openTime.value.ifBlank { "09:00" },
                closeTime = closeTime.value.ifBlank { "20:00" },
                workingDays = workingDays.value.ifBlank { "1,2,3,4,5,6" },
                loyaltyEnabled = loyaltyEnabled.value
            )
            repo.upsert(b)
            saving.value = false
            message.value = "Datos del negocio guardados"
        }
    }

    fun clearMessage() { message.value = null }
}