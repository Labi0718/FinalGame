package com.example.finalgame

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

internal enum class GuidePage { HOW_TO_PLAY, RECIPES }

@Composable
internal fun GuideDialog(onDismiss: () -> Unit) {
    MenuDialog(onDismiss, Modifier.widthIn(max = 680.dp).fillMaxHeight(0.92f)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.guide_how_to_play), color = Gold, style = MaterialTheme.typography.titleLarge)
            MenuClose(onDismiss)
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            GuideStep(R.drawable.workshop_customer_02_normal, R.string.guide_check_order, R.string.guide_check_order_body)
            GuideStep(R.drawable.workshop_herb, R.string.menu_guide_ingredients, R.string.menu_guide_ingredients_body)
            GuideStep(R.drawable.workshop_cauldron_left, R.string.guide_brew, R.string.guide_brew_body)
            GuideStep(R.drawable.workshop_potion_heal, R.string.guide_sell, R.string.guide_sell_body)
            GuideStep(R.drawable.workshop_patience_frame, R.string.menu_guide_quality, R.string.menu_guide_quality_body)
            GuideStep(R.drawable.workshop_hud_timer, R.string.guide_stage, R.string.guide_stage_body)
            GuideStep(R.drawable.workshop_hud_coin, R.string.menu_guide_upgrades, R.string.menu_guide_upgrades_body)
        }
    }
}

@Composable
private fun GuideStep(@DrawableRes image: Int, @StringRes heading: Int, @StringRes body: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        PixelArt(image, Modifier.size(54.dp, 42.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(stringResource(heading), color = Gold, style = MaterialTheme.typography.titleSmall)
            Text(stringResource(body), color = Ink, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
internal fun RecipeBook(onClose: () -> Unit) {
    val description = stringResource(R.string.menu_recipe_description)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val header = 48.dp
        val unit = minOf(maxWidth / 320, (maxHeight - header).coerceAtLeast(0.dp) / 180)
        PixelArt(
            R.drawable.workshop_ui_recipe_book,
            Modifier.align(Alignment.BottomCenter).size(unit * 320, unit * 180)
                .semantics { contentDescription = description },
        )
        MenuClose(onClose, Modifier.align(Alignment.TopEnd))
    }
}
