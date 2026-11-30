package com.example.data

import com.example.model.Appliance
import com.example.model.ApplianceCategory
import java.util.UUID

data class AppliancePreset(
    val name: String,
    val category: ApplianceCategory,
    val watts: Double,
    val quantity: Int,
    val hoursPerDay: Double,
    val daysPerMonth: Int,
)

object DemoAppliances {
    const val DEFAULT_TARIFF_INR = 8.0

    fun createDemoSet(tariffPerKwh: Double = DEFAULT_TARIFF_INR): List<Appliance> = listOf(
        Appliance(
            id = "demo-ac",
            name = "Air Conditioner",
            category = ApplianceCategory.COOLING,
            watts = 1500.0,
            quantity = 1,
            hoursPerDay = 8.0,
            daysPerMonth = 30,
            tariffPerKwh = tariffPerKwh,
        ),
        Appliance(
            id = "demo-fridge",
            name = "Refrigerator",
            category = ApplianceCategory.KITCHEN,
            watts = 180.0,
            quantity = 1,
            hoursPerDay = 24.0,
            daysPerMonth = 30,
            tariffPerKwh = tariffPerKwh,
        ),
        Appliance(
            id = "demo-laptop",
            name = "Laptop",
            category = ApplianceCategory.COMPUTING,
            watts = 65.0,
            quantity = 2,
            hoursPerDay = 7.0,
            daysPerMonth = 26,
            tariffPerKwh = tariffPerKwh,
        ),
        Appliance(
            id = "demo-tv",
            name = "Television",
            category = ApplianceCategory.ENTERTAINMENT,
            watts = 120.0,
            quantity = 1,
            hoursPerDay = 5.0,
            daysPerMonth = 30,
            tariffPerKwh = tariffPerKwh,
        ),
        Appliance(
            id = "demo-lights",
            name = "Lights",
            category = ApplianceCategory.LIGHTING,
            watts = 12.0,
            quantity = 8,
            hoursPerDay = 6.0,
            daysPerMonth = 30,
            tariffPerKwh = tariffPerKwh,
        ),
        Appliance(
            id = "demo-washer",
            name = "Washing Machine",
            category = ApplianceCategory.LAUNDRY,
            watts = 500.0,
            quantity = 1,
            hoursPerDay = 1.0,
            daysPerMonth = 20,
            tariffPerKwh = tariffPerKwh,
        ),
    )

    val quickPresets = listOf(
        AppliancePreset("Air Conditioner", ApplianceCategory.COOLING, 1500.0, 1, 8.0, 30),
        AppliancePreset("Refrigerator", ApplianceCategory.KITCHEN, 180.0, 1, 24.0, 30),
        AppliancePreset("Ceiling Fan", ApplianceCategory.COOLING, 75.0, 3, 10.0, 30),
        AppliancePreset("Water Geyser", ApplianceCategory.HEATING, 2000.0, 1, 0.75, 30),
        AppliancePreset("Television", ApplianceCategory.ENTERTAINMENT, 120.0, 1, 5.0, 30),
        AppliancePreset("Washing Machine", ApplianceCategory.LAUNDRY, 500.0, 1, 1.0, 20),
        AppliancePreset("Laptop", ApplianceCategory.COMPUTING, 65.0, 1, 7.0, 26),
        AppliancePreset("LED Lights", ApplianceCategory.LIGHTING, 12.0, 6, 6.0, 30),
    )

    fun newId(): String = UUID.randomUUID().toString()
}
