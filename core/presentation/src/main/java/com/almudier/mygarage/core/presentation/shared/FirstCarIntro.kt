package com.almudier.mygarage.core.presentation.shared

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.almudier.mygarage.core.domain.vehicle.RecordType
import com.almudier.mygarage.core.presentation.R
import com.almudier.mygarage.core.presentation.components.buttons.GarageButton
import com.almudier.mygarage.core.presentation.components.buttons.GarageIconButton
import com.almudier.mygarage.core.presentation.components.display.GarageSectionHeader
import com.almudier.mygarage.core.presentation.components.icons.GarageIcons
import com.almudier.mygarage.core.presentation.components.layout.GarageCard
import com.almudier.mygarage.core.presentation.components.layout.GarageScaffold
import com.almudier.mygarage.core.presentation.components.navigation.GarageTabTitle
import com.almudier.mygarage.core.presentation.motion.enterStagger
import com.almudier.mygarage.core.presentation.motion.rememberPlayOnce
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme

/**
 * The garage before it has a car: what the app keeps track of, and one action to add the first car.
 * Used by the welcome screen and by the empty garage. [actions] are the round buttons beside the title.
 */
@Composable
fun FirstCarIntro(onAddCar: () -> Unit, modifier: Modifier = Modifier, actions: @Composable RowScope.() -> Unit = {}) {
    val spacing = GarageDesignTheme.spacing
    val typography = GarageDesignTheme.typography
    val play = rememberPlayOnce()
    GarageScaffold(modifier, bottomBar = { AddCarBar(stringResource(R.string.garage_add_first), onAddCar) }) { barPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.nr)
                .padding(bottom = barPadding.calculateBottomPadding()),
        ) {
            GarageTabTitle(stringResource(R.string.garage_title), actions = actions)
            Text(
                stringResource(R.string.intro_title),
                style = typography.display,
                modifier = Modifier.padding(top = 28.dp).semantics { heading() },
            )
            Text(
                stringResource(R.string.intro_text),
                style = typography.bodyLarge.copy(color = GarageDesignTheme.colors.dim),
                modifier = Modifier.padding(top = spacing.sm, bottom = 14.dp),
            )
            Box(Modifier.heightIn(min = 44.dp), contentAlignment = Alignment.CenterStart) {
                GarageSectionHeader(stringResource(R.string.intro_tracks))
            }
            Column(Modifier.padding(bottom = spacing.nr), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                RecordType.entries.forEachIndexed { index, type -> TrackedType(type, Modifier.enterStagger(index, play)) }
            }
        }
    }
}

@Composable
private fun TrackedType(type: RecordType, modifier: Modifier) {
    val typography = GarageDesignTheme.typography
    GarageCard(modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            RecordTypeIcon(type, size = 44.dp)
            Column {
                Text(stringResource(type.pluralLabel), style = typography.label.copy(fontWeight = FontWeight.SemiBold))
                Text(
                    stringResource(type.pick(R.string.intro_track_maintenance, R.string.intro_track_upgrades, R.string.intro_track_detailing)),
                    style = typography.caption.copy(fontSize = 15.sp, lineHeight = 21.sp),
                )
            }
        }
    }
}

/** The action pinned at the bottom of the garage. */
@Composable
fun AddCarBar(text: String, onClick: () -> Unit) {
    GarageButton(
        text = text,
        onClick = onClick,
        leadingIcon = GarageIcons.Add,
        modifier = Modifier
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = GarageDesignTheme.spacing.nr, vertical = 10.dp)
            .fillMaxWidth(),
    )
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun FirstCarIntroPreview() {
    FirstCarIntro(onAddCar = {}) { GarageIconButton(GarageIcons.Settings, "Settings", onClick = {}) }
}

@Preview(fontScale = 1.3f)
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun FirstCarIntroLargeFontPreview() = FirstCarIntro(onAddCar = {})
