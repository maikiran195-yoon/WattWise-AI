package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DemoAppliances
import com.example.model.Appliance
import com.example.model.ApplianceCategory
import com.example.model.Formatters
import com.example.ui.theme.MetricNumberStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddApplianceSheet(
    editingAppliance: Appliance?,
    defaultTariff: Double,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        category: ApplianceCategory,
        watts: Double,
        quantity: Int,
        hoursPerDay: Double,
        daysPerMonth: Int,
        tariffPerKwh: Double,
        existingId: String?,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember(editingAppliance) {
        mutableStateOf(editingAppliance?.name ?: "")
    }
    var category by remember(editingAppliance) {
        mutableStateOf(editingAppliance?.category ?: ApplianceCategory.COOLING)
    }
    var wattsText by remember(editingAppliance) {
        mutableStateOf(editingAppliance?.watts?.let { cleanNumberText(it) } ?: "")
    }
    var quantity by remember(editingAppliance) {
        mutableIntStateOf(editingAppliance?.quantity ?: 1)
    }
    var hoursText by remember(editingAppliance) {
        mutableStateOf(editingAppliance?.hoursPerDay?.let { cleanNumberText(it) } ?: "")
    }
    var daysText by remember(editingAppliance) {
        mutableStateOf(editingAppliance?.daysPerMonth?.toString() ?: "30")
    }
    var tariffText by remember(editingAppliance, defaultTariff) {
        mutableStateOf(
            cleanNumberText(editingAppliance?.tariffPerKwh ?: defaultTariff)
        )
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val parsedWatts = wattsText.toDoubleOrNull() ?: 0.0
    val parsedHours = hoursText.toDoubleOrNull() ?: 0.0
    val parsedDays = daysText.toIntOrNull() ?: 0
    val parsedTariff = tariffText.toDoubleOrNull() ?: 0.0

    val previewDailyKwh = if (parsedWatts > 0 && parsedHours > 0) {
        (parsedWatts * quantity * parsedHours) / 1000.0
    } else 0.0
    val previewMonthlyKwh = if (parsedDays > 0) previewDailyKwh * parsedDays else 0.0
    val previewMonthlyCost = if (parsedTariff > 0) previewMonthlyKwh * parsedTariff else 0.0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (editingAppliance == null) "Add Appliance" else "Edit Appliance",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Enter nameplate wattage, usage schedule, and tariff.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("close_add_appliance_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close form",
                    )
                }
            }

            if (editingAppliance == null) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Quick presets",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 2.dp),
                    ) {
                        items(DemoAppliances.quickPresets) { preset ->
                            AssistChip(
                                onClick = {
                                    name = preset.name
                                    category = preset.category
                                    wattsText = cleanNumberText(preset.watts)
                                    quantity = preset.quantity
                                    hoursText = cleanNumberText(preset.hoursPerDay)
                                    daysText = preset.daysPerMonth.toString()
                                    validationError = null
                                },
                                label = { Text(preset.name) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = preset.category.icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    validationError = null
                },
                label = { Text("Appliance Name") },
                placeholder = { Text("e.g., Split Air Conditioner") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("appliance_name_input"),
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(ApplianceCategory.entries) { itemCategory ->
                        FilterChip(
                            selected = category == itemCategory,
                            onClick = { category = itemCategory },
                            label = { Text(itemCategory.label) },
                            leadingIcon = {
                                Icon(
                                    imageVector = itemCategory.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = wattsText,
                    onValueChange = { input ->
                        wattsText = input.filter { it.isDigit() || it == '.' }
                        validationError = null
                    },
                    label = { Text("Power (Watts)") },
                    placeholder = { Text("1500") },
                    suffix = { Text("W") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("appliance_watts_input"),
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Quantity",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        FilledTonalIconButton(
                            onClick = { if (quantity > 1) quantity -= 1 },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("quantity_decrease_button"),
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity")
                        }
                        Text(
                            text = quantity.toString(),
                            style = MetricNumberStyle.copy(fontSize = 18.sp),
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                        FilledTonalIconButton(
                            onClick = { if (quantity < 99) quantity += 1 },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("quantity_increase_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase quantity")
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = hoursText,
                    onValueChange = { input ->
                        hoursText = input.filter { it.isDigit() || it == '.' }
                        validationError = null
                    },
                    label = { Text("Hours / day") },
                    placeholder = { Text("8") },
                    suffix = { Text("h") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("appliance_hours_input"),
                )

                OutlinedTextField(
                    value = daysText,
                    onValueChange = { input ->
                        daysText = input.filter { it.isDigit() }
                        validationError = null
                    },
                    label = { Text("Days / month") },
                    placeholder = { Text("30") },
                    suffix = { Text("d") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("appliance_days_input"),
                )
            }

            OutlinedTextField(
                value = tariffText,
                onValueChange = { input ->
                    tariffText = input.filter { it.isDigit() || it == '.' }
                    validationError = null
                },
                label = { Text("Electricity Tariff (₹ per kWh)") },
                placeholder = { Text("8.0") },
                prefix = { Text("₹ ") },
                suffix = { Text("/ kWh") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("appliance_tariff_input"),
            )

            // Live Calculation Preview
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Live Estimated Consumption",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        PreviewMetric("Daily", Formatters.kwh(previewDailyKwh))
                        PreviewMetric("Monthly", Formatters.kwh(previewMonthlyKwh))
                        PreviewMetric("Est. Cost", Formatters.inr(previewMonthlyCost))
                    }
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError!!,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("cancel_appliance_button"),
                ) {
                    Text("Cancel")
                }

                Button(
                    onClick = {
                        val error = validateInputs(
                            name = name,
                            watts = parsedWatts,
                            hours = parsedHours,
                            days = parsedDays,
                            tariff = parsedTariff,
                        )
                        if (error != null) {
                            validationError = error
                        } else {
                            onSave(
                                name.trim(),
                                category,
                                parsedWatts,
                                quantity,
                                parsedHours,
                                parsedDays,
                                parsedTariff,
                                editingAppliance?.id,
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("save_appliance_button"),
                ) {
                    Text(if (editingAppliance == null) "Add Appliance" else "Save Changes")
                }
            }
        }
    }
}

@Composable
private fun PreviewMetric(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
        )
        Text(
            text = value,
            style = MetricNumberStyle.copy(fontSize = 15.sp),
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

private fun validateInputs(
    name: String,
    watts: Double,
    hours: Double,
    days: Int,
    tariff: Double,
): String? = when {
    name.isBlank() -> "Please enter an appliance name."
    watts <= 0.0 -> "Power rating must be greater than 0 watts."
    hours <= 0.0 || hours > 24.0 -> "Daily hours must be between 0.1 and 24."
    days !in 1..31 -> "Days used per month must be between 1 and 31."
    tariff <= 0.0 -> "Electricity tariff must be greater than ₹0."
    else -> null
}

private fun cleanNumberText(value: Double): String {
    return if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
}
