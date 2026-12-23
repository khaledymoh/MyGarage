package com.almudier.mygarage.core.presentation.components.layout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.almudier.mygarage.core.presentation.components.buttons.GarageButton
import com.almudier.mygarage.core.presentation.components.navigation.GarageTopBar
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme

/**
 * A screen with a sticky [topBar] and [bottomBar] on the page background. [content] fills the whole
 * screen and receives padding equal to the bars' heights; apply it inside the scroll container so
 * content can pass beneath the bars.
 */
@Composable
fun GarageScaffold(
    modifier: Modifier = Modifier,
    topBar: (@Composable () -> Unit)? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    content: @Composable BoxScope.(PaddingValues) -> Unit,
) {
    val background = GarageDesignTheme.colors.background

    // Subcomposed so the bars are measured before the content: the first frame already has the right padding.
    SubcomposeLayout(modifier.fillMaxSize().background(background)) { constraints ->
        val barConstraints = constraints.copy(minHeight = 0)
        fun measureBar(slot: ScaffoldSlot, bar: (@Composable () -> Unit)?) = bar?.let {
            subcompose(slot) { Box(Modifier.fillMaxWidth().background(background)) { it() } }.first().measure(barConstraints)
        }
        val top = measureBar(ScaffoldSlot.Top, topBar)
        val bottom = measureBar(ScaffoldSlot.Bottom, bottomBar)
        val padding = PaddingValues(top = (top?.height ?: 0).toDp(), bottom = (bottom?.height ?: 0).toDp())
        val body = subcompose(ScaffoldSlot.Content) { Box(Modifier.fillMaxSize()) { content(padding) } }
            .first()
            .measure(constraints)

        layout(constraints.maxWidth, constraints.maxHeight) {
            body.place(0, 0)
            top?.place(0, 0)
            bottom?.let { it.place(0, constraints.maxHeight - it.height) }
        }
    }
}

private enum class ScaffoldSlot { Top, Bottom, Content }

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun GarageScaffoldPreview() {
    GarageScaffold(
        Modifier.height(320.dp),
        topBar = { GarageTopBar(title = { Text("Add log") }) },
        bottomBar = { GarageButton("Save", onClick = {}, Modifier.fillMaxWidth().padding(16.dp)) },
    ) { padding ->
        GarageCard(Modifier.padding(padding).padding(horizontal = 16.dp).fillMaxWidth()) { Text("Content") }
    }
}
