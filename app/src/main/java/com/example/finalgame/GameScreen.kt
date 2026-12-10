package com.example.finalgame

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.finalgame.ui.theme.FinalGameTheme

internal val WorkshopBackground = Color(0xFF141222)
internal val PanelBackground = Color(0xFF211C33)
internal val PanelBorder = Color(0xFF655476)
internal val Gold = Color(0xFFFFD484)
internal val Ink = Color(0xFFF4ECFF)
internal val MutedInk = Color(0xFFC5B9D8)
private val Warning = Color(0xFFFFA990)

@Composable
internal fun GameRoute(
    viewModel: GameViewModel,
    recipesExpanded: Boolean,
    onExit: () -> Unit,
    onOpenGuide: () -> Unit,
    onToggleRecipes: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var pendingExit by rememberSaveable { mutableStateOf<RunAction?>(null) }
    val requestTitle = { pendingExit = RunAction.TITLE }
    val requestRestart = { pendingExit = RunAction.RESTART }
    BackHandler {
        when {
            recipesExpanded -> onToggleRecipes()
            state.phase.isPlaying -> viewModel.togglePause()
            else -> requestTitle()
        }
    }
    GameScreen(
        state = state,
        onTogglePause = viewModel::togglePause,
        onBrewingAction = viewModel::onBrewingAction,
        onSell = viewModel::sellPotion,
        onNextStage = viewModel::nextStage,
        onRestart = requestRestart,
        onTitle = requestTitle,
        onStartStage = viewModel::startStage,
        onBuyUpgrade = viewModel::buyUpgrade,
        onOpenGuide = onOpenGuide,
        recipesExpanded = recipesExpanded,
        onToggleRecipes = onToggleRecipes,
    )
    val action = pendingExit
    if (action != null) {
        ConfirmRunAction(
            action = action,
            onDismiss = { pendingExit = null },
            onConfirm = {
                pendingExit = null
                when (action) {
                    RunAction.RESTART -> viewModel.restartGame()
                    RunAction.TITLE -> onExit()
                }
            },
        )
    } else if (state.phase == GamePhase.PAUSED && state.pausedByPlayer && !recipesExpanded) {
        PauseMenu(
            onContinue = viewModel::togglePause,
            onRecipes = onToggleRecipes,
            onRestart = requestRestart,
            onTitle = requestTitle,
        )
    }
}

@Composable
private fun GameScreen(
    state: GameUiState,
    onTogglePause: () -> Unit,
    onBrewingAction: (BrewingAction) -> Unit,
    onSell: (Long) -> Unit = {},
    onNextStage: () -> Unit = {},
    onRestart: () -> Unit = {},
    onTitle: () -> Unit = {},
    onStartStage: () -> Unit = {},
    onBuyUpgrade: (UpgradeType, Int) -> Unit = { _, _ -> },
    onOpenGuide: () -> Unit = {},
    recipesExpanded: Boolean = false,
    onToggleRecipes: () -> Unit = {},
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(WorkshopBackground)
            .safeDrawingPadding()
            .padding(12.dp),
    ) {
        if (!state.phase.isPlaying) {
            when (state.phase) {
                GamePhase.STAGE_READY -> StageBriefing(state, onStartStage, onTitle)
                GamePhase.STAGE_CLEARED -> UpgradeShop(state, onBuyUpgrade, onNextStage, onRestart)
                GamePhase.GAME_OVER, GamePhase.GAME_CLEARED -> FinalResultScreen(state, onRestart, onTitle)
                else -> Unit
            }
            return@BoxWithConstraints
        }
        if (recipesExpanded) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                WorkshopButton(R.string.guide_recipe_collapse, true, onToggleRecipes)
                RecipeBook()
            }
        } else {
            CounterRoom(state, onTogglePause, onBrewingAction, onSell, onOpenGuide, onToggleRecipes)
        }
    }
}

@Composable
private fun CounterRoom(
    state: GameUiState,
    onPause: () -> Unit,
    onAction: (BrewingAction) -> Unit,
    onSell: (Long) -> Unit,
    onGuide: () -> Unit,
    onBook: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val width = maxOf(maxWidth, 520.dp)
        val height = maxOf(maxHeight, 370.dp)
        fun frame(x: Int, y: Int, w: Int, h: Int) = Modifier
            .offset(width * (x / 320f), height * (y / 180f))
            .size(width * (w / 320f), height * (h / 180f))

        Box(Modifier.fillMaxSize().horizontalScroll(rememberScrollState()).verticalScroll(rememberScrollState())) {
            Box(Modifier.size(width, height).clipToBounds()) {
                RoomBackdrop(Modifier.fillMaxSize())
                val selected = state.cauldrons[state.selectedCauldron] as? CauldronContents.Finished
                val running = state.phase == GamePhase.RUNNING
                state.departures.forEach { departure ->
                    val slot = departure.customer.slot
                    key(departure.customer.id) {
                        DepartingActor(
                            departure, running, width * if (slot < 2) -0.64f else 0.45f,
                            frame(61 + slot * 74, 50, 34, 49),
                        )
                    }
                }
                state.customers.forEach { customer ->
                    val slot = customer.slot
                    val x = 43 + slot * 74
                    key(customer.id) {
                        CustomerActor(customer, running, frame(x + 18, 50, 34, 49))
                        val price = selected?.takeIf { it.potion == customer.order.potion }?.let {
                            state.activeUpgrades.salePrice(it.potion.price, it.quality)
                        }
                        Box(frame(x + 4, 26, 62, 59).clickable(
                            enabled = running && selected != null,
                            role = Role.Button,
                            onClick = { onSell(customer.id) },
                        )) {
                            OrderBubble(customer, price)
                        }
                    }
                }
                WoodenFixture(frame(0, 84, 320, 25))
                for (slot in 0..2) {
                    val active = state.customers.firstOrNull { it.slot == slot }
                    val departing = state.departures.lastOrNull { it.customer.slot == slot }
                    val mood = active?.mood ?: departing?.mood
                    val line = active?.dialogueIndex ?: departing?.dialogueIndex
                    if (mood != null && line != null) {
                        Box(frame(47 + slot * 74, 85, 62, 12), contentAlignment = Alignment.Center) {
                            Text(
                                customerDialogue(mood, line),
                                color = if (mood == CustomerMood.ANGRY || mood == CustomerMood.LEAVING) Warning else Ink,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                            )
                        }
                    }
                }
                WoodenFixture(frame(2, 108, 70, 70))
                WoodenFixture(frame(248, 108, 70, 70))
                Box(frame(268, 59, 50, 29).clickable(role = Role.Button, onClick = onBook),
                    contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        BookFigure(Modifier.size(38.dp, 22.dp))
                        Text(stringResource(R.string.guide_recipes), color = Gold, style = MaterialTheme.typography.labelMedium)
                    }
                }

                val contents = state.cauldrons[state.selectedCauldron]
                val canAdd = running && (contents == CauldronContents.Idle ||
                    contents is CauldronContents.Preparing && contents.ingredients.size < PotionRecipe.INGREDIENT_LIMIT)
                ShelfObjects(Ingredient.entries.take(3), canAdd, onAction, frame(3, 113, 68, 62))
                ShelfObjects(Ingredient.entries.drop(3), canAdd, onAction, frame(249, 113, 68, 62))
                CauldronId.entries.forEachIndexed { index, id ->
                    CauldronSlot(
                        id, state.cauldrons.getValue(id), state.activeUpgrades,
                        state.selectedCauldron == id, running, onAction,
                        frame(76 + index * 85, 105, 82, 74),
                    )
                }
                Row(
                    frame(3, 0, 314, 26).background(WorkshopBackground),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val stage = state.stage
                    Text(stringResource(R.string.workshop_stage, stage.rules.number), color = Ink)
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.stage_time, (stage.remainingMs + 999L) / 1_000L), color = Ink)
                        LinearProgressIndicator(
                            progress = { stage.remainingMs.toFloat() / stage.rules.durationMs },
                            modifier = Modifier.fillMaxWidth(),
                            color = Gold,
                            trackColor = PanelBorder,
                        )
                    }
                    Text(stringResource(R.string.workshop_gold, state.gold), color = Gold)
                    Text(stringResource(R.string.stage_goal, stage.earnedGold, stage.rules.targetGold), color = Gold)
                    WorkshopButton(R.string.guide_how_to_play, running, onGuide)
                    WorkshopButton(R.string.game_pause, running, onPause)
                }
                val feedback = when (state.saleRejection) {
                    SaleRejection.POTION_MISMATCH -> R.string.sale_mismatch
                    SaleRejection.ORDER_UNAVAILABLE -> R.string.sale_order_unavailable
                    SaleRejection.NO_FINISHED_POTION -> R.string.sale_no_potion
                    else -> null
                }
                Box(frame(24, 98, 272, 10), contentAlignment = Alignment.Center) {
                    if (feedback != null) Text(stringResource(feedback), color = Warning)
                    else state.saleNotice?.let { Text(stringResource(R.string.sale_gain, it.gold), color = Gold) }
                }
            }
        }
    }
}

@Composable
private fun ShelfObjects(
    ingredients: List<Ingredient>,
    enabled: Boolean,
    onAction: (BrewingAction) -> Unit,
    modifier: Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ingredients.chunked(2).forEach { shelf ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                shelf.forEach { ingredient ->
                    IngredientButton(
                        ingredient, enabled, { onAction(BrewingAction.Add(ingredient)) },
                        Modifier.weight(1f, fill = shelf.size == 2),
                    )
                }
            }
        }
    }
}


@Composable
private fun OrderBubble(
    customer: Customer,
    matchingPrice: Int?,
) {
    val secondsLeft = (customer.remainingPatienceMs + 999L) / 1_000L
    val matches = matchingPrice != null
    val patienceColor = when (customer.mood) {
        CustomerMood.IMPATIENT -> Color(0xFFFFE255)
        CustomerMood.ANGRY -> Color(0xFFFF716E)
        else -> Gold
    }
    val bubble = RoundedCornerShape(8.dp)
    val card = Modifier.fillMaxWidth().background(WorkshopBackground, bubble).border(1.dp, PanelBorder, bubble)
    val border = when {
        customer.mood == CustomerMood.ANGRY -> card.border(2.dp, patienceColor, bubble)
        matches -> card.border(2.dp, Gold, bubble)
        else -> card
    }
    Column(
        modifier = border
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                PotionFigure(customer.order.potion, Modifier.size(16.dp))
                Text(
                    stringResource(customer.order.potion.nameRes),
                    color = if (matches) Gold else Ink,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            Text(stringResource(R.string.customer_patience_seconds, secondsLeft), color = patienceColor, style = MaterialTheme.typography.labelMedium)
        }
        if (matchingPrice != null) {
            Text(stringResource(R.string.sale_ready, matchingPrice), color = Gold, style = MaterialTheme.typography.labelSmall)
        }
        LinearProgressIndicator(
            progress = { customer.remainingPatienceMs.toFloat() / customer.patienceLimitMs },
            modifier = Modifier.fillMaxWidth(),
            color = patienceColor,
            trackColor = PanelBorder,
        )
    }
}

@Composable
private fun StageSummary(stage: StageProgress) {
    Text(stringResource(R.string.workshop_stage, stage.rules.number), color = Ink)
    Text(stringResource(R.string.stage_result_gold, stage.earnedGold, stage.rules.targetGold), color = Gold)
    Text(stringResource(R.string.stage_sales, stage.sales), color = Ink)
    Text(stringResource(R.string.stage_missed, stage.missedOrders), color = MutedInk)
}

@Composable
private fun UpgradeShop(
    state: GameUiState,
    onBuy: (UpgradeType, Int) -> Unit,
    onNextStage: () -> Unit,
    onRestart: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WorkshopButton(R.string.stage_next, true, onNextStage)
            WorkshopButton(R.string.stage_restart, true, onRestart)
            Text(
                stringResource(R.string.upgrade_wallet, state.gold),
                modifier = Modifier.align(Alignment.CenterVertically),
                color = Gold,
            )
        }
        BoxWithConstraints(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            val columns = if (maxWidth >= 600.dp) 2 else 1
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                WorkshopPanel {
                    PanelTitle(stringResource(R.string.stage_clear))
                    StageSummary(state.stage)
                }
                PanelTitle(stringResource(R.string.upgrade_shop))
                for (row in UpgradeType.entries.chunked(columns)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (type in row) {
                            val level = state.workshopUpgrades.level(type)
                            val cost = state.workshopUpgrades.nextCost(type)
                            UpgradeCard(
                                type = type,
                                level = level,
                                cost = cost,
                                gold = state.gold,
                                onBuy = { onBuy(type, level) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpgradeCard(
    type: UpgradeType,
    level: Int,
    cost: Int?,
    gold: Int,
    onBuy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    WorkshopPanel(modifier) {
        PanelTitle(stringResource(type.nameRes))
        Text(stringResource(type.descriptionRes), color = MutedInk, style = MaterialTheme.typography.bodySmall)
        Text(stringResource(R.string.upgrade_level, level, UpgradeType.MAX_LEVEL), color = Ink)
        if (cost != null) {
            val nextEffect = stringResource(type.effectRes, (level + 1) * type.effectPerLevel)
            Text(stringResource(R.string.upgrade_next_effect, nextEffect), color = Ink)
            Text(stringResource(R.string.upgrade_cost, cost), color = Gold)
            if (gold < cost) Text(stringResource(R.string.upgrade_insufficient), color = MutedInk)
        }
        val label = if (cost == null) R.string.upgrade_max else R.string.upgrade_buy
        WorkshopButton(label, cost != null && gold >= cost, onBuy)
    }
}

@Composable
private fun CauldronSlot(
    id: CauldronId,
    contents: CauldronContents,
    upgrades: WorkshopUpgrades,
    selected: Boolean,
    enabled: Boolean,
    onAction: (BrewingAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RectangleShape,
        color = Color.Transparent,
    ) {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 48.dp).then(if (selected) Modifier.border(2.dp, Gold, RoundedCornerShape(6.dp)) else Modifier).selectable(
                    selected = selected,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = { onAction(BrewingAction.Select(id)) },
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CauldronFigure(Modifier.size(52.dp, 42.dp))
                if (contents is CauldronContents.Finished) {
                    PotionFigure(contents.potion, Modifier.size(24.dp))
                }
                Text(
                    stringResource(if (selected) R.string.workshop_cauldron_selected else R.string.workshop_cauldron, id.number),
                    color = if (selected) Gold else Ink,
                    style = MaterialTheme.typography.titleSmall,
                )
            }
            when (contents) {
                CauldronContents.Idle -> Text(stringResource(R.string.workshop_idle), color = MutedInk)
                is CauldronContents.Preparing -> {
                    Text(stringResource(R.string.brew_preparing), color = MutedInk)
                    IngredientList(contents.ingredients)
                    if (contents.ingredients.size == PotionRecipe.INGREDIENT_LIMIT && contents.recipe == null) {
                        Text(stringResource(R.string.brew_invalid), color = Warning, style = MaterialTheme.typography.bodySmall)
                    }
                    Row(Modifier.fillMaxWidth()) {
                        WorkshopButton(
                            R.string.brew_reset,
                            enabled,
                            { onAction(BrewingAction.Reset(id)) },
                            Modifier.weight(1f),
                        )
                        WorkshopButton(
                            R.string.brew_start,
                            enabled && contents.recipe != null,
                            { onAction(BrewingAction.Start(id)) },
                            Modifier.weight(1f),
                        )
                    }
                }
                is CauldronContents.Brewing -> {
                    val secondsLeft = (contents.remainingMs + 999L) / 1_000L
                    Text(stringResource(R.string.brew_running, secondsLeft), color = Gold)
                    IngredientList(contents.preparation.ingredients)
                    LinearProgressIndicator(
                        progress = { 1f - contents.remainingMs.toFloat() / contents.durationMs },
                        modifier = Modifier.fillMaxWidth(),
                        color = Gold,
                        trackColor = PanelBorder,
                    )
                    WorkshopButton(R.string.brew_cancel, enabled, { onAction(BrewingAction.Cancel(id)) }, contentColor = Warning)
                }
                is CauldronContents.Finished -> {
                    Row(verticalAlignment = Alignment.Top) {
                        Column(Modifier.weight(1f)) { FinishedPotion(contents, upgrades) }
                        WorkshopButton(R.string.brew_discard, enabled, { onAction(BrewingAction.Discard(id)) }, contentColor = Warning)
                    }
                }
            }
        }
    }
}

@Composable
private fun FinishedPotion(finished: CauldronContents.Finished, upgrades: WorkshopUpgrades) {
    val name = stringResource(finished.potion.nameRes)
    val grade = stringResource(QualityGrade.forPercent(finished.quality).nameRes)
    Text(stringResource(R.string.brew_finished_potion, name), color = Gold)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.quality_grade_percent, grade, finished.quality),
            color = Ink,
            style = MaterialTheme.typography.labelMedium,
        )
        Text(
            stringResource(R.string.quality_sale_price, upgrades.salePrice(finished.potion.price, finished.quality)),
            color = Gold,
            style = MaterialTheme.typography.labelMedium,
        )
    }
    LinearProgressIndicator(
        progress = { finished.quality / 100f },
        modifier = Modifier.fillMaxWidth(),
        color = Gold,
        trackColor = PanelBorder,
    )
}

@Composable
private fun IngredientList(ingredients: List<Ingredient>) {
    val names = ingredients.map { stringResource(it.nameRes) }
    Text(names.joinToString(" · "), color = Ink, style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun IngredientButton(
    ingredient: Ingredient,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 4.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = Ink),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IngredientFigure(ingredient, Modifier.size(19.dp))
            Text(stringResource(ingredient.nameRes), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
internal fun WorkshopButton(
    label: Int,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentColor: Color = Gold,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 4.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = contentColor),
    ) {
        Text(stringResource(label), style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun PanelTitle(title: String) {
    Text(title, color = Gold, style = MaterialTheme.typography.titleMedium)
}

@Composable
internal fun WorkshopPanel(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RectangleShape,
        color = PanelBackground,
        border = BorderStroke(1.dp, PanelBorder),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
    }
}

@Preview(widthDp = 800, heightDp = 360, showBackground = true)
@Composable
private fun LandscapeWorkshopPreview() {
    FinalGameTheme(darkTheme = true, dynamicColor = false) {
        GameScreen(GameUiState(phase = GamePhase.RUNNING), onTogglePause = {}, onBrewingAction = {})
    }
}

@Preview(widthDp = 480, heightDp = 300, showBackground = true)
@Composable
private fun CompactUpgradeShopPreview() {
    FinalGameTheme(darkTheme = true, dynamicColor = false) {
        GameScreen(
            state = GameUiState(gold = 150, phase = GamePhase.STAGE_CLEARED),
            onTogglePause = {},
            onBrewingAction = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 600, showBackground = true)
@Composable
private fun NarrowWorkshopPreview() {
    FinalGameTheme(darkTheme = true, dynamicColor = false) {
        GameScreen(GameUiState(phase = GamePhase.RUNNING), onTogglePause = {}, onBrewingAction = {})
    }
}
