package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalLaundryService
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.ui.graphics.vector.ImageVector
import java.text.DecimalFormat
import kotlin.math.min

enum class ApplianceCategory(
    val label: String,
    val icon: ImageVector,
) {
    COOLING("Cooling", Icons.Rounded.AcUnit),
    KITCHEN("Kitchen", Icons.Rounded.Kitchen),
    ENTERTAINMENT("Entertainment", Icons.Rounded.Tv),
    LAUNDRY("Laundry", Icons.Rounded.LocalLaundryService),
    COMPUTING("Computing", Icons.Rounded.Computer),
    LIGHTING("Lighting", Icons.Rounded.Lightbulb),
    HEATING("Heating", Icons.Rounded.Whatshot),
    OTHER("Other", Icons.Rounded.Bolt),
}

data class Appliance(
    val id: String,
    val name: String,
    val category: ApplianceCategory,
    val watts: Double,
    val quantity: Int,
    val hoursPerDay: Double,
    val daysPerMonth: Int,
    val tariffPerKwh: Double,
) {
    /** Daily energy (kWh) = Power (W) * Quantity * Hours per day / 1000 */
    val dailyKwh: Double
        get() = (watts * quantity * hoursPerDay) / 1000.0

    /** Monthly energy (kWh) = Daily energy * Days used per month */
    val monthlyKwh: Double
        get() = dailyKwh * daysPerMonth

    /** Estimated monthly cost (INR) = Monthly energy * Tariff */
    val monthlyCost: Double
        get() = monthlyKwh * tariffPerKwh

    val totalRatedWatts: Double
        get() = watts * quantity
}

data class ApplianceShare(
    val appliance: Appliance,
    val percentageOfTotal: Double,
    val rank: Int,
)

data class CategoryShare(
    val category: ApplianceCategory,
    val monthlyKwh: Double,
    val monthlyCost: Double,
    val percentageOfTotal: Double,
)

data class CalculatedSavingsOpportunity(
    val applianceName: String,
    val actionSummary: String,
    val mathBasis: String,
    val kwhSavedPerMonth: Double,
    val costSavedPerMonth: Double,
)

data class DashboardSummary(
    val totalDailyKwh: Double = 0.0,
    val totalMonthlyKwh: Double = 0.0,
    val totalMonthlyCost: Double = 0.0,
    val highestConsumer: ApplianceShare? = null,
    val estimatedPotentialMonthlySavingsKwh: Double = 0.0,
    val estimatedPotentialMonthlySavingsCost: Double = 0.0,
    val savingsBasisSummary: String = "",
    val savingsOpportunities: List<CalculatedSavingsOpportunity> = emptyList(),
    val sortedAppliances: List<ApplianceShare> = emptyList(),
    val categoryBreakdown: List<CategoryShare> = emptyList(),
)

data class RecommendationItem(
    val title: String,
    val detail: String,
    val mathBasis: String?,
    val estimatedMonthlyKwhSaved: Double?,
    val estimatedMonthlyCostSaved: Double?,
)

data class WattWiseInsightReport(
    val headline: String,
    val topConsumerSummary: String,
    val personalizedRecommendation: String,
    val recommendations: List<RecommendationItem>,
    val estimationNotice: String,
)

object EnergyCalculator {
    fun summarize(appliances: List<Appliance>): DashboardSummary {
        if (appliances.isEmpty()) return DashboardSummary()

        val totalDaily = appliances.sumOf { it.dailyKwh }
        val totalMonthly = appliances.sumOf { it.monthlyKwh }
        val totalCost = appliances.sumOf { it.monthlyCost }

        val sorted = appliances
            .sortedByDescending { it.monthlyKwh }
            .mapIndexed { index, appliance ->
                val share = if (totalMonthly > 0.0) (appliance.monthlyKwh / totalMonthly) * 100.0 else 0.0
                ApplianceShare(
                    appliance = appliance,
                    percentageOfTotal = share,
                    rank = index + 1,
                )
            }

        val categoryGroups = appliances
            .groupBy { it.category }
            .map { (category, list) ->
                val catKwh = list.sumOf { it.monthlyKwh }
                val catCost = list.sumOf { it.monthlyCost }
                val pct = if (totalMonthly > 0.0) (catKwh / totalMonthly) * 100.0 else 0.0
                CategoryShare(
                    category = category,
                    monthlyKwh = catKwh,
                    monthlyCost = catCost,
                    percentageOfTotal = pct,
                )
            }
            .sortedByDescending { it.monthlyKwh }

        val opportunities = computeVerifiableSavings(sorted.map { it.appliance })
        val totalSavingsKwh = opportunities.sumOf { it.kwhSavedPerMonth }
        val totalSavingsCost = opportunities.sumOf { it.costSavedPerMonth }
        val basisSummary = if (opportunities.isNotEmpty()) {
            "Calculated from ${opportunities.size} flexible load adjustment(s) using your entered wattage & tariff."
        } else {
            "Add flexible daily-use appliances to compute verifiable runtime savings."
        }

        return DashboardSummary(
            totalDailyKwh = totalDaily,
            totalMonthlyKwh = totalMonthly,
            totalMonthlyCost = totalCost,
            highestConsumer = sorted.firstOrNull(),
            estimatedPotentialMonthlySavingsKwh = totalSavingsKwh,
            estimatedPotentialMonthlySavingsCost = totalSavingsCost,
            savingsBasisSummary = basisSummary,
            savingsOpportunities = opportunities,
            sortedAppliances = sorted,
            categoryBreakdown = categoryGroups,
        )
    }

    /**
     * Computes only mathematically verifiable savings directly from entered appliance attributes.
     * Continuous 24h refrigeration is excluded from runtime cut assumptions so no unrealistic
     * or fabricated savings are presented.
     */
    private fun computeVerifiableSavings(sortedAppliances: List<Appliance>): List<CalculatedSavingsOpportunity> {
        val opportunities = mutableListOf<CalculatedSavingsOpportunity>()

        for (item in sortedAppliances) {
            val isContinuousCooling = item.category == ApplianceCategory.KITCHEN &&
                item.hoursPerDay >= 20.0 &&
                (item.name.contains("fridge", ignoreCase = true) ||
                    item.name.contains("refrigerator", ignoreCase = true))

            if (isContinuousCooling) continue

            if (item.category == ApplianceCategory.LAUNDRY && item.daysPerMonth >= 12) {
                val reducedDays = 2
                val kwhSaved = item.dailyKwh * reducedDays
                val costSaved = kwhSaved * item.tariffPerKwh
                opportunities.add(
                    CalculatedSavingsOpportunity(
                        applianceName = item.name,
                        actionSummary = "Consolidate loads to skip $reducedDays wash days/month",
                        mathBasis = "${Formatters.kwh(item.dailyKwh)}/day × $reducedDays days × ₹${Formatters.decimal(item.tariffPerKwh)}/kWh",
                        kwhSavedPerMonth = kwhSaved,
                        costSavedPerMonth = costSaved,
                    )
                )
                continue
            }

            if (item.hoursPerDay >= 2.0) {
                val hoursTrimmed = min(1.0, item.hoursPerDay * 0.25)
                val kwhSaved = ((item.watts * item.quantity * hoursTrimmed) / 1000.0) * item.daysPerMonth
                val costSaved = kwhSaved * item.tariffPerKwh
                opportunities.add(
                    CalculatedSavingsOpportunity(
                        applianceName = item.name,
                        actionSummary = "Reduce daily runtime by ${Formatters.hours(hoursTrimmed)}",
                        mathBasis = "${item.totalRatedWatts.toInt()}W × ${Formatters.decimal(hoursTrimmed)}h/day × ${item.daysPerMonth}d × ₹${Formatters.decimal(item.tariffPerKwh)}",
                        kwhSavedPerMonth = kwhSaved,
                        costSavedPerMonth = costSaved,
                    )
                )
            }
        }
        return opportunities.take(3)
    }
}

object Formatters {
    private val oneDec = DecimalFormat("#,##0.0")
    private val twoDec = DecimalFormat("#,##0.00")
    private val currencyFormat = DecimalFormat("#,##0")
    private val currencyTwoDec = DecimalFormat("#,##0.00")

    fun kwh(value: Double): String = "${twoDec.format(value)} kWh"
    fun kwhShort(value: Double): String = "${oneDec.format(value)} kWh"
    fun inr(value: Double): String = if (value >= 100.0) {
        "₹${currencyFormat.format(value)}"
    } else {
        "₹${currencyTwoDec.format(value)}"
    }

    fun decimal(value: Double): String = oneDec.format(value)
    fun percent(value: Double): String = "${oneDec.format(value)}%"
    fun hours(value: Double): String = if (value == 1.0) "1.0 hr" else "${oneDec.format(value)} hrs"
}
