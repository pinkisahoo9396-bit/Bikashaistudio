package com.example.ui.screens.samyambrain

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.globalstudio.AutonomousProductionOrder
import com.example.globalstudio.ExecutiveBrainRole
import com.example.globalstudio.FilmPipelineStage
import com.example.globalstudio.GlobalEntertainmentRepository
import com.example.globalstudio.GlobalStudioConstants
import com.example.globalstudio.MotionActingCapabilityMatrix
import com.example.globalstudio.ProductionDepartment
import com.example.globalstudio.RevenueStreamType

@Composable
fun GlobalEntertainmentHubTab(
    verifiedRevenueInr: Double,
    onOpenStudioRoute: (String) -> Unit,
    onNotify: (String, Boolean) -> Unit
) {
    val context = LocalContext.current
    val repo = remember(context) { GlobalEntertainmentRepository(context.applicationContext) }
    var orders by remember { mutableStateOf(repo.loadOrders()) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var preselectedDept by remember { mutableStateOf(ProductionDepartment.CINEMA_STUDIO) }

    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().testTag("global_hub_list")
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.MovieFilter, contentDescription = "Global AI Entertainment Hub", tint = MaterialTheme.colorScheme.primary)
                        Text("Global AI Entertainment & OTT Hub", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        "Monthly Target: ₹10,00,000+ (लक्ष्य, गारंटी नहीं) • Verified Actual Revenue: ₹$verifiedRevenueInr • Actual Cost: ₹0.00",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Default.Warning, contentDescription = "Resource reality", tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(16.dp))
                            Text(GlobalStudioConstants.REALITY_RESOURCE_NOTICE_HI, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Default.Gavel, contentDescription = "IT Act 67A compliance", tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(16.dp))
                            Text(GlobalStudioConstants.IT_ACT_67A_NOTICE_HI, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                    Button(
                        onClick = {
                            preselectedDept = ProductionDepartment.CINEMA_STUDIO
                            showCreateDialog = true
                        },
                        modifier = Modifier.fillMaxWidth().testTag("global_hub_new_order_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "New production order", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Start 14-Stage Autonomous Production")
                    }
                }
            }
        }

        item {
            MicroDramaStudioCard(onNotify = onNotify)
        }

        if (orders.isNotEmpty()) {
            item { Text("Active 14-Stage Production Orders (${orders.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
            items(orders, key = { it.orderId }) { order ->
                ProductionOrderCard(
                    order = order,
                    onAdvance = {
                        repo.advanceOrderStage(order.orderId, hasFreeGpuReady = false, hasDeviceVerified = false)
                            .onSuccess { updated ->
                                orders = repo.loadOrders()
                                onNotify("Advanced '${updated.title}' → Stage ${updated.currentStage.step}: ${updated.currentStage.title}", false)
                            }
                            .onFailure { err ->
                                orders = repo.loadOrders()
                                onNotify(err.message ?: "Stage gated.", true)
                            }
                    }
                )
            }
        }

        item { Text("10 Autonomous Production Departments", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
        items(ProductionDepartment.entries) { dept ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${dept.title} • ${dept.defaultStatus.label}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        Text(dept.scope, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row {
                        TextButton(onClick = {
                            preselectedDept = dept
                            showCreateDialog = true
                        }) { Text("Queue") }
                        TextButton(onClick = { onOpenStudioRoute(dept.linkedRoute) }) { Text("Open") }
                    }
                }
            }
        }

        item { Text("14-Stage Automatic Film Pipeline", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
        item {
            Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilmPipelineStage.entries.forEach { st ->
                        val tag = when {
                            st.requiresExternalCompute -> " [FREE GPU]"
                            st.requiresOwnerOrDeviceGate -> " [DEVICE/OWNER GATE]"
                            else -> " [LOCAL/AI LOGIC]"
                        }
                        Text("${st.step}. ${st.title}$tag", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        item { Text("10 Motion & AI Acting Capabilities (Honest Status)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
        items(MotionActingCapabilityMatrix.ALL_10_CAPABILITIES, key = { it.id }) { cap ->
            Card(shape = RoundedCornerShape(10.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(modifier = Modifier.padding(10.dp).fillMaxWidth()) {
                    Text("${cap.name} (${cap.status.label})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text(cap.detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item { Text("11 Executive Brain Roles", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
        item {
            Card(shape = RoundedCornerShape(10.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ExecutiveBrainRole.entries.forEach { role ->
                        Text("• ${role.title} — ${role.linkedDomain}", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        item { Text("8 Global OTT Revenue Streams (Verified Payments Only)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
        item {
            Card(shape = RoundedCornerShape(10.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    RevenueStreamType.entries.forEach { rev ->
                        Text("• ${rev.label} — OWNER SETUP REQUIRED", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateProductionOrderDialog(
            initialDept = preselectedDept,
            onDismiss = { showCreateDialog = false },
            onSubmit = { title, dept, lang, consent, adultOnly ->
                repo.createProductionOrder(title, dept, lang, consent, adultOnly, estimatedCostInr = 0.0)
                    .onSuccess { created ->
                        orders = repo.loadOrders()
                        onNotify("Created '${created.title}' in ${created.department.title} (${created.blockedReason ?: "Stage 1 ready"}).", false)
                    }
                    .onFailure { err ->
                        onNotify(err.message ?: "Blocked by compliance gate.", true)
                    }
            }
        )
    }
}

@Composable
private fun ProductionOrderCard(
    order: AutonomousProductionOrder,
    onAdvance: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(order.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "${order.department.title} • ${order.primaryLanguage.uppercase()} • Stage ${order.currentStage.step}/14: ${order.currentStage.title}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                OutlinedButton(onClick = onAdvance) { Text("Next") }
            }
            order.blockedReason?.let { reason ->
                Text("Gate: $reason", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun CreateProductionOrderDialog(
    initialDept: ProductionDepartment,
    onDismiss: () -> Unit,
    onSubmit: (title: String, dept: ProductionDepartment, lang: String, consent: String, adultOnly: Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var selectedDept by remember { mutableStateOf(initialDept) }
    var lang by remember { mutableStateOf("hi") }
    var consentId by remember { mutableStateOf("") }
    var adultOnly by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Autonomous Production Order") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Department", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ProductionDepartment.entries) { d ->
                        FilterChip(
                            selected = selectedDept == d,
                            onClick = { selectedDept = d },
                            label = { Text(d.title, maxLines = 1) }
                        )
                    }
                }
                OutlinedTextField(title, { title = it }, label = { Text("Title (non-explicit)") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("global_order_title_input"))
                OutlinedTextField(lang, { lang = it }, label = { Text("Primary Language (hi/en/or)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (selectedDept.requiresAdultConsentGate) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = adultOnly, onCheckedChange = { adultOnly = it })
                        Text("Verified 18+ adults only (IT Act 67A compliant)", style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedTextField(consentId, { consentId = it }, label = { Text("Consent Attestation ID (Mandatory)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(title, selectedDept, lang, consentId, adultOnly)
                    onDismiss()
                },
                modifier = Modifier.testTag("global_order_confirm_btn")
            ) { Text("Create (₹0.00)") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
