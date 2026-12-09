package com.example.finalgame

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

internal enum class GuidePage(@get:StringRes val label: Int) {
    HOW_TO_PLAY(R.string.guide_how_to_play),
    RECIPES(R.string.guide_recipes),
}

@Composable
internal fun TitleScreen(onStart: () -> Unit, onOpenGuide: (GuidePage) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WorkshopBackground)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        WorkshopPanel(Modifier.widthIn(max = 560.dp)) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CauldronIcon()
                Text(
                    stringResource(R.string.app_name),
                    color = Gold,
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                )
                Text(stringResource(R.string.title_korean), color = MutedInk)
                Button(
                    onClick = onStart,
                    shape = RectangleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = WorkshopBackground),
                ) {
                    Text(stringResource(R.string.title_start_game))
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                ) {
                    for (page in GuidePage.entries) {
                        WorkshopButton(page.label, true, { onOpenGuide(page) })
                    }
                }
            }
        }
    }
}

@Composable
internal fun GuideDialog(
    page: GuidePage,
    onPageChange: (GuidePage) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false),
    ) {
        Box(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth().fillMaxHeight(0.92f),
                shape = RectangleShape,
                border = BorderStroke(1.dp, PanelBorder),
                color = PanelBackground,
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (tab in GuidePage.entries) {
                            FilterChip(
                                selected = page == tab,
                                onClick = { onPageChange(tab) },
                                label = { Text(stringResource(tab.label)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    labelColor = Ink,
                                    selectedLabelColor = Gold,
                                    selectedContainerColor = WorkshopBackground,
                                ),
                            )
                        }
                        WorkshopButton(R.string.guide_close, true, onDismiss)
                    }
                    key(page) {
                        Column(
                            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            when (page) {
                                GuidePage.HOW_TO_PLAY -> HowToPlay()
                                GuidePage.RECIPES -> RecipeBook()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HowToPlay() {
    GuideStep(R.string.guide_check_order, R.string.guide_check_order_body)
    GuideStep(R.string.guide_brew, R.string.guide_brew_body)
    GuideStep(R.string.guide_sell, R.string.guide_sell_body)
    GuideStep(R.string.guide_stage, R.string.guide_stage_body)
}

@Composable
private fun GuideStep(@StringRes heading: Int, @StringRes body: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(heading), color = Gold, style = MaterialTheme.typography.titleSmall)
        Text(stringResource(body), color = Ink, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun RecipeBook() {
    Text(stringResource(R.string.guide_recipe_note), color = MutedInk, style = MaterialTheme.typography.bodySmall)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth >= 600.dp) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (recipe in PotionRecipe.entries) {
                    RecipeCard(recipe, Modifier.weight(1f))
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (recipe in PotionRecipe.entries) {
                    RecipeCard(recipe)
                }
            }
        }
    }
}

@Composable
private fun RecipeCard(recipe: PotionRecipe, modifier: Modifier = Modifier) {
    val (first, second) = recipe.ingredients.toList()
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RectangleShape,
        border = BorderStroke(1.dp, PanelBorder),
        color = WorkshopBackground,
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(stringResource(recipe.potion.nameRes), color = Gold, style = MaterialTheme.typography.titleSmall)
            Text(
                stringResource(
                    R.string.guide_recipe_ingredients,
                    stringResource(first.nameRes),
                    stringResource(second.nameRes),
                ),
                color = Ink,
            )
            Text(
                stringResource(R.string.guide_recipe_stats, recipe.durationMs / 1_000L, recipe.potion.price),
                color = MutedInk,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
