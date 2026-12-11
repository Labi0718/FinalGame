package com.example.finalgame

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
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
    onAudioPhase: (GamePhase) -> Unit,
    recipesExpanded: Boolean,
    onExit: () -> Unit,
    onOpenGuide: () -> Unit,
    onToggleRecipes: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val menuSound = LocalMenuSound.current
    SideEffect { onAudioPhase(state.phase) }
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
        onTogglePause = { menuSound(SoundCue.BUTTON); viewModel.togglePause() },
        onBrewingAction = viewModel::onBrewingAction,
        onSell = viewModel::sellPotion,
        onNextStage = viewModel::nextStage,
        onRestart = requestRestart,
        onTitle = requestTitle,
        onStartStage = viewModel::startStage,
        onBuyUpgrade = viewModel::buyUpgrade,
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
            onGuide = onOpenGuide,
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
    recipesExpanded: Boolean = false,
    onToggleRecipes: () -> Unit = {},
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(WorkshopBackground)
            .safeDrawingPadding()
            .then(if (!state.phase.isPlaying) Modifier.padding(12.dp) else Modifier),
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
            RecipeBook(onClose = onToggleRecipes)
        } else {
            ApprovedWorkshop(state, onTogglePause, onBrewingAction, onSell, onToggleRecipes)
        }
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
internal fun WorkshopButton(
    label: Int,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: MenuButtonStyle = when (label) {
        R.string.pause_continue, R.string.stage_begin, R.string.stage_next, R.string.upgrade_buy, R.string.upgrade_max ->
            MenuButtonStyle.PRIMARY
        R.string.stage_restart, R.string.title_exit_confirm -> MenuButtonStyle.DANGER
        else -> MenuButtonStyle.NORMAL
    },
) {
    val menuSound = LocalMenuSound.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier.defaultMinSize(minWidth = 86.dp, minHeight = 48.dp)
            .clickable(interaction, indication = null, enabled = enabled, role = Role.Button) {
                if (label != R.string.guide_recipes && label != R.string.upgrade_buy) menuSound(SoundCue.BUTTON)
                onClick()
            },
        contentAlignment = Alignment.Center,
        propagateMinConstraints = true,
    ) {
        Box(
            Modifier.padding(vertical = 5.dp).graphicsLayer {
                alpha = if (enabled) 1f else 0.46f
                scaleX = if (pressed) 0.96f else 1f
                scaleY = scaleX
            },
            contentAlignment = Alignment.Center,
        ) {
            MenuButtonArt(style, Modifier.matchParentSize())
            Text(
                stringResource(label),
                Modifier.defaultMinSize(minWidth = 86.dp, minHeight = 32.dp)
                    .padding(horizontal = 15.dp, vertical = 8.dp),
                color = if (style == MenuButtonStyle.PRIMARY) Color(0xFF2D1725) else Ink,
                style = MaterialTheme.typography.labelMedium,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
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
    Box(modifier.fillMaxWidth()) {
        MenuFrame(Modifier.matchParentSize())
        Column(
            modifier = Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 26.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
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
