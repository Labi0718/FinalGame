package com.example.finalgame

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp

private val WoodDark = Color(0xFF301D26)
private val Parchment = Color(0xFFFFE1BC)
private val AlertInk = Color(0xFFFF807A)

private class WorkshopGrid(val unit: Dp) {
    fun area(x: Int, y: Int, w: Int, h: Int) =
        Modifier.offset(unit * x, unit * y).size(unit * w, unit * h)
}

@Composable
internal fun ApprovedWorkshop(
    state: GameUiState,
    onPause: () -> Unit,
    onAction: (BrewingAction) -> Unit,
    onSell: (Long) -> Unit,
    onBook: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFF281B32)), contentAlignment = Alignment.Center) {
        val unit = minOf(maxWidth / 320, maxHeight / 180)
        val grid = WorkshopGrid(unit)
        WorkshopWallExtension(Modifier.fillMaxSize())
        Box(Modifier.size(unit * 320, unit * 180).clipToBounds()) {
            WorkshopScene(grid, state, onPause, onAction, onSell, onBook)
        }
    }
}

@Composable
private fun WorkshopScene(
    grid: WorkshopGrid,
    state: GameUiState,
    onPause: () -> Unit,
    onAction: (BrewingAction) -> Unit,
    onSell: (Long) -> Unit,
    onBook: () -> Unit,
) = with(grid) {
    val running = state.phase == GamePhase.RUNNING
    val finished = state.cauldrons[state.selectedCauldron] as? CauldronContents.Finished
    val selected = state.cauldrons[state.selectedCauldron]
    val canAdd = running && (selected == CauldronContents.Idle ||
        selected is CauldronContents.Preparing && selected.ingredients.size < PotionRecipe.INGREDIENT_LIMIT)
    PixelArt(R.drawable.workshop_room, Modifier.fillMaxSize())
    state.departures.forEach { departure ->
        val slot = departure.customer.slot
        key(departure.customer.id) {
            DepartingActor(departure, running, unit * if (slot < 2) -205 else 155, area(33 + 88 * slot, 34, 54, 54))
        }
    }
    state.customers.forEach { customer ->
        key(customer.id) {
            CustomerActor(customer, running, area(33 + 88 * customer.slot, 34, 54, 54))
        }
    }
    PixelArt(R.drawable.workshop_counter, area(0, 81, 320, 23))
    PixelArt(R.drawable.workshop_shelf_left, area(0, 103, 85, 73))
    PixelArt(R.drawable.workshop_shelf_right, area(235, 103, 85, 73))

    CauldronId.entries.forEachIndexed { index, id ->
        val x = 96 + 64 * index
        val contents = state.cauldrons.getValue(id)
        val chosen = id == state.selectedCauldron
        val label = stringResource(if (chosen) R.string.workshop_cauldron_selected else R.string.workshop_cauldron, id.number)
        val vessel = area(x, 118, 64, 58)
        val left = id == CauldronId.ONE
        PixelArt(if (left) R.drawable.workshop_cauldron_left else R.drawable.workshop_cauldron_right, vessel)
        if (chosen) {
            PixelArt(
                if (left) R.drawable.workshop_cauldron_outline_left else R.drawable.workshop_cauldron_outline_right,
                vessel,
            )
        }
        Box(area(x + 3, 119, 58, 33).selectable(chosen, running, Role.Button) {
            onAction(BrewingAction.Select(id))
        }.semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
            if (contents is CauldronContents.Finished) {
                PixelPotion(contents.potion, Modifier.offset(y = unit * -5).size(unit * 16))
            }
        }
        VesselReadout(grid, x, label, id, contents, state.activeUpgrades, running, onAction)
    }

    val shelves = listOf(
        listOf(Ingredient.RED_HERB, Ingredient.PURIFIED_WATER, Ingredient.BLUE_MUSHROOM, null),
        listOf(Ingredient.MANA_CRYSTAL, Ingredient.IRON_ORE, null, null),
    )
    shelves.forEachIndexed { shelf, items ->
        items.forEachIndexed { index, ingredient ->
            val x = (if (shelf == 0) 10 else 245) + (index % 2) * 33
            val y = 106 + (index / 2) * 33
            if (ingredient != null) {
                val name = stringResource(ingredient.nameRes)
                Column(
                    area(x, y, 32, 31).clickable(canAdd, role = Role.Button) { onAction(BrewingAction.Add(ingredient)) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.size(unit * 20, unit * 23), contentAlignment = Alignment.Center) {
                        PixelArt(R.drawable.workshop_jar_glass, Modifier.fillMaxSize())
                        PixelIngredient(ingredient, Modifier.offset(y = unit * 2).size(unit * 12))
                    }
                    SceneText(name, 4.7f, Ink)
                }
            } else {
                PixelArt(R.drawable.workshop_jar_empty, area(x + 6, y + 1, 20, 23))
            }
        }
    }
    val book = stringResource(R.string.guide_recipes)
    Box(area(260, 67, 51, 32).clickable(running, role = Role.Button, onClick = onBook)
        .semantics { contentDescription = book }, contentAlignment = Alignment.Center) {
        PixelArt(R.drawable.workshop_recipe_book, Modifier.size(unit * 45, unit * 25))
    }

    state.customers.forEach { customer ->
        val center = 60 + customer.slot * 88
        val matchingPrice = finished?.takeIf { it.potion == customer.order.potion }?.let {
            state.activeUpgrades.salePrice(it.potion.price, it.quality)
        }
        val danger = when (customer.mood) {
            CustomerMood.ANGRY -> AlertInk
            CustomerMood.IMPATIENT -> Color(0xFFFFD746)
            else -> Color(0xFF9DDD64)
        }
        val potion = stringResource(customer.order.potion.nameRes)
        val bubbleShape = RoundedCornerShape(unit * 3)
        val border = if (customer.mood == CustomerMood.ANGRY) AlertInk else if (matchingPrice != null) Gold else WoodDark
        OrderTail(border, area(center + 9, 51, 8, 7))
        Box(area(center + 5, 28, 26, 26).background(Parchment, bubbleShape).border(unit, border, bubbleShape)
            .semantics { contentDescription = potion }, contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                PixelPotion(customer.order.potion, Modifier.size(unit * 14))
                SceneText(potion, 4.05f, WoodDark)
            }
        }
        Box(area(center - 26, 32, 57, 56).clickable(running && finished != null, role = Role.Button) {
            onSell(customer.id)
        }.semantics { contentDescription = potion })
        Row(
            area(center - 22, 78, 44, 9).background(WoodDark, bubbleShape).border(unit, border, bubbleShape)
                .padding(horizontal = unit * 2),
            horizontalArrangement = Arrangement.spacedBy(unit),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SceneMeter(customer.remainingPatienceMs.toFloat() / customer.patienceLimitMs, danger, Modifier.weight(1f).height(unit * 3))
            SceneText(((customer.remainingPatienceMs + 999L) / 1_000L).toString() + "s", 4.5f, danger)
        }
        if (matchingPrice != null) {
            Box(area(center - 20, 70, 40, 8), contentAlignment = Alignment.Center) {
                SceneText(stringResource(R.string.sale_ready, matchingPrice), 4.5f, Gold, Modifier.background(WoodDark))
            }
        }
    }
    for (slot in 0..2) {
        val customer = state.customers.firstOrNull { it.slot == slot }
        val departure = state.departures.lastOrNull { it.customer.slot == slot }
        val mood = customer?.mood ?: departure?.mood
        val line = customer?.dialogueIndex ?: departure?.dialogueIndex
        if (mood != null && line != null) {
            Box(area(30 + slot * 88, 88, 60, 9), contentAlignment = Alignment.Center) {
                SceneText(customerDialogue(mood, line), 4.7f, if (mood == CustomerMood.ANGRY) AlertInk else Ink, Modifier.background(WoodDark))
            }
        }
    }
    val feedback = when (state.saleRejection) {
        SaleRejection.POTION_MISMATCH -> stringResource(R.string.sale_mismatch)
        SaleRejection.ORDER_UNAVAILABLE -> stringResource(R.string.sale_order_unavailable)
        SaleRejection.NO_FINISHED_POTION -> stringResource(R.string.sale_no_potion)
        else -> state.saleNotice?.let { stringResource(R.string.sale_gain, it.gold) }
    }
    if (feedback != null) {
        Box(area(85, 98, 150, 9), contentAlignment = Alignment.Center) {
            SceneText(feedback, 5.4f, if (state.saleRejection == null) Gold else AlertInk, Modifier.background(WoodDark))
        }
    }
    state.customers.filter { it.mood == CustomerMood.ANGRY }.forEach { customer ->
        val x = 33 + customer.slot * 88
        CustomerReaction(customer.mood, area(x - 5, 41, 54, 54))
    }
    state.departures.filter { it.mood == CustomerMood.HAPPY }.forEach { departure ->
        val slot = departure.customer.slot
        key(departure.customer.id) {
            DepartingActor(departure, running, unit * if (slot < 2) -205 else 155,
                area(33 + 88 * slot, 34, 54, 54), reactionOnly = true)
        }
    }
    state.cauldrons.forEach { (id, contents) ->
        if (contents is CauldronContents.Brewing) {
            PixelArt(
                if (id == CauldronId.ONE) R.drawable.workshop_brew_bubbles_left else R.drawable.workshop_brew_bubbles_right,
                area(96 + 64 * id.ordinal, 111, 64, 12),
            )
        }
    }
    WorkshopHud(grid, state, running, onPause)
}

@Composable
private fun WorkshopHud(grid: WorkshopGrid, state: GameUiState, running: Boolean, onPause: () -> Unit) = with(grid) {
    val stage = state.stage
    val shape = RoundedCornerShape(unit * 3)
    Row(
        area(5, 3, 52, 16).background(WoodDark, shape).border(unit, Gold, shape),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        CoinFigure(Modifier.size(unit * 13))
        SceneText("${state.gold}G", 8f, Parchment)
    }
    Box(area(74, 1, 172, 12), contentAlignment = Alignment.Center) {
        SceneText(stringResource(R.string.workshop_design_stage, stage.rules.number), 9f, Parchment)
    }
    SceneMeter(
        stage.remainingMs.toFloat() / stage.rules.durationMs, Gold,
        area(75, 13, 170, 7).background(WoodDark, shape).border(unit, Gold, shape).padding(unit * 1.5f),
    )
    Row(area(75, 21, 170, 7), horizontalArrangement = Arrangement.SpaceBetween) {
        SceneText(stringResource(R.string.stage_goal, stage.earnedGold, stage.rules.targetGold), 4.8f, Parchment)
        SceneText(stringResource(R.string.stage_time, (stage.remainingMs + 999L) / 1_000L), 4.8f, Parchment)
    }
    val pause = stringResource(R.string.game_pause)
    Box(area(292, 0, 28, 28).clickable(running, role = Role.Button, onClick = onPause)
        .semantics { contentDescription = pause }, contentAlignment = Alignment.Center) {
        Box(Modifier.size(unit * 17).background(WoodDark, shape).border(unit, Gold, shape), contentAlignment = Alignment.Center) {
            SceneText("Ⅱ", 11f, Parchment)
        }
    }
}

@Composable
private fun WorkshopGrid.SceneText(
    text: String, size: Float, color: Color, modifier: Modifier = Modifier,
) {
    val font = (unit.value * size).sp
    Text(text, modifier, color = color, fontSize = font, lineHeight = font * 1.08f,
        fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun SceneMeter(value: Float, color: Color, modifier: Modifier) {
    LinearProgressIndicator(progress = { value.coerceIn(0f, 1f) }, modifier,
        color = color, trackColor = WoodDark, gapSize = androidx.compose.ui.unit.Dp.Hairline, drawStopIndicator = {})
}

@Composable
private fun VesselReadout(
    grid: WorkshopGrid,
    x: Int,
    label: String,
    id: CauldronId,
    contents: CauldronContents,
    upgrades: WorkshopUpgrades,
    running: Boolean,
    onAction: (BrewingAction) -> Unit,
) = with(grid) {
    val details = when (contents) {
        CauldronContents.Idle -> label
        is CauldronContents.Preparing -> contents.ingredients.map { stringResource(it.nameRes) }.joinToString(" · ")
        is CauldronContents.Brewing -> stringResource(R.string.brew_running, (contents.remainingMs + 999) / 1_000)
        is CauldronContents.Finished -> stringResource(contents.potion.nameRes)
    }
    Column(area(x + 2, 140, 60, 18), horizontalAlignment = Alignment.CenterHorizontally) {
        SceneText(details, 5.1f, Ink)
        when (contents) {
            CauldronContents.Idle -> Unit
            is CauldronContents.Preparing -> {
                if (contents.ingredients.size == PotionRecipe.INGREDIENT_LIMIT && contents.recipe == null) {
                    SceneText(stringResource(R.string.brew_invalid), 4.6f, AlertInk)
                }
            }
            is CauldronContents.Brewing -> {
                SceneMeter(1f - contents.remainingMs.toFloat() / contents.durationMs, Gold,
                    Modifier.width(unit * 42).height(unit * 3))
            }
            is CauldronContents.Finished -> {
                val grade = stringResource(QualityGrade.forPercent(contents.quality).nameRes)
                val quality = stringResource(R.string.quality_grade_percent, grade, contents.quality)
                val price = upgrades.salePrice(contents.potion.price, contents.quality)
                SceneText("$quality · ${price}G", 4.6f, Gold)
                SceneMeter(contents.quality / 100f, Gold, Modifier.width(unit * 42).height(unit * 2))
            }
        }
    }
    Row(area(x + 2, 156, 60, 22), horizontalArrangement = Arrangement.Center) {
        when (contents) {
            CauldronContents.Idle -> Unit
            is CauldronContents.Preparing -> {
                VesselAction(R.string.brew_reset, running, Modifier.weight(1f), Parchment) { onAction(BrewingAction.Reset(id)) }
                if (contents.recipe != null) {
                    VesselAction(R.string.brew_start, running, Modifier.weight(1f), Gold) { onAction(BrewingAction.Start(id)) }
                }
            }
            is CauldronContents.Brewing ->
                VesselAction(R.string.brew_cancel, running, Modifier.width(unit * 30), AlertInk) { onAction(BrewingAction.Cancel(id)) }
            is CauldronContents.Finished ->
                VesselAction(R.string.brew_discard, running, Modifier.width(unit * 30), AlertInk) { onAction(BrewingAction.Discard(id)) }
        }
    }
}

@Composable
private fun WorkshopGrid.VesselAction(
    label: Int, enabled: Boolean, modifier: Modifier, color: Color, onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(unit * 2)
    Box(modifier.fillMaxHeight().clickable(enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center) {
        SceneText(stringResource(label), 5.5f, color,
            Modifier.background(WoodDark, shape).border(unit * 0.5f, color, shape)
                .padding(horizontal = unit * 3, vertical = unit))
    }
}
