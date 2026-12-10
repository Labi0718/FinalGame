package com.example.finalgame

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
internal fun CustomerActor(customer: Customer, running: Boolean, modifier: Modifier) {
    val shake = remember { Animatable(0f) }
    var shook by remember { mutableStateOf(false) }
    LaunchedEffect(customer.mood, running) {
        if (running && customer.mood == CustomerMood.ANGRY && !shook) {
            shook = true
            shake.animateTo(0f, keyframes {
                durationMillis = 340
                -4f at 65
                4f at 130
                -3f at 195
                2f at 260
            })
        } else {
            shake.snapTo(0f)
        }
    }
    CustomerFigure(customer.slot, customer.mood, modifier.graphicsLayer {
        translationX = if (running) shake.value.dp.toPx() else 0f
    })
}

@Composable
internal fun DepartingActor(
    departure: CustomerDeparture,
    running: Boolean,
    travel: Dp,
    modifier: Modifier,
    reactionOnly: Boolean = false,
) {
    val progress by animateFloatAsState(
        targetValue = departure.ageMs.toFloat() / CUSTOMER_DEPARTURE_MS,
        animationSpec = if (running) tween(100, easing = LinearEasing) else snap(),
        label = "customer departure",
    )
    val position = modifier.graphicsLayer {
        translationX = travel.toPx() * progress
        alpha = (1f - progress * 0.7f).coerceIn(0f, 1f)
    }
    if (reactionOnly) CustomerReaction(departure.mood, position)
    else CustomerFigure(departure.customer.slot, departure.mood, position)
}

@Composable
internal fun customerDialogue(mood: CustomerMood, index: Int): String {
    val lines = stringArrayResource(when (mood) {
        CustomerMood.NORMAL -> R.array.customer_lines_normal
        CustomerMood.IMPATIENT -> R.array.customer_lines_impatient
        CustomerMood.ANGRY -> R.array.customer_lines_angry
        CustomerMood.LEAVING -> R.array.customer_lines_leaving
        CustomerMood.HAPPY -> R.array.customer_lines_happy
    })
    return lines[index]
}
