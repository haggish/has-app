package com.has.android.ui.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.has.android.theme.*
import com.has.android.ui.components.*
import com.has.presentation.MainViewModel
import com.has.presentation.RouteUiItem
import org.koin.compose.koinInject

@Composable
fun MainScreen(vm: MainViewModel = koinInject()) {
    val items by vm.uiItems.collectAsStateWithLifecycle()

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
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment     = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text       = "HÄS",
                    color      = Amber,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize   = 26.sp,
                )
                Text(
                    text      = "NEXT DEPARTURE",
                    color     = TextDim,
                    fontSize  = 10.sp,
                    letterSpacing = 2.sp,
                )
            }
            IconButton(onClick = { vm.refreshAll() }) {
                Icon(Icons.Default.Refresh, "Refresh all", tint = TextPrimary)
            }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.06f))

        // ── Route list ───────────────────────────────────────────────────────
        if (items.isEmpty()) {
            EmptyState(modifier = Modifier.weight(1f))
        } else {
            LazyColumn(
                modifier            = Modifier.weight(1f),
                contentPadding      = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(items, key = { it.route.id }) { item ->
                    AnimatedVisibility(visible = true, enter = fadeIn()) {
                        RouteCard(item = item, onRefresh = { vm.refreshRoute(item.route) })
                    }
                }
            }
        }

        // ── Live ticker ──────────────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Surface3)
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment     = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(LineGreen, RoundedCornerShape(50)),
            )
            Text("Live · updates every 60 s", color = TextDim, fontSize = 11.sp, letterSpacing = 0.5.sp)
        }
    }
}

@Composable
private fun RouteCard(item: RouteUiItem, onRefresh: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Surface2)
            .border(0.5.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
            // Amber left accent
            .then(
                Modifier.border(
                    width = 3.dp,
                    color = Amber,
                    shape = RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp),
                )
            )
            .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Route info
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text       = item.route.name,
                color      = TextPrimary,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize   = 14.sp,
                letterSpacing = 0.5.sp,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text     = "${item.route.sourceStop.name} → ${item.route.destinationName}",
                color    = TextDim,
                fontSize = 11.sp,
                maxLines = 1,
            )
        }

        // Line chip / loading
        val departure = item.departure
        if (item.isLoading) {
            CircularProgressIndicator(
                modifier  = Modifier.size(20.dp),
                color     = Amber,
                strokeWidth = 2.dp,
            )
        } else if (departure != null) {
            LineChip(departure.lineName, departure.lineProduct)
        }

        // Minutes
        if (departure != null) {
            ArrivalBadge(minutes = departure.minutesUntilArrival)
        } else if (item.hasError) {
            Text("–", color = LineRed, fontFamily = FontFamily.Monospace, fontSize = 20.sp)
        }

        // Per-row refresh
        SpinningRefreshButton(onClick = onRefresh, isLoading = item.isLoading)
    }
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier            = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("🚏", fontSize = 40.sp)
        Spacer(Modifier.height(12.dp))
        Text(
            text      = "No routes yet.\nGo to Routes to add one.",
            color     = TextDim,
            fontSize  = 14.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            lineHeight = 22.sp,
        )
    }
}
