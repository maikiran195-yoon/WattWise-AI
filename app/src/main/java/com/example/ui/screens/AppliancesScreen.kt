package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Dataset
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Appliance
import com.example.model.ApplianceCategory
import com.example.model.ApplianceShare
import com.example.model.Formatters
import com.example.ui.WattWiseUiState
import com.example.ui.components.EstimatedVsMeasuredBadge
import com.example.ui.theme.EnergyChartPalette
import com.example.ui.theme.MetricNumberStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppliancesScreen(
    uiState: WattWiseUiState,
    onSelectCategoryFilter: (ApplianceCategory?) -> Unit,
    onAddAppliance: () -> Unit,
    onEditAppliance: (Appliance) -> Unit,
    onDeleteAppliance: (String) -> Unit,
    onLoadDemoData: () -> Unit,
    onClearAll: () -> Unit,
    onBackToDashboard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBackToDashboard)

    val sortedAll = uiState.summary.sortedAppliances
    val filteredList = if (uiState.selectedCategoryFilter == null) {
        sortedAll
    } else {
        sortedAll.filter { it.appliance.category == uiState.selectedCategoryFilter }
    }
    val availableCategories = sortedAll.map { it.appliance.category }.distinct()

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWideTable = maxWidth >= 780.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Appliance Inventory",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Sorted highest to lowest estimated monthly consumption",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            EstimatedVsMeasuredBadge(compact = true)
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = onAddAppliance,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("appliances_add_button"),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Appliance")
                            }

                            FilledTonalButton(
                                onClick = onLoadDemoData,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("appliances_load_demo_button"),
                            ) {
                                Icon(Icons.Rounded.Dataset, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Load Demo Data")
                            }

                            if (sortedAll.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = onClearAll,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("appliances_clear_button"),
                                ) {
                                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Clear All")
                                }
                            }
                        }
                    }
                }
            }

            if (availableCategories.isNotEmpty()) {
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item {
                            FilterChip(
                                selected = uiState.selectedCategoryFilter == null,
                                onClick = { onSelectCategoryFilter(null) },
                                label = { Text("All (${sortedAll.size})") },
                            )
                        }
                        items(availableCategories) { category ->
                            FilterChip(
                                selected = uiState.selectedCategoryFilter == category,
                                onClick = {
                                    onSelectCategoryFilter(
                                        if (uiState.selectedCategoryFilter == category) null else category
                                    )
                                },
                                label = { Text(category.label) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = category.icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                            )
                        }
                    }
                }
            }

            if (filteredList.isEmpty()) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp),
                            )
                            Text(
                                text = if (sortedAll.isEmpty()) {
                                    "No appliances added yet"
                                } else {
                                    "No appliances match this category"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Add an appliance or load the demo household set to compare energy usage.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else if (isWideTable) {
                item {
                    ApplianceDesktopTableCard(
                        items = filteredList,
                        onEditAppliance = onEditAppliance,
                        onDeleteAppliance = onDeleteAppliance,
                    )
                }
            } else {
                items(
                    items = filteredList,
                    key = { it.appliance.id },
                ) { share ->
                    ApplianceMobileCard(
                        share = share,
                        onEdit = { onEditAppliance(share.appliance) },
                        onDelete = { onDeleteAppliance(share.appliance.id) },
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(72.dp))
            }
        }
    }
}

@Composable
private fun ApplianceDesktopTableCard(
    items: List<ApplianceShare>,
    onEditAppliance: (Appliance) -> Unit,
    onDeleteAppliance: (String) -> Unit,
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Table Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Appliance", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(2.1f))
                Text("Power", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                Text("Daily Hrs", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1.1f))
                Text("Monthly kWh", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1.2f))
                Text("Est. Cost", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1.1f))
                Text("% Share", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1.2f))
                Spacer(modifier = Modifier.width(96.dp))
            }

            items.forEachIndexed { idx, share ->
                val app = share.appliance
                val accent = EnergyChartPalette[(share.rank - 1) % EnergyChartPalette.size]
                if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(2.1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = app.category.icon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp),
                        )
                        Column {
                            Text(
                                text = if (app.quantity > 1) "${app.name} (×${app.quantity})" else app.name,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = app.category.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Text(
                        text = "${app.totalRatedWatts.toInt()} W",
                        style = MetricNumberStyle.copy(fontSize = 13.sp),
                        modifier = Modifier.weight(1f),
                    )

                    Text(
                        text = "${Formatters.decimal(app.hoursPerDay)}h · ${app.daysPerMonth}d",
                        style = MetricNumberStyle.copy(fontSize = 13.sp),
                        modifier = Modifier.weight(1.1f),
                    )

                    Text(
                        text = Formatters.kwh(app.monthlyKwh),
                        style = MetricNumberStyle.copy(fontSize = 13.sp),
                        modifier = Modifier.weight(1.2f),
                    )

                    Text(
                        text = Formatters.inr(app.monthlyCost),
                        style = MetricNumberStyle.copy(fontSize = 13.sp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1.1f),
                    )

                    Column(
                        modifier = Modifier.weight(1.2f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = Formatters.percent(share.percentageOfTotal),
                            style = MetricNumberStyle.copy(fontSize = 12.sp),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.85f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((share.percentageOfTotal / 100.0).toFloat().coerceIn(0.05f, 1f))
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(accent),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.width(96.dp),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        IconButton(
                            onClick = { onEditAppliance(app) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("edit_appliance_${app.id}"),
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit ${app.name}")
                        }
                        IconButton(
                            onClick = { onDeleteAppliance(app.id) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("delete_appliance_${app.id}"),
                        ) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete ${app.name}",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ApplianceMobileCard(
    share: ApplianceShare,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val app = share.appliance
    val accent = EnergyChartPalette[(share.rank - 1) % EnergyChartPalette.size]

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("appliance_card_${app.id}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accent.copy(alpha = 0.14f),
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = app.category.icon,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Column {
                        Text(
                            text = if (app.quantity > 1) "${app.name} (×${app.quantity})" else app.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "#${share.rank} consumer · ${app.category.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Row {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("edit_appliance_${app.id}"),
                    ) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit ${app.name}")
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("delete_appliance_${app.id}"),
                    ) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete ${app.name}",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                MetricCell("Power", "${app.totalRatedWatts.toInt()} W")
                MetricCell("Daily Hrs", "${Formatters.decimal(app.hoursPerDay)}h × ${app.daysPerMonth}d")
                MetricCell("Monthly", Formatters.kwhShort(app.monthlyKwh))
                MetricCell("Est. Cost", Formatters.inr(app.monthlyCost), highlight = true)
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Share of total consumption",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = Formatters.percent(share.percentageOfTotal),
                        style = MetricNumberStyle.copy(fontSize = 12.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((share.percentageOfTotal / 100.0).toFloat().coerceIn(0.04f, 1f))
                            .height(7.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(accent),
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricCell(
    label: String,
    value: String,
    highlight: Boolean = false,
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MetricNumberStyle.copy(fontSize = 13.sp),
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}
