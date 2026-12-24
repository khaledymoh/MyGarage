package com.almudier.mygarage.core.presentation.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.almudier.mygarage.core.domain.vehicle.Vehicle
import com.almudier.mygarage.core.presentation.components.display.rememberSharedPhotoModel
import com.almudier.mygarage.core.presentation.components.icons.GarageIcons
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme

/** What a car is called everywhere: "330e M Sport". */
val Vehicle.displayName: String
    get() = listOf(model, trim).filter { it.isNotBlank() }.joinToString(" ")

/** The line under [displayName]: "BMW 2020". */
val Vehicle.makeAndYear: String
    get() = listOf(manufacturer, if (year > 0) year.toString() else "").filter { it.isNotBlank() }.joinToString(" ")

/** Cars stand low in their photos, so a wide crop keeps a little more of the lower half. */
private val PHOTO_ALIGNMENT = BiasAlignment(horizontalBias = 0f, verticalBias = 0.2f)

/**
 * The car picture: the user's photo, or a car icon on a neutral fill when there is none or it can't be read. Give every place that shows
 * the same car `Modifier.garageSharedElement(carPhotoKey(vehicle.id))`, and it travels between them.
 */
@Composable
fun CarVisual(
    vehicle: Vehicle,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(GarageDesignTheme.radius.lg),
) {
    val photo = vehicle.photoUri?.takeIf { it.isNotBlank() }
    var isUnreadable by remember(photo) { mutableStateOf(false) }

    Box(
        modifier = modifier.clip(shape).background(GarageDesignTheme.colors.line),
        contentAlignment = Alignment.Center,
    ) {
        if (photo != null && !isUnreadable) {
            AsyncImage(
                model = rememberSharedPhotoModel(photo),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alignment = PHOTO_ALIGNMENT,
                onError = { isUnreadable = true },
            )
        } else {
            Icon(
                GarageIcons.Car,
                contentDescription = null,
                tint = GarageDesignTheme.colors.dim,
                modifier = Modifier.sizeIn(maxWidth = 160.dp, maxHeight = 160.dp).fillMaxSize(0.5f),
            )
        }
    }
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun CarVisualPreview() {
    val car = Vehicle("v", "BMW", "330e", 2020, "M Sport", 48600, "", color = "Grey")

    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CarVisual(car, Modifier.fillMaxWidth().height(200.dp))
        CarVisual(car, Modifier.size(48.dp))
    }
}
