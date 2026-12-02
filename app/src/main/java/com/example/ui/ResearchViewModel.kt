package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiOutreachRepository
import com.example.model.AccountType
import com.example.model.AiTaskState
import com.example.model.ClientDiscoveryPlan
import com.example.model.ClientScopeResearchPlan
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ResearchViewModel(
    private val aiRepo: AiOutreachRepository = AiOutreachRepository()
) : ViewModel() {

    private val _selectedRole = MutableStateFlow(AccountType.OWNER)
    val selectedRole: StateFlow<AccountType> = _selectedRole.asStateFlow()

    private val _discoveryState = MutableStateFlow<AiTaskState<ClientDiscoveryPlan>>(AiTaskState.Idle)
    val discoveryState: StateFlow<AiTaskState<ClientDiscoveryPlan>> = _discoveryState.asStateFlow()

    private val _clientScopeState = MutableStateFlow<AiTaskState<ClientScopeResearchPlan>>(AiTaskState.Idle)
    val clientScopeState: StateFlow<AiTaskState<ClientScopeResearchPlan>> = _clientScopeState.asStateFlow()

    private val _serviceDraft = MutableStateFlow("")
    val serviceDraft: StateFlow<String> = _serviceDraft.asStateFlow()

    private val _marketDraft = MutableStateFlow("")
    val marketDraft: StateFlow<String> = _marketDraft.asStateFlow()

    private val _clientNeedDraft = MutableStateFlow("")
    val clientNeedDraft: StateFlow<String> = _clientNeedDraft.asStateFlow()

    private val _clientCityDraft = MutableStateFlow("")
    val clientCityDraft: StateFlow<String> = _clientCityDraft.asStateFlow()

    fun setResearchRole(role: AccountType) {
        _selectedRole.value = role
    }

    fun updateDraftInputs(service: String, market: String) {
        _serviceDraft.value = service
        _marketDraft.value = market
    }

    fun updateClientDraftInputs(need: String, city: String) {
        _clientNeedDraft.value = need
        _clientCityDraft.value = city
    }

    fun generateClientDiscovery(serviceOffering: String, targetMarket: String, idealBudget: String) {
        if (serviceOffering.isBlank()) {
            _discoveryState.value = AiTaskState.Error("Describe your service or offer first.")
            return
        }
        _serviceDraft.value = serviceOffering.trim()
        _marketDraft.value = targetMarket.trim()
        viewModelScope.launch {
            _discoveryState.value = AiTaskState.Loading
            try {
                val plan = aiRepo.generateClientDiscoveryPlan(
                    serviceOffering = serviceOffering.trim(),
                    targetMarket = targetMarket.trim().ifBlank { "Local & Remote SMBs in India" },
                    idealBudget = idealBudget.trim().ifBlank { "₹5,000 - ₹15,000" }
                )
                _discoveryState.value = AiTaskState.Success(plan)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Client discovery timed out", e)
                _discoveryState.value = AiTaskState.Error("AI discovery timed out after 60 seconds. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Client discovery failed", e)
                _discoveryState.value = AiTaskState.Error(
                    e.localizedMessage ?: "Failed to generate client discovery plan."
                )
            }
        }
    }

    fun generateClientScope(projectNeed: String, businessContext: String, budgetInr: String) {
        if (projectNeed.isBlank()) {
            _clientScopeState.value = AiTaskState.Error("Describe what you need help with first.")
            return
        }
        _clientNeedDraft.value = projectNeed.trim()
        _clientCityDraft.value = businessContext.trim()
        viewModelScope.launch {
            _clientScopeState.value = AiTaskState.Loading
            try {
                val plan = aiRepo.generateClientScopePlan(
                    projectNeed = projectNeed.trim(),
                    businessContext = businessContext.trim().ifBlank { "Small Business in India" },
                    budgetInr = budgetInr.trim().ifBlank { "₹5,000 - ₹15,000" }
                )
                _clientScopeState.value = AiTaskState.Success(plan)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Client scope research timed out", e)
                _clientScopeState.value = AiTaskState.Error("AI project scoping timed out after 60 seconds. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Client scope research failed", e)
                _clientScopeState.value = AiTaskState.Error(
                    e.localizedMessage ?: "Failed to generate project scope plan."
                )
            }
        }
    }

    private companion object {
        const val TAG = "ResearchViewModel"
    }
}
