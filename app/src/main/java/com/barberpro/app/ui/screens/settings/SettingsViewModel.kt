package com.barberpro.app.ui.screens.settings

import android.app.Application
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.barberpro.app.data.local.entities.BusinessEntity
import com.barberpro.app.data.repository.BusinessRepository
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class SettingsViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as com.barberpro.app.BarberProApp).container
    private val repo = BusinessRepository(container)

    val name = mutableStateOf("")
    val address = mutableStateOf("")
    val phone = mutableStateOf("")
    val whatsapp = mutableStateOf("")
    val email = mutableStateOf("")
    val logoPath = mutableStateOf<String?>(null)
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
            // Carga única: un collect continuo sobrescribía las ediciones
            // del usuario cada vez que la base emitía (p. ej. al elegir logo).
            val b = repo.get().firstOrNull()
            if (b != null) apply(b)
        }
    }

    private fun apply(b: BusinessEntity) {
        name.value = b.name
        address.value = b.address
        phone.value = b.phone
        whatsapp.value = b.whatsapp
        email.value = b.email
        logoPath.value = b.logoPath
        currency.value = b.currency
        taxRate.value = b.taxRate.toString()
        defaultDuration.value = b.defaultAppointmentDuration.toString()
        bufferMinutes.value = b.bufferMinutes.toString()
        openTime.value = b.openTime
        closeTime.value = b.closeTime
        workingDays.value = b.workingDays
        loyaltyEnabled.value = b.loyaltyEnabled
    }

    fun save() {
        viewModelScope.launch {
            saving.value = true
            try {
                val existing = repo.get().firstOrNull()
                val b = (existing ?: BusinessEntity()).copy(
                    name = name.value.trim().ifBlank { "Barber Pro" },
                    address = address.value.trim(),
                    phone = phone.value.trim(),
                    whatsapp = whatsapp.value.trim(),
                    email = email.value.trim(),
                    logoPath = logoPath.value,
                    currency = currency.value.trim().ifBlank { "MXN" },
                    taxRate = taxRate.value.replace(',', '.').toDoubleOrNull() ?: 0.0,
                    defaultAppointmentDuration = defaultDuration.value.toIntOrNull() ?: 30,
                    bufferMinutes = bufferMinutes.value.toIntOrNull() ?: 5,
                    openTime = openTime.value.ifBlank { "09:00" },
                    closeTime = closeTime.value.ifBlank { "20:00" },
                    workingDays = workingDays.value.ifBlank { "1,2,3,4,5,6" },
                    loyaltyEnabled = loyaltyEnabled.value
                )
                repo.upsert(b)
                message.value = "Datos del negocio guardados"
            } catch (e: Exception) {
                message.value = "Error al guardar: ${e.message}"
            } finally {
                saving.value = false
            }
        }
    }

    fun setLogo(path: String?) {
        logoPath.value = path
        viewModelScope.launch {
            try {
                repo.updateLogo(path)
            } catch (_: Exception) { }
        }
    }

    fun clearMessage() { message.value = null }
}
