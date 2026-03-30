package com.has.android.ui.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.has.android.theme.Amber
import com.has.android.theme.LineRed
import com.has.android.theme.Surface
import com.has.android.theme.Surface2
import com.has.android.theme.Surface3
import com.has.android.theme.TextDim
import com.has.android.theme.TextPrimary
import com.has.domain.Route
import com.has.domain.Stop
import com.has.presentation.AdminViewModel
import org.koin.compose.koinInject

@Composable
fun AdminScreen(vm: AdminViewModel = koinInject()) {
    val routes by vm.routes.collectAsStateWithLifecycle()

    var showAddSheet   by remember { mutableStateOf(false) }
    var editingRoute   by remember { mutableStateOf<Route?>(null) }
    var deletingRoute  by remember { mutableStateOf<Route?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Surface),
    ) {
        // ── Top bar ──────────────────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Column {
                Text(
                    text       = "Routes",
                    color      = Amber,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize   = 26.sp,
                )
                Text("MANAGE YOUR STOPS", color = TextDim, fontSize = 10.sp, letterSpacing = 2.sp)
            }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.06f))

        // ── Route list ───────────────────────────────────────────────────────
        LazyColumn(
            modifier            = Modifier.weight(1f),
            contentPadding      = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (routes.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(top = 80.dp), contentAlignment = Alignment.Center) {
                        Text("No routes yet.", color = TextDim, fontSize = 14.sp)
                    }
                }
            }
            items(routes, key = { it.id }) { route ->
                AdminRouteCard(
                    route    = route,
                    onEdit   = { editingRoute = route; showAddSheet = true },
                    onDelete = { deletingRoute = route },
                )
            }
        }

        // ── Add button ───────────────────────────────────────────────────────
        Button(
            onClick  = { editingRoute = null; showAddSheet = true },
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .height(52.dp),
            shape  = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Amber, contentColor = Color(0xFF1A1000)),
        ) {
            Text("+ Add route", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        }
    }

    // ── Add / Edit bottom sheet ───────────────────────────────────────────
    if (showAddSheet) {
        RouteFormSheet(
            existingRoute = editingRoute,
            vm            = vm,
            onDismiss     = { showAddSheet = false; editingRoute = null },
        )
    }

    // ── Delete confirmation dialog ────────────────────────────────────────
    deletingRoute?.let { route ->
        AlertDialog(
            onDismissRequest = { deletingRoute = null },
            containerColor   = Surface2,
            title = { Text("Delete route?", color = TextPrimary, fontFamily = FontFamily.Monospace) },
            text  = { Text("\"${route.name}\" will be removed.", color = TextDim) },
            confirmButton = {
                TextButton(onClick = { vm.deleteRoute(route.id); deletingRoute = null }) {
                    Text("Delete", color = LineRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingRoute = null }) {
                    Text("Cancel", color = TextDim)
                }
            },
        )
    }
}

@Composable
private fun AdminRouteCard(route: Route, onEdit: () -> Unit, onDelete: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Surface2, RoundedCornerShape(14.dp))
            .border(0.5.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text       = route.name,
                color      = TextPrimary,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize   = 15.sp,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text     = "${route.sourceStop.name} → ${route.destinationName}",
                color    = TextDim,
                fontSize = 11.sp,
                maxLines = 1,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Edit, "Edit", tint = TextDim)
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Delete, "Delete", tint = LineRed.copy(alpha = 0.7f))
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Route add / edit form (ModalBottomSheet)
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RouteFormSheet(
    existingRoute: Route?,
    vm: AdminViewModel,
    onDismiss: () -> Unit,
) {
    val nearbyStops           by vm.nearbyStops.collectAsStateWithLifecycle()
    val sourceLocationResults by vm.sourceLocationResults.collectAsStateWithLifecycle()
    val destLocationResults   by vm.destLocationResults.collectAsStateWithLifecycle()
    val isBusy                by vm.isBusy.collectAsStateWithLifecycle()
    val nearbyError           by vm.nearbyError.collectAsStateWithLifecycle()

    var name             by remember { mutableStateOf(existingRoute?.name ?: "") }
    var selectedSource   by remember { mutableStateOf<Stop?>(existingRoute?.sourceStop) }
    var destQuery      by remember { mutableStateOf(existingRoute?.destinationName ?: "") }
    var selectedDest   by remember { mutableStateOf<Stop?>(null) }

    // Source picker: phase 1 = address search, phase 2 = nearby stop selection
    var sourceQuery      by remember { mutableStateOf("") }
    var selectedLocation by remember { mutableStateOf<Stop?>(null) }

    LaunchedEffect(selectedLocation) {
        selectedLocation?.let { vm.loadNearbyStops(it.lat, it.lng) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor   = Surface2,
        dragHandle       = { BottomSheetDefaults.DragHandle(color = Color.White.copy(0.15f)) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text       = if (existingRoute != null) "Edit route" else "Add route",
                color      = Amber,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize   = 18.sp,
            )

            // Route name
            FormField(label = "ROUTE NAME") {
                OutlinedTextField(
                    value         = name,
                    onValueChange = { name = it.take(12) },
                    placeholder   = { Text("e.g. BOS, Gym, Work…", color = TextDim) },
                    singleLine    = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    colors        = hasTextFieldColors(),
                    modifier      = Modifier.fillMaxWidth(),
                )
            }

            // Source stop picker — phase 1: address search, phase 2: nearby stop selection
            FormField(label = "SOURCE STOP") {
                when {
                    selectedSource != null -> {
                        OutlinedButton(
                            onClick = { selectedSource = null; selectedLocation = null; sourceQuery = "" },
                            shape   = RoundedCornerShape(10.dp),
                            colors  = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                            border  = androidx.compose.foundation.BorderStroke(0.5.dp, Amber.copy(0.3f)),
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                        ) {
                            Text("📍 ${selectedSource!!.name}", fontSize = 13.sp)
                        }
                    }
                    selectedLocation != null -> {
                        // Phase 2: show stops near the chosen location
                        Text(
                            text     = "Stops near: ${selectedLocation!!.name}",
                            color    = TextDim,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                        when {
                            isBusy -> Box(
                                modifier         = Modifier.fillMaxWidth().height(52.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                androidx.compose.material3.CircularProgressIndicator(
                                    modifier    = Modifier.size(24.dp),
                                    color       = Amber,
                                    strokeWidth = 2.dp,
                                )
                            }
                            nearbyStops.isEmpty() -> Text(
                                text     = nearbyError?.let { "Error: $it" } ?: "No stops found nearby.",
                                color    = TextDim,
                                fontSize = 13.sp,
                            )
                            else -> LazyColumn(
                                modifier            = Modifier.heightIn(max = 200.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                items(nearbyStops) { stop ->
                                    StopPickerItem(stop = stop, onClick = { selectedSource = stop })
                                }
                            }
                        }
                        TextButton(onClick = { selectedLocation = null; sourceQuery = "" }) {
                            Text("← Back to address search", color = Amber, fontSize = 12.sp)
                        }
                    }
                    else -> {
                        // Phase 1: type an address to find nearby stops
                        OutlinedTextField(
                            value         = sourceQuery,
                            onValueChange = { sourceQuery = it; vm.searchSourceLocation(it) },
                            placeholder   = { Text("Search address or place…", color = TextDim) },
                            singleLine    = true,
                            colors        = hasTextFieldColors(),
                            modifier      = Modifier.fillMaxWidth(),
                        )
                        if (sourceLocationResults.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            LazyColumn(
                                modifier            = Modifier.heightIn(max = 180.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                items(sourceLocationResults) { loc ->
                                    StopPickerItem(stop = loc, onClick = { selectedLocation = loc })
                                }
                            }
                        }
                    }
                }
            }

            // Destination — pick any address via Nominatim, use its coordinates directly
            FormField(label = "DESTINATION") {
                if (selectedDest != null) {
                    OutlinedButton(
                        onClick  = { selectedDest = null; destQuery = "" },
                        shape    = RoundedCornerShape(10.dp),
                        colors   = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                        border   = androidx.compose.foundation.BorderStroke(0.5.dp, Amber.copy(0.3f)),
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                    ) {
                        Text("📍 ${selectedDest!!.name}", fontSize = 13.sp)
                    }
                } else {
                    OutlinedTextField(
                        value         = destQuery,
                        onValueChange = { destQuery = it; vm.searchDestination(it) },
                        placeholder   = { Text("Search address or place…", color = TextDim) },
                        singleLine    = true,
                        colors        = hasTextFieldColors(),
                        modifier      = Modifier.fillMaxWidth(),
                    )
                    if (destLocationResults.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        LazyColumn(
                            modifier            = Modifier.heightIn(max = 180.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(destLocationResults) { loc ->
                                StopPickerItem(stop = loc, onClick = {
                                    selectedDest = loc
                                    destQuery    = loc.name
                                })
                            }
                        }
                    }
                }
            }

            // Actions
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick  = onDismiss,
                    modifier = Modifier.weight(1f).height(50.dp),
                    shape    = RoundedCornerShape(12.dp),
                    colors   = ButtonDefaults.outlinedButtonColors(contentColor = TextDim),
                    border   = androidx.compose.foundation.BorderStroke(0.5.dp, Color.White.copy(0.08f)),
                ) { Text("Cancel") }

                Button(
                    onClick = {
                        val src  = selectedSource ?: return@Button
                        val dest = selectedDest   ?: return@Button
                        if (name.isBlank()) return@Button
                        if (existingRoute != null) {
                            vm.updateRoute(existingRoute.id, name, src, dest.name, dest.lat, dest.lng)
                        } else {
                            vm.addRoute(name, src, dest.name, dest.lat, dest.lng)
                        }
                        onDismiss()
                    },
                    modifier = Modifier.weight(2f).height(50.dp),
                    shape    = RoundedCornerShape(12.dp),
                    colors   = ButtonDefaults.buttonColors(containerColor = Amber, contentColor = Color(0xFF1A1000)),
                ) { Text("Save route", fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

@Composable
private fun FormField(label: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, color = TextDim, fontSize = 10.sp, letterSpacing = 1.sp)
        content()
    }
}

@Composable
private fun StopPickerItem(stop: Stop, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Surface3, RoundedCornerShape(10.dp))
            .border(0.5.dp, Color.White.copy(0.08f), RoundedCornerShape(10.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("📍", fontSize = 16.sp)
        Column(modifier = Modifier.weight(1f)) {
            Text(stop.name, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }
        TextButton(onClick = onClick, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
            Text("Select", color = Amber, fontSize = 13.sp)
        }
    }
}

@Composable
private fun hasTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor   = Amber,
    unfocusedBorderColor = Color.White.copy(0.08f),
    focusedTextColor     = TextPrimary,
    unfocusedTextColor   = TextPrimary,
    cursorColor          = Amber,
    focusedContainerColor   = Surface3,
    unfocusedContainerColor = Surface3,
)
