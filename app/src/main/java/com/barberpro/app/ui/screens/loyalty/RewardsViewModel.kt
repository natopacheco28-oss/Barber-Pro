package com.barberpro.app.ui.screens.loyalty

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.barberpro.app.data.local.entities.RewardEntity
import com.barberpro.app.data.repository.LoyaltyRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class RewardsViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as com.barberpro.app.BarberProApp).container
    private val repo = LoyaltyRepository(container)
    val rewards: StateFlow<List<RewardEntity>> = repo.getRewards().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun add(name: String, points: Int, visits: Int) {
        viewModelScope.launch { repo.insertReward(RewardEntity(name = name, pointsRequired = points, visitsRequired = visits)) }
    }
    fun delete(r: RewardEntity) {
        viewModelScope.launch { repo.deleteReward(r) }
    }
}