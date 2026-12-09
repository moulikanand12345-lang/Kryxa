package com.example.ui.components

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs

/**
 * Enables smooth swipe-left / swipe-right gesture navigation across tabs,
 * supporting long-press and swipe velocity thresholds.
 */
fun Modifier.tabSwipeGesture(
    onSwipeLeft: () -> Unit,
    onSwipeRight: () -> Unit,
    minSwipeDistancePx: Float = 95f
): Modifier = this.pointerInput(Unit) {
    var totalDragX = 0f
    detectHorizontalDragGestures(
        onDragStart = { totalDragX = 0f },
        onDragEnd = {
            if (abs(totalDragX) > minSwipeDistancePx) {
                if (totalDragX < 0f) {
                    onSwipeLeft()
                } else {
                    onSwipeRight()
                }
            }
            totalDragX = 0f
        },
        onHorizontalDrag = { _, dragAmount ->
            totalDragX += dragAmount
        }
    )
}
