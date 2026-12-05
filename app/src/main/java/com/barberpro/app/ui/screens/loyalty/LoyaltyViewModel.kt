package com.barberpro.app.ui.screens.loyalty

import android.app.Application
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.barberpro.app.data.local.entities.ClientEntity
import com.barberpro.app.data.local.entities.LoyaltyRuleEntity
import com.barberpro.app.data.repository.ClientRepository
import com.barberpro.app.data.repository.LoyaltyRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class LoyaltyViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as com.barberpro.app.BarberProApp).container
    private val repo = LoyaltyRepository(container)
    private val clientRepo = ClientRepository(container)

    val rule = MutableStateFlow<LoyaltyRuleEntity?>(null)

    val pointsPerVisit = mutableStateOf("0")
    val pointsPerPeso = mutableStateOf("0")
    val pointValue = mutableStateOf("1")
    val minRedeem = mutableStateOf("0")
    val message = mutableStateOf<String?>(null)

    /** Clientes con más puntos (top 5) — datos reales. */
    val topClients: StateFlow<List<ClientEntity>> = clientRepo.getAll()
        .map { list -> list.filter { it.points > 0 }.sortedByDescending { it.points }.take(5) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        // Carga única: un collect continuo sobrescribía las ediciones del usuario.
        viewModelScope.launch {
            repo.getActiveRule().firstOrNull()?.let { r ->
                rule.value = r
                pointsPerVisit.value = r.pointsPerVisit.toString()
                pointsPerPeso.value = r.pointsPerPeso.toString()
                pointValue.value = r.pointValue.toString()
                minRedeem.value = r.minRedeemPoints.toString()
            }
        }
    }

    suspend fun save() {
        try {
            val r = LoyaltyRuleEntity(
                name = "Regla principal",
                pointsPerVisit = pointsPerVisit.value.toIntOrNull() ?: 0,
                pointsPerPeso = pointsPerPeso.value.toDoubleOrNull() ?: 0.0,
                pointValue = pointValue.value.toDoubleOrNull() ?: 1.0,
                minRedeemPoints = minRedeem.value.toIntOrNull() ?: 0,
                isActive = true
            )
            val existing = rule.value
            if (existing == null) repo.insertRule(r) else repo.updateRule(r.copy(id = existing.id))
            rule.value = if (existing == null) r.copy(id = 1) else r.copy(id = existing.id)
            message.value = "Configuración de fidelidad guardada"
        } catch (e: Exception) {
            message.value = "Error al guardar: ${e.message}"
        }
    }
}
