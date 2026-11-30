package com.example

import com.example.data.DemoAppliances
import com.example.model.Appliance
import com.example.model.ApplianceCategory
import com.example.model.EnergyCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EnergyCalculatorTest {

    @Test
    fun applianceFormulas_matchExactSpecification() {
        val ac = Appliance(
            id = "ac-1",
            name = "Air Conditioner",
            category = ApplianceCategory.COOLING,
            watts = 1500.0,
            quantity = 1,
            hoursPerDay = 8.0,
            daysPerMonth = 30,
            tariffPerKwh = 8.0,
        )

        // Daily = 1500 * 1 * 8 / 1000 = 12.0 kWh
        assertEquals(12.0, ac.dailyKwh, 0.0001)
        // Monthly = 12.0 * 30 = 360.0 kWh
        assertEquals(360.0, ac.monthlyKwh, 0.0001)
        // Cost = 360.0 * 8.0 = ₹2880.0
        assertEquals(2880.0, ac.monthlyCost, 0.0001)
    }

    @Test
    fun demoSummary_sortsHighestToLowestAndSumsTo100Percent() {
        val summary = EnergyCalculator.summarize(DemoAppliances.createDemoSet(8.0))
        assertEquals(6, summary.sortedAppliances.size)
        assertEquals("Air Conditioner", summary.highestConsumer?.appliance?.name)

        for (i in 0 until summary.sortedAppliances.size - 1) {
            assertTrue(
                summary.sortedAppliances[i].appliance.monthlyKwh >=
                    summary.sortedAppliances[i + 1].appliance.monthlyKwh
            )
        }

        val totalPct = summary.sortedAppliances.sumOf { it.percentageOfTotal }
        assertEquals(100.0, totalPct, 0.01)
    }
}
