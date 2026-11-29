package com.julesmeister.tipid.feature.planner

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.feature.home.DiscoverPantryRecipesView
import com.julesmeister.tipid.ui.components.tipidGutterFor
import com.julesmeister.tipid.ui.components.tipidScreenWidth

/** The full recipe page for a planned meal, shown over the Calendar. */
@Composable
internal fun CalendarRecipeView(recipeId: String, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = tipidGutterFor(tipidScreenWidth()), vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        DiscoverPantryRecipesView(
            onDashboard = onClose,
            initialRecipeId = recipeId,
            onCloseRecipe = onClose
        )
    }
}
