package com.example.finalgame

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.finalgame.ui.theme.FinalGameTheme

private val WorkshopBackground = Color(0xFF141222)
private val PanelBackground = Color(0xFF211C33)
private val PanelBorder = Color(0xFF655476)
private val Gold = Color(0xFFFFD484)
private val Ink = Color(0xFFF4ECFF)
private val MutedInk = Color(0xFFC5B9D8)

@Composable
internal fun GameRoute(viewModel: GameViewModel, onExit: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    BackHandler(onBack = onExit)
    GameScreen(
        state = state,
        onTogglePause = viewModel::togglePause,
        onBrewingAction = viewModel::onBrewingAction,
    )
}

@Composable
private fun GameScreen(
    state: GameUiState,
    onTogglePause: () -> Unit,
    onBrewingAction: (BrewingAction) -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(WorkshopBackground)
            .safeDrawingPadding()
            .padding(12.dp),
    ) {
        val useSidePanels = maxWidth >= 580.dp
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GameHud(state, onTogglePause)
            val scroll = Modifier.weight(1f).verticalScroll(rememberScrollState())
            if (useSidePanels) {
                Row(scroll, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CustomerQueue(state.customers, Modifier.weight(1f))
                    BrewingStation(state, onBrewingAction, Modifier.weight(2f))
                    IngredientPanel(state, onBrewingAction, Modifier.weight(1f))
                }
            } else {
                Column(scroll, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CustomerQueue(state.customers)
                    BrewingStation(state, onBrewingAction)
                    IngredientPanel(state, onBrewingAction)
                }
            }
        }
    }
}

@Composable
private fun GameHud(state: GameUiState, onTogglePause: () -> Unit) {
    WorkshopPanel {
        Text(
            text = stringResource(R.string.app_name),
            color = Gold,
            style = MaterialTheme.typography.titleLarge,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.workshop_stage, state.stage), color = Ink)
            Text(stringResource(R.string.workshop_gold, state.gold), color = Gold)
            TextButton(
                onClick = onTogglePause,
                enabled = state.phase != GamePhase.ENDED,
                colors = ButtonDefaults.textButtonColors(contentColor = Gold),
            ) {
                val label = if (state.phase == GamePhase.PAUSED) R.string.game_resume else R.string.game_pause
                Text(stringResource(label))
            }
        }
    }
}

@Composable
private fun CustomerQueue(customers: List<Customer>, modifier: Modifier = Modifier) {
    WorkshopPanel(modifier) {
        PanelTitle(stringResource(R.string.workshop_orders))
        if (customers.isEmpty()) {
            Text(stringResource(R.string.workshop_no_orders), color = MutedInk)
        }
        for (customer in customers) {
            key(customer.id) {
                CustomerOrderCard(customer)
            }
        }
    }
}

@Composable
private fun CustomerOrderCard(customer: Customer) {
    val secondsLeft = (customer.remainingPatienceMs + 999L) / 1_000L
    Column(
        modifier = Modifier.fillMaxWidth().background(WorkshopBackground).padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(stringResource(R.string.customer_number, customer.id), color = Ink, style = MaterialTheme.typography.labelMedium)
            Text(stringResource(R.string.customer_patience_seconds, secondsLeft), color = Gold, style = MaterialTheme.typography.labelMedium)
        }
        Text(stringResource(customer.order.potion.nameRes), color = Ink, style = MaterialTheme.typography.bodyMedium)
        Text(stringResource(R.string.workshop_gold, customer.order.potion.price), color = MutedInk, style = MaterialTheme.typography.labelMedium)
        LinearProgressIndicator(
            progress = { customer.remainingPatienceMs.toFloat() / CUSTOMER_PATIENCE_MS },
            modifier = Modifier.fillMaxWidth(),
            color = Gold,
            trackColor = PanelBorder,
        )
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
    selected: Boolean,
    enabled: Boolean,
    onAction: (BrewingAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RectangleShape,
        color = WorkshopBackground,
        border = BorderStroke(1.dp, if (selected) Gold else PanelBorder),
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
                    stringResource(R.string.workshop_cauldron, id.number),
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
                        Text(stringResource(R.string.brew_invalid), color = Gold, style = MaterialTheme.typography.bodySmall)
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
                        progress = { 1f - contents.remainingMs.toFloat() / contents.recipe.durationMs },
                        modifier = Modifier.fillMaxWidth(),
                        color = Gold,
                        trackColor = PanelBorder,
                    )
                    WorkshopButton(R.string.brew_cancel, enabled, { onAction(BrewingAction.Cancel(id)) })
                }
                is CauldronContents.Finished -> {
                    Text(stringResource(R.string.brew_finished), color = MutedInk)
                    Text(stringResource(contents.potion.nameRes), color = Gold)
                    WorkshopButton(R.string.brew_discard, enabled, { onAction(BrewingAction.Discard(id)) })
                }
            }
        }
    }
}

@Composable
private fun CauldronIcon() {
    Canvas(Modifier.size(48.dp)) {
        val pixel = size.width / 12
        drawRect(PanelBorder, Offset(pixel, 3 * pixel), Size(10 * pixel, 2 * pixel))
        drawRect(PanelBorder, Offset(2 * pixel, 5 * pixel), Size(8 * pixel, 4 * pixel))
        drawRect(PanelBorder, Offset(3 * pixel, 9 * pixel), Size(6 * pixel, pixel))
        drawRect(Gold, Offset(2 * pixel, 3 * pixel), Size(8 * pixel, pixel))
    }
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
            Box(Modifier.size(10.dp).background(ingredientIconColor(ingredient)))
            Text(stringResource(ingredient.nameRes), style = MaterialTheme.typography.labelLarge)
        }
    }
}

private fun ingredientIconColor(ingredient: Ingredient): Color = when (ingredient) {
    Ingredient.RED_HERB -> Color(0xFFE5838E)
    Ingredient.PURIFIED_WATER -> Color(0xFF91DCF3)
    Ingredient.BLUE_MUSHROOM -> Color(0xFF8999F2)
    Ingredient.MANA_CRYSTAL -> Color(0xFFD3A2F1)
    Ingredient.IRON_ORE -> Color(0xFFB8AAC3)
}

@Composable
private fun WorkshopButton(
    label: Int,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 4.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = Gold),
    ) {
        Text(stringResource(label), style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun PanelTitle(title: String) {
    Text(title, color = Gold, style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun WorkshopPanel(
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
        GameScreen(GameUiState(), onTogglePause = {}, onBrewingAction = {})
    }
}

@Preview(widthDp = 360, heightDp = 600, showBackground = true)
@Composable
private fun NarrowWorkshopPreview() {
    FinalGameTheme(darkTheme = true, dynamicColor = false) {
        GameScreen(GameUiState(), onTogglePause = {}, onBrewingAction = {})
    }
}
