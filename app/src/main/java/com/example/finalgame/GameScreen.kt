package com.example.finalgame

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.finalgame.ui.theme.FinalGameTheme

internal data class GameUiState(
    val stage: Int = 1,
    val gold: Int = 0,
)

private val WorkshopBackground = Color(0xFF141222)
private val PanelBackground = Color(0xFF211C33)
private val PanelBorder = Color(0xFF655476)
private val Gold = Color(0xFFFFD484)
private val Ink = Color(0xFFF4ECFF)
private val MutedInk = Color(0xFFC5B9D8)

@Composable
internal fun GameRoute() {
    GameScreen(state = GameUiState())
}

@Composable
internal fun GameScreen(state: GameUiState) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(WorkshopBackground)
            .safeDrawingPadding()
            .padding(12.dp),
    ) {
        val useSidePanels = maxWidth >= 580.dp
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GameHud(state)
            if (useSidePanels) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CustomerQueue(Modifier.weight(1f))
                    BrewingStation(Modifier.weight(2f))
                    IngredientPanel(Modifier.weight(1f))
                }
            } else {
                CustomerQueue()
                BrewingStation()
                IngredientPanel()
            }
        }
    }
}

@Composable
private fun GameHud(state: GameUiState) {
    WorkshopPanel {
        Text(
            text = stringResource(R.string.app_name),
            color = Gold,
            style = MaterialTheme.typography.titleLarge,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(stringResource(R.string.workshop_stage, state.stage), color = Ink)
            Text(stringResource(R.string.workshop_gold, state.gold), color = Gold)
        }
    }
}

@Composable
private fun CustomerQueue(modifier: Modifier = Modifier) {
    WorkshopPanel(modifier) {
        PanelTitle(stringResource(R.string.workshop_orders))
        Text(stringResource(R.string.workshop_no_orders), color = MutedInk)
    }
}

@Composable
private fun BrewingStation(modifier: Modifier = Modifier) {
    WorkshopPanel(modifier) {
        PanelTitle(stringResource(R.string.workshop_brewing))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CauldronSlot(number = 1, modifier = Modifier.weight(1f))
            CauldronSlot(number = 2, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun CauldronSlot(number: Int, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.background(WorkshopBackground).padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Canvas(Modifier.size(48.dp)) {
            val pixel = size.width / 12
            drawRect(PanelBorder, Offset(pixel, 3 * pixel), Size(10 * pixel, 2 * pixel))
            drawRect(PanelBorder, Offset(2 * pixel, 5 * pixel), Size(8 * pixel, 4 * pixel))
            drawRect(PanelBorder, Offset(3 * pixel, 9 * pixel), Size(6 * pixel, pixel))
            drawRect(Gold, Offset(2 * pixel, 3 * pixel), Size(8 * pixel, pixel))
        }
        Text(stringResource(R.string.workshop_cauldron, number), color = Ink)
        Text(stringResource(R.string.workshop_idle), color = MutedInk)
    }
}

@Composable
private fun IngredientPanel(modifier: Modifier = Modifier) {
    WorkshopPanel(modifier) {
        PanelTitle(stringResource(R.string.workshop_ingredients))
        Text(stringResource(R.string.workshop_no_ingredients), color = MutedInk)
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
        GameScreen(GameUiState())
    }
}

@Preview(widthDp = 360, heightDp = 600, showBackground = true)
@Composable
private fun NarrowWorkshopPreview() {
    FinalGameTheme(darkTheme = true, dynamicColor = false) {
        GameScreen(GameUiState())
    }
}
