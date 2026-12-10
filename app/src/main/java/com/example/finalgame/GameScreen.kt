package com.example.finalgame

import androidx.activity.compose.BackHandler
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
        val useSidePanels = maxWidth >= 580.dp
        val showTitle = useSidePanels && maxHeight >= 340.dp
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GameHud(state, onTogglePause, onOpenGuide, recipesExpanded, onToggleRecipes, showTitle)
            val scroll = rememberScrollState()
            LaunchedEffect(recipesExpanded) {
                if (recipesExpanded) scroll.scrollTo(0)
            }
            Column(
                Modifier.weight(1f).verticalScroll(scroll),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (recipesExpanded) {
                    WorkshopPanel { RecipeBook() }
                }
                if (useSidePanels) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CustomerQueue(state, onSell, Modifier.weight(1f))
                        BrewingStation(state, onBrewingAction, Modifier.weight(2f))
                        IngredientPanel(state, onBrewingAction, Modifier.weight(1f))
                    }
                } else {
                    CustomerQueue(state, onSell)
                    BrewingStation(state, onBrewingAction)
                    IngredientPanel(state, onBrewingAction)
                }
            }
        }
    }
}

@Composable
private fun GameHud(
    state: GameUiState,
    onTogglePause: () -> Unit,
    onOpenGuide: () -> Unit,
    recipesExpanded: Boolean,
    onToggleRecipes: () -> Unit,
    showTitle: Boolean,
) {
    WorkshopPanel {
        if (showTitle) {
            Text(
                text = stringResource(R.string.app_name),
                color = Gold,
                style = MaterialTheme.typography.titleLarge,
            )
        }
        val stage = state.stage
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val metric = Modifier.align(Alignment.CenterVertically)
            Text(stringResource(R.string.workshop_stage, stage.rules.number), metric, color = Ink)
            Text(
                stringResource(R.string.stage_time, (stage.remainingMs + 999L) / 1_000L),
                metric,
                color = Ink,
            )
            Text(stringResource(R.string.workshop_gold, state.gold), metric, color = Gold)
            Text(
                stringResource(R.string.stage_goal, stage.earnedGold, stage.rules.targetGold),
                metric,
                color = Gold,
            )
            Text(stringResource(R.string.stage_sales, stage.sales), metric, color = Ink)
            TextButton(
                onClick = onTogglePause,
                enabled = !recipesExpanded,
                colors = ButtonDefaults.textButtonColors(contentColor = Gold),
            ) {
                Text(stringResource(R.string.game_pause))
            }
            WorkshopButton(R.string.guide_how_to_play, !recipesExpanded, onOpenGuide)
            val recipeLabel = if (recipesExpanded) R.string.guide_recipe_collapse else R.string.guide_recipes
            WorkshopButton(recipeLabel, true, onToggleRecipes)
            state.saleNotice?.let {
                Text(stringResource(R.string.sale_gain, it.gold), metric, color = Gold, style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

@Composable
private fun CustomerQueue(
    state: GameUiState,
    onSell: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selected = state.cauldrons[state.selectedCauldron] as? CauldronContents.Finished
    WorkshopPanel(modifier) {
        PanelTitle(stringResource(R.string.workshop_orders))
        if (selected != null) {
            Text(
                stringResource(R.string.sale_selected, stringResource(selected.potion.nameRes)),
                color = Gold,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        val feedback = when (state.saleRejection) {
            SaleRejection.POTION_MISMATCH -> R.string.sale_mismatch
            SaleRejection.ORDER_UNAVAILABLE -> R.string.sale_order_unavailable
            SaleRejection.NO_FINISHED_POTION -> R.string.sale_no_potion
            else -> null
        }
        if (feedback != null) {
            Text(stringResource(feedback), color = Warning, style = MaterialTheme.typography.bodySmall)
        }
        if (state.customers.isEmpty()) {
            Text(stringResource(R.string.workshop_no_orders), color = MutedInk)
        }
        for (customer in state.customers) {
            key(customer.id) {
                CustomerOrderCard(
                    customer = customer,
                    canAttemptSale = selected != null && state.phase == GamePhase.RUNNING,
                    matchingPrice = selected?.takeIf { it.potion == customer.order.potion }?.let {
                        state.activeUpgrades.salePrice(it.potion.price, it.quality)
                    },
                    onSell = { onSell(customer.id) },
                )
            }
        }
    }
}

@Composable
private fun CustomerOrderCard(
    customer: Customer,
    canAttemptSale: Boolean,
    matchingPrice: Int?,
    onSell: () -> Unit,
) {
    val secondsLeft = (customer.remainingPatienceMs + 999L) / 1_000L
    val matches = matchingPrice != null
    val patienceColor = if (customer.remainingPatienceMs <= 10_000L) Warning else Gold
    val card = Modifier.fillMaxWidth().background(WorkshopBackground)
    val border = if (matches) card.border(2.dp, Gold) else card
    Column(
        modifier = border
            .clickable(enabled = canAttemptSale, role = Role.Button, onClick = onSell)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(stringResource(R.string.customer_number, customer.id), color = Ink, style = MaterialTheme.typography.labelMedium)
            Text(stringResource(R.string.customer_patience_seconds, secondsLeft), color = patienceColor, style = MaterialTheme.typography.labelMedium)
        }
        Text(
            stringResource(customer.order.potion.nameRes),
            color = if (matches) Gold else Ink,
            style = MaterialTheme.typography.bodyMedium,
        )
        val priceLabel = if (matches) R.string.sale_ready else R.string.workshop_gold
        Text(
            stringResource(priceLabel, matchingPrice ?: customer.order.potion.price),
            color = if (matches) Gold else MutedInk,
            style = MaterialTheme.typography.labelMedium,
        )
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
private fun BrewingStation(
    state: GameUiState,
    onAction: (BrewingAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    WorkshopPanel(modifier) {
        PanelTitle(stringResource(R.string.workshop_brewing))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (id in CauldronId.entries) {
                CauldronSlot(
                    id = id,
                    contents = state.cauldrons.getValue(id),
                    upgrades = state.activeUpgrades,
                    selected = state.selectedCauldron == id,
                    enabled = state.phase == GamePhase.RUNNING,
                    onAction = onAction,
                    modifier = Modifier.weight(1f),
                )
            }
        }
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
        color = WorkshopBackground,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) Gold else PanelBorder),
    ) {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().selectable(
                    selected = selected,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = { onAction(BrewingAction.Select(id)) },
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CauldronIcon()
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
                    FinishedPotion(contents, upgrades)
                    WorkshopButton(R.string.brew_discard, enabled, { onAction(BrewingAction.Discard(id)) }, contentColor = Warning)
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
private fun IngredientPanel(
    state: GameUiState,
    onAction: (BrewingAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedId = state.selectedCauldron
    val contents = state.cauldrons[selectedId]
    val canAdd = state.phase == GamePhase.RUNNING && when (contents) {
        CauldronContents.Idle -> true
        is CauldronContents.Preparing -> contents.ingredients.size < PotionRecipe.INGREDIENT_LIMIT
        else -> false
    }
    WorkshopPanel(modifier) {
        PanelTitle(stringResource(R.string.workshop_ingredients))
        val target = if (selectedId == null) {
            stringResource(R.string.brew_select_hint)
        } else {
            stringResource(R.string.brew_target, selectedId.number)
        }
        Text(target, color = MutedInk, style = MaterialTheme.typography.bodySmall)
        BoxWithConstraints {
            val columns = if (maxWidth >= 176.dp) 2 else 1
            Column {
                for (row in Ingredient.entries.chunked(columns)) {
                    Row(Modifier.fillMaxWidth()) {
                        for (ingredient in row) {
                            IngredientButton(
                                ingredient = ingredient,
                                enabled = canAdd,
                                onClick = { onAction(BrewingAction.Add(ingredient)) },
                                modifier = Modifier.weight(1f, fill = row.size == columns),
                            )
                        }
                    }
                }
            }
        }
    }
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
            IngredientIcon(ingredient)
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
