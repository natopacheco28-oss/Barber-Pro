package com.barberpro.app.ui.screens.loyalty

import android.app.Application
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.barberpro.app.data.local.entities.LoyaltyRuleEntity
import com.barberpro.app.data.repository.LoyaltyRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class LoyaltyViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as com.barberpro.app.BarberProApp).container
    private val repo = LoyaltyRepository(container)

    val rule = MutableStateFlow<LoyaltyRuleEntity?>(null)

    val pointsPerVisit = mutableStateOf("0")
    val pointsPerPeso = mutableStateOf("0")
    val pointValue = mutableStateOf("1")
    val minRedeem = mutableStateOf("0")

    init {
        viewModelScope.launch {
            repo.getActiveRule().collect { r ->
                rule.value = r
                r?.let {
                    pointsPerVisit.value = it.pointsPerVisit.toString()
                    pointsPerPeso.value = it.pointsPerPeso.toString()
                    pointValue.value = it.pointValue.toString()
                    minRedeem.value = it.minRedeemPoints.toString()
                }
            }
        }
    }

    suspend fun save() {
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
    }
}