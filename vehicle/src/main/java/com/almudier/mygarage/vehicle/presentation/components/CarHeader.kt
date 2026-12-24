package com.almudier.mygarage.vehicle.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.almudier.mygarage.core.domain.vehicle.Vehicle
import com.almudier.mygarage.core.presentation.components.buttons.GarageIconButton
import com.almudier.mygarage.core.presentation.components.icons.GarageIcons
import com.almudier.mygarage.core.presentation.motion.garageSharedElement
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.shared.CarVisual
import com.almudier.mygarage.core.presentation.shared.carPhotoKey
import com.almudier.mygarage.core.presentation.shared.displayName
import com.almudier.mygarage.core.presentation.shared.makeAndYear
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme
import com.almudier.mygarage.vehicle.R

/**
 * Top of Dash: tap the car for its profile, or the arrows to go back to the garage.
 * There are no car tabs; the whole app follows the car picked in the garage.
 */
@Composable
fun CarHeader(
    vehicle: Vehicle,
    onOpenProfile: () -> Unit,
    onSwitchCar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val typography = GarageDesignTheme.typography

    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(GarageDesignTheme.spacing.sm),
    ) {
        Row(
            Modifier
                .weight(1f)
                .clip(RoundedCornerShape(GarageDesignTheme.radius.lg))
                .clickable(role = Role.Button, onClick = onOpenProfile),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(GarageDesignTheme.spacing.sm),
        ) {
            // A corner in dp, not a percentage: it stays the same while the photo grows into a larger one.
            CarVisual(vehicle, Modifier.garageSharedElement(carPhotoKey(vehicle.id)).size(48.dp), shape = RoundedCornerShape(24.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    vehicle.displayName,
                    style = typography.h3.copy(fontSize = 20.sp, lineHeight = 25.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    vehicle.makeAndYear,
                    style = typography.caption,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        GarageIconButton(GarageIcons.Swap, stringResource(R.string.car_switch), onClick = onSwitchCar)
    }
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun CarHeaderPreview() {
    Column(Modifier.padding(16.dp)) {
        CarHeader(Vehicle("v", "BMW", "330e", 2020, "M Sport", 48600, "", color = ""), onOpenProfile = {}, onSwitchCar = {})
        CarHeader(
            Vehicle("v", "Mercedes-Benz", "E 300 de Estate", 2023, "AMG Line Premium Plus Night Edition", 48600, "", color = ""),
            onOpenProfile = {},
            onSwitchCar = {},
        )
    }
}
