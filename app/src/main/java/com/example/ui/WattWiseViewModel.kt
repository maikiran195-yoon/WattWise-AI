package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DemoAppliances
import com.example.data.FirebaseAiInsightRepository
import com.example.data.InsightRepository
import com.example.model.Appliance
import com.example.model.ApplianceCategory
import com.example.model.DashboardSummary
import com.example.model.EnergyCalculator
import com.example.model.WattWiseInsightReport
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "WattWiseViewModel"

enum class WattWiseTab {
    DASHBOARD,
    APPLIANCES,
    INSIGHT,
}

sealed interface InsightUiState {
    data object Empty : InsightUiState
    data object Loading : InsightUiState
    data class Ready(val report: WattWiseInsightReport) : InsightUiState
    data class Error(val message: String) : InsightUiState
}

data class WattWiseUiState(
    val appliances: List<Appliance> = emptyList(),
    val defaultTariff: Double = DemoAppliances.DEFAULT_TARIFF_INR,
    val summary: DashboardSummary = DashboardSummary(),
    val insightState: InsightUiState = InsightUiState.Empty,
    val activeTab: WattWiseTab = WattWiseTab.DASHBOARD,
    val selectedCategoryFilter: ApplianceCategory? = null,
    val isAddSheetOpen: Boolean = false,
    val editingAppliance: Appliance? = null,
    val isDemoLoaded: Boolean = false,
)

class WattWiseViewModel(
    private val insightRepository: InsightRepository = FirebaseAiInsightRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(WattWiseUiState())
    val uiState: StateFlow<WattWiseUiState> = _uiState.asStateFlow()

    private var insightJob: Job? = null

    fun selectTab(tab: WattWiseTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun selectCategoryFilter(category: ApplianceCategory?) {
        _uiState.update { it.copy(selectedCategoryFilter = category) }
    }

    fun openAddAppliance(appliance: Appliance? = null) {
        _uiState.update {
            it.copy(
                isAddSheetOpen = true,
                editingAppliance = appliance,
            )
        }
    }

    fun closeAddAppliance() {
        _uiState.update {
            it.copy(
                isAddSheetOpen = false,
                editingAppliance = null,
            )
        }
    }

    fun loadDemoData() {
        val currentTariff = _uiState.value.defaultTariff
        val demoList = DemoAppliances.createDemoSet(currentTariff)
        applyApplianceUpdate(demoList, isDemo = true)
    }

    fun clearAllAppliances() {
        insightJob?.cancel()
        applyApplianceUpdate(emptyList(), isDemo = false)
    }

    fun addOrUpdateAppliance(
        name: String,
        category: ApplianceCategory,
        watts: Double,
        quantity: Int,
        hoursPerDay: Double,
        daysPerMonth: Int,
        tariffPerKwh: Double,
        existingId: String? = null,
    ) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return

        val updatedList = _uiState.value.appliances.toMutableList()
        if (existingId != null) {
            val index = updatedList.indexOfFirst { it.id == existingId }
            if (index >= 0) {
                updatedList[index] = Appliance(
                    id = existingId,
                    name = trimmedName,
                    category = category,
                    watts = watts,
                    quantity = quantity,
                    hoursPerDay = hoursPerDay,
                    daysPerMonth = daysPerMonth,
                    tariffPerKwh = tariffPerKwh,
                )
            }
        } else {
            updatedList.add(
                Appliance(
                    id = DemoAppliances.newId(),
                    name = trimmedName,
                    category = category,
                    watts = watts,
                    quantity = quantity,
                    hoursPerDay = hoursPerDay,
                    daysPerMonth = daysPerMonth,
                    tariffPerKwh = tariffPerKwh,
                )
            )
        }

        _uiState.update {
            it.copy(
                defaultTariff = tariffPerKwh,
                isAddSheetOpen = false,
                editingAppliance = null,
            )
        }
        applyApplianceUpdate(updatedList, isDemo = false)
    }

    fun deleteAppliance(id: String) {
        val updatedList = _uiState.value.appliances.filterNot { it.id == id }
        applyApplianceUpdate(updatedList, isDemo = _uiState.value.isDemoLoaded && updatedList.isNotEmpty())
    }

    fun applyGlobalTariff(newTariff: Double) {
        if (newTariff <= 0.0) return
        val updatedList = _uiState.value.appliances.map { it.copy(tariffPerKwh = newTariff) }
        _uiState.update { it.copy(defaultTariff = newTariff) }
        applyApplianceUpdate(updatedList, isDemo = _uiState.value.isDemoLoaded)
    }

    fun refreshInsight() {
        val summary = _uiState.value.summary
        if (summary.sortedAppliances.isEmpty()) {
            insightJob?.cancel()
            _uiState.update { it.copy(insightState = InsightUiState.Empty) }
            return
        }

        insightJob?.cancel()
        insightJob = viewModelScope.launch {
            _uiState.update { it.copy(insightState = InsightUiState.Loading) }
            try {
                val report = insightRepository.generateInsight(summary)
                _uiState.update { it.copy(insightState = InsightUiState.Ready(report)) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini insight request timed out", e)
                _uiState.update {
                    it.copy(
                        insightState = InsightUiState.Error(
                            "Gemini request timed out after 60 seconds. Check your connection and tap Retry."
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini insight generation failed", e)
                _uiState.update {
                    it.copy(
                        insightState = InsightUiState.Error(
                            e.localizedMessage ?: "Failed to generate Gemini insight. Please try again."
                        )
                    )
                }
            }
        }
    }

    private fun applyApplianceUpdate(newList: List<Appliance>, isDemo: Boolean) {
        val newSummary = EnergyCalculator.summarize(newList)
        _uiState.update {
            it.copy(
                appliances = newList,
                summary = newSummary,
                isDemoLoaded = isDemo,
                insightState = if (newList.isEmpty()) InsightUiState.Empty else it.insightState,
            )
        }
        if (newList.isNotEmpty()) {
            refreshInsight()
        }
    }
}
