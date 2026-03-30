package com.has.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.has.android.theme.*
import com.has.domain.LineProduct
import kotlinx.coroutines.delay

@Composable
fun LineChip(lineName: String, product: LineProduct, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .background(Surface3, RoundedCornerShape(8.dp))
            .border(0.5.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text     = vehicleEmoji(product),
            fontSize = 14.sp,
        )
        Text(
            text       = lineName,
            color      = Amber,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize   = 14.sp,
        )
    }
}

@Composable
fun ArrivalBadge(minutes: Int, modifier: Modifier = Modifier) {
    val color = when {
        minutes <= 2 -> LineRed
        minutes <= 5 -> Amber
        else         -> TextPrimary
    }
    // Blink if leaving NOW
    var visible by remember { mutableStateOf(true) }
    if (minutes <= 1) {
        LaunchedEffect(Unit) {
            while (true) {
                delay(500)
                visible = !visible
            }
        }
    }

    Column(
        modifier            = modifier,
        horizontalAlignment = Alignment.End,
    ) {
        Text(
            text       = if (visible || minutes > 1) minutes.toString() else "",
            color      = color,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize   = 24.sp,
            lineHeight  = 24.sp,
        )
        Text(
            text     = "min",
            color    = TextDim,
            fontSize = 10.sp,
            letterSpacing = 1.sp,
        )
    }
}

@Composable
fun SpinningRefreshButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
) {
    val rotation by produceState(0f, isLoading) {
        if (isLoading) {
            var r = 0f
            while (true) {
                delay(16)
                r += 6f
                value = r
            }
        }
    }

    IconButton(
        onClick  = onClick,
        modifier = modifier.size(36.dp),
    ) {
        Icon(
            imageVector        = Icons.Default.Refresh,
            contentDescription = "Refresh",
            tint               = if (isLoading) Amber else TextDim,
            modifier           = Modifier.rotate(rotation),
        )
    }
}

fun vehicleEmoji(product: LineProduct): String = when (product) {
    LineProduct.BUS      -> "🚌"
    LineProduct.SUBURBAN -> "🚆"
    LineProduct.SUBWAY   -> "🚇"
    LineProduct.TRAM     -> "🚊"
    LineProduct.FERRY    -> "⛴"
    LineProduct.REGIONAL -> "🚂"
    LineProduct.UNKNOWN  -> "🚐"
}
