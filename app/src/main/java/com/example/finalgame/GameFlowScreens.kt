package com.example.finalgame

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

internal enum class RunAction { RESTART, TITLE }

@Composable
internal fun StageBriefing(state: GameUiState, onStart: () -> Unit, onTitle: () -> Unit) {
    val rules = state.stage.rules
    FlowPanel {
        FlowTitle(stringResource(R.string.stage_briefing))
        Text(stringResource(R.string.workshop_stage, rules.number), color = Gold, style = MaterialTheme.typography.titleLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(stringResource(R.string.stage_limit, rules.durationMs / 1_000), color = Ink)
            Text(stringResource(R.string.stage_target, rules.targetGold), color = Ink)
            Text(stringResource(R.string.stage_interval, rules.spawnIntervalMs / 1_000), color = Ink)
        }
        val active = UpgradeType.entries.filter { state.activeUpgrades.level(it) > 0 }
        if (active.isEmpty()) {
            Text(stringResource(R.string.stage_no_upgrades), color = MutedInk)
        } else {
            Text(stringResource(R.string.stage_active_upgrades), color = Gold)
            for (type in active) {
                val level = state.activeUpgrades.level(type)
                val effect = stringResource(type.effectRes, type.effectPerLevel * level)
                Text(
                    stringResource(R.string.stage_upgrade_effect, stringResource(type.nameRes), level, effect),
                    color = Ink,
                )
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WorkshopButton(R.string.stage_begin, true, onStart)
            WorkshopButton(R.string.return_title, true, onTitle)
        }
    }
}

@Composable
internal fun PauseMenu(
    onContinue: () -> Unit,
    onRecipes: () -> Unit,
    onGuide: () -> Unit,
    onRestart: () -> Unit,
    onTitle: () -> Unit,
) {
    MenuDialog(onContinue, Modifier.widthIn(max = 330.dp)) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            FlowTitle(stringResource(R.string.pause_title))
            WorkshopButton(R.string.pause_continue, true, onContinue, Modifier.fillMaxWidth())
            WorkshopButton(R.string.guide_recipes, true, onRecipes, Modifier.fillMaxWidth())
            WorkshopButton(R.string.guide_how_to_play, true, onGuide, Modifier.fillMaxWidth())
            WorkshopButton(R.string.stage_restart, true, onRestart, Modifier.fillMaxWidth())
            WorkshopButton(R.string.return_title, true, onTitle, Modifier.fillMaxWidth())
        }
    }
}

@Composable
internal fun ConfirmRunAction(action: RunAction, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val title = if (action == RunAction.RESTART) R.string.confirm_restart_title else R.string.confirm_return_title
    val confirm = if (action == RunAction.RESTART) R.string.stage_restart else R.string.return_title
    MenuDialog(onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FlowTitle(stringResource(title))
            Text(stringResource(R.string.confirm_progress_loss), color = Ink)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WorkshopButton(R.string.confirm_cancel, true, onDismiss)
                WorkshopButton(confirm, true, onConfirm, style = MenuButtonStyle.DANGER)
            }
        }
    }
}

@Composable
internal fun FinalResultScreen(state: GameUiState, onRestart: () -> Unit, onTitle: () -> Unit) {
    val statistics = state.statistics
    val seconds = statistics.playedMs / 1_000L
    val title = if (state.phase == GamePhase.GAME_CLEARED) R.string.game_clear else R.string.stage_game_over
    FlowPanel {
        FlowTitle(stringResource(title))
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val columns = if (maxWidth >= 380.dp) 2 else 1
            FlowRow(
                maxItemsInEachRow = columns,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.result_final_stage, state.stage.rules.number), color = Ink)
                    Text(stringResource(R.string.result_earned_gold, statistics.earnedGold), color = Gold)
                    Text(stringResource(R.string.result_wallet, state.gold), color = Gold)
                    Text(stringResource(R.string.stage_sales, statistics.sales), color = Ink)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.stage_missed, statistics.missedOrders), color = Ink)
                    Text(stringResource(R.string.result_success_rate, statistics.successRate), color = Ink)
                    Text(stringResource(R.string.result_quality, statistics.averageQuality), color = Ink)
                    Text(stringResource(R.string.result_time, seconds / 60, seconds % 60), color = MutedInk)
                }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WorkshopButton(R.string.stage_restart, true, onRestart)
            WorkshopButton(R.string.return_title, true, onTitle)
        }
    }
}

@Composable
private fun FlowPanel(content: @Composable ColumnScope.() -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        WorkshopPanel(Modifier.widthIn(max = 540.dp)) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp), content = content)
        }
    }
}

@Composable
private fun FlowTitle(title: String) {
    Text(title, color = Gold, style = MaterialTheme.typography.titleLarge)
}
