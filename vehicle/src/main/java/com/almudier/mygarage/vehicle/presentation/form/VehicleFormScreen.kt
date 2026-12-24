package com.almudier.mygarage.vehicle.presentation.form

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.almudier.mygarage.core.domain.vehicle.EMPTY_VEHICLE
import com.almudier.mygarage.core.presentation.R as CoreR
import com.almudier.mygarage.core.presentation.components.buttons.GarageButton
import com.almudier.mygarage.core.presentation.components.buttons.GarageIconButton
import com.almudier.mygarage.core.presentation.components.buttons.GarageIconButtonStyle
import com.almudier.mygarage.core.presentation.components.buttons.GarageTextButton
import com.almudier.mygarage.core.presentation.components.display.LateSpinner
import com.almudier.mygarage.core.presentation.components.icons.GarageIcons
import com.almudier.mygarage.core.presentation.components.input.FieldMarks
import com.almudier.mygarage.core.presentation.components.input.GarageFieldGroup
import com.almudier.mygarage.core.presentation.components.input.GarageFieldRow
import com.almudier.mygarage.core.presentation.components.input.GarageTextField
import com.almudier.mygarage.core.presentation.components.input.GroupedDigits
import com.almudier.mygarage.core.presentation.components.input.marks
import com.almudier.mygarage.core.presentation.components.input.placeOf
import com.almudier.mygarage.core.presentation.components.input.rememberFieldMarks
import com.almudier.mygarage.core.presentation.components.layout.GarageCard
import com.almudier.mygarage.core.presentation.components.layout.GarageCardStyle
import com.almudier.mygarage.core.presentation.components.layout.GarageScaffold
import com.almudier.mygarage.core.presentation.components.navigation.GarageTopBar
import com.almudier.mygarage.core.presentation.components.navigation.GarageTopBarTitle
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.shared.CarVisual
import com.almudier.mygarage.core.presentation.shared.DiscardChangesDialog
import com.almudier.mygarage.core.presentation.shared.LoadFailed
import com.almudier.mygarage.core.presentation.text.formatNumber
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme
import com.almudier.mygarage.vehicle.R
import com.almudier.mygarage.vehicle.api.VehicleFormRoute
import com.almudier.mygarage.vehicle.presentation.form.VehicleFormContract.Intent

private val WORDS_THEN_NEXT = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next)

@Composable
fun VehicleFormScreen(route: VehicleFormRoute, viewModel: VehicleFormViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var refusedSaves by remember { mutableIntStateOf(0) }
    val isEditing = route.vehicleId != null
    // Until Load arrives the state is an empty new car, which would show for a frame.
    val isLoading = state.isLoading || state.vehicleId != route.vehicleId

    LaunchedEffect(route.vehicleId) { viewModel.onEvent(Intent.Load(route.vehicleId)) }

    LaunchedEffect(viewModel) {
        viewModel.uiEffect.collect { effect ->
            when (effect) {
                VehicleFormContract.Effect.SaveRefused -> refusedSaves++
            }
        }
    }

    BackHandler(enabled = state.hasUnsavedChanges) { viewModel.onEvent(Intent.Back) }

    VehicleFormContent(state.copy(editing = isEditing, isLoading = isLoading), viewModel::onEvent, refusedSaves)
}

/**
 * @param refusedSaves how often saving was refused. When it grows, the invalid fields shake and the
 * first one is scrolled into view and focused.
 */
@Composable
fun VehicleFormContent(
    state: VehicleFormContract.State,
    onEvent: (Intent) -> Unit,
    refusedSaves: Int = 0,
) {
    val spacing = GarageDesignTheme.spacing
    val fields = rememberFieldMarks(state.invalid, state.showInvalid, refusedSaves)

    if (state.isAskingToDiscard) {
        DiscardChangesDialog(onKeepEditing = { onEvent(Intent.KeepEditing) }, onDiscard = { onEvent(Intent.Discard) })
    }
    GarageScaffold(
        topBar = {
            GarageTopBar(
                navigationIcon = { GarageIconButton(GarageIcons.Close, stringResource(CoreR.string.common_close), onClick = { onEvent(Intent.Back) }) },
                title = { GarageTopBarTitle(stringResource(if (state.editing) R.string.vehicle_form_edit_title else R.string.vehicle_form_add_title)) },
            )
        },
        bottomBar = if (state.isLoading || state.loadFailed) null else ({ SaveBar(state.editing, state.isSaving, onSave = { onEvent(Intent.Save) }) }),
    ) { barPadding ->
        if (state.isLoading) {
            LateSpinner()
            return@GarageScaffold
        }
        if (state.loadFailed) {
            LoadFailed(
                stringResource(R.string.vehicle_form_load_failed_title),
                stringResource(R.string.vehicle_form_load_failed_text),
                onRetry = { onEvent(Intent.Retry) },
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(top = barPadding.calculateTopPadding() + spacing.xl),
            )
            return@GarageScaffold
        }
        Column(
            Modifier
                .fillMaxSize()
                // Outside the scroll: it ends above the button and the keyboard, so the focused field is never behind them.
                .padding(bottom = barPadding.calculateBottomPadding())
                .verticalScroll(rememberScrollState())
                .padding(top = barPadding.calculateTopPadding() + spacing.xxs, bottom = spacing.sm)
                .padding(horizontal = spacing.nr),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            PhotoField(state.photoUri?.takeIf { it.isNotBlank() }, onChange = { onEvent(Intent.Update("photoUri", it)) })
            MainFields(state, fields, onEvent)
            OptionalFields(state, onEvent)
        }
    }
}

/** The page's main action. It stays above the keyboard. */
@Composable
private fun SaveBar(isEditing: Boolean, isSaving: Boolean, onSave: () -> Unit) {
    GarageButton(
        text = stringResource(if (isEditing) R.string.vehicle_form_save_changes else R.string.vehicle_form_add_title),
        onClick = onSave,
        loading = isSaving,
        modifier = Modifier
            .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
            .padding(horizontal = GarageDesignTheme.spacing.nr, vertical = 10.dp)
            .fillMaxWidth(),
    )
}

@Composable
private fun PhotoField(photo: String?, onChange: (String) -> Unit) {
    val typography = GarageDesignTheme.typography
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let { onChange(it.toString()) } }
    val pick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }

    if (photo == null) {
        GarageCard(
            Modifier.fillMaxWidth().heightIn(min = 110.dp),
            style = GarageCardStyle.DASHED,
            onClick = pick,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(GarageIcons.Camera, contentDescription = null, tint = GarageDesignTheme.colors.text, modifier = Modifier.size(28.dp))
                Text(
                    stringResource(R.string.vehicle_form_photo_label),
                    style = typography.label.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.padding(top = GarageDesignTheme.spacing.xxs),
                )
                Text(stringResource(R.string.vehicle_form_photo_hint), style = typography.caption.copy(textAlign = TextAlign.Center))
            }
        }
        return
    }

    Box {
        CarVisual(EMPTY_VEHICLE.copy(photoUri = photo), Modifier.fillMaxWidth().height(190.dp))
        Row(
            Modifier.align(Alignment.TopEnd).padding(GarageDesignTheme.spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(GarageDesignTheme.spacing.xs),
        ) {
            GarageIconButton(GarageIcons.Camera, stringResource(R.string.vehicle_form_photo_change), onClick = pick)
            GarageIconButton(
                GarageIcons.Delete,
                stringResource(R.string.vehicle_form_photo_remove),
                onClick = { onChange("") },
                style = GarageIconButtonStyle.DANGER,
            )
        }
    }
}

/** The details every car needs, and its trim. */
@Composable
private fun MainFields(state: VehicleFormContract.State, fields: FieldMarks<VehicleField>, onEvent: (Intent) -> Unit) {
    val manufacturerMessage = stringResource(R.string.vehicle_form_missing_manufacturer).takeIf { fields.isMarked(VehicleField.MANUFACTURER) }
    val modelMessage = stringResource(R.string.vehicle_form_missing_model).takeIf { fields.isMarked(VehicleField.MODEL) }
    val yearMessage = stringResource(R.string.vehicle_form_missing_year).takeIf { fields.isMarked(VehicleField.YEAR) }
    val minMileage = formatNumber(state.minMileage)
    val mileageMessage = when {
        state.isMileageBelowLatestService -> stringResource(R.string.vehicle_form_mileage_below_service, minMileage)
        fields.isMarked(VehicleField.MILEAGE) -> stringResource(R.string.vehicle_form_missing_mileage)
        else -> null
    }
    val number = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next)

    Column {
        GarageFieldGroup {
            GarageFieldRow(Modifier.placeOf(fields, VehicleField.MANUFACTURER), isFirst = true, message = manufacturerMessage) {
                GarageTextField(
                    value = state.manufacturer,
                    onValueChange = { onEvent(Intent.Update("manufacturer", it)) },
                    label = stringResource(R.string.vehicle_form_manufacturer_label),
                    placeholder = stringResource(R.string.vehicle_form_manufacturer_placeholder),
                    keyboardOptions = WORDS_THEN_NEXT,
                    isError = manufacturerMessage != null,
                    supportingText = manufacturerMessage,
                    modifier = Modifier.marks(fields, VehicleField.MANUFACTURER),
                )
            }
            GarageFieldRow(
                Modifier.placeOf(fields, VehicleField.MODEL).placeOf(fields, VehicleField.YEAR),
                message = listOfNotNull(modelMessage, yearMessage).takeIf { it.isNotEmpty() }?.joinToString("\n"),
                start = {
                    GarageTextField(
                        value = state.model,
                        onValueChange = { onEvent(Intent.Update("model", it)) },
                        label = stringResource(R.string.vehicle_form_model_label),
                        placeholder = stringResource(R.string.vehicle_form_model_placeholder),
                        keyboardOptions = WORDS_THEN_NEXT,
                        isError = modelMessage != null,
                        supportingText = modelMessage,
                        modifier = Modifier.marks(fields, VehicleField.MODEL),
                    )
                },
                end = {
                    GarageTextField(
                        value = state.year,
                        onValueChange = { onEvent(Intent.Update("year", it)) },
                        label = stringResource(R.string.vehicle_form_year_label),
                        placeholder = stringResource(R.string.vehicle_form_year_placeholder),
                        keyboardOptions = number,
                        isError = yearMessage != null,
                        supportingText = yearMessage,
                        modifier = Modifier.marks(fields, VehicleField.YEAR),
                    )
                },
            )
            GarageFieldRow {
                GarageTextField(
                    value = state.trim,
                    onValueChange = { onEvent(Intent.Update("trim", it)) },
                    label = stringResource(R.string.vehicle_form_trim_label),
                    placeholder = stringResource(R.string.vehicle_form_optional),
                    keyboardOptions = WORDS_THEN_NEXT,
                )
            }
            GarageFieldRow(Modifier.placeOf(fields, VehicleField.MILEAGE), isLast = true, message = mileageMessage) {
                GarageTextField(
                    value = state.mileage,
                    onValueChange = { onEvent(Intent.Update("mileage", it)) },
                    label = stringResource(R.string.vehicle_form_mileage_label),
                    placeholder = stringResource(R.string.vehicle_form_mileage_placeholder),
                    trailing = { Text(stringResource(R.string.log_km)) },
                    keyboardOptions = number,
                    visualTransformation = GroupedDigits,
                    isError = mileageMessage != null,
                    supportingText = mileageMessage,
                    modifier = Modifier.marks(fields, VehicleField.MILEAGE),
                )
            }
        }
        if (state.isMileageBelowLatestService) {
            GarageTextButton(
                stringResource(R.string.vehicle_form_use_mileage, minMileage),
                onClick = { onEvent(Intent.Update("mileage", state.minMileage.toString())) },
            )
        }
    }
}

@Composable
private fun OptionalFields(state: VehicleFormContract.State, onEvent: (Intent) -> Unit) {
    val optional = stringResource(R.string.vehicle_form_optional)

    GarageFieldGroup {
        GarageFieldRow(
            isFirst = true,
            start = {
                GarageTextField(
                    value = state.plate,
                    onValueChange = { onEvent(Intent.Update("plate", it)) },
                    label = stringResource(R.string.vehicle_form_plate_label),
                    placeholder = optional,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Next),
                )
            },
            end = {
                GarageTextField(
                    value = state.color,
                    onValueChange = { onEvent(Intent.Update("color", it)) },
                    label = stringResource(R.string.vehicle_form_color_label),
                    placeholder = optional,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                )
            },
        )
        GarageFieldRow(isLast = true) {
            GarageTextField(
                value = state.vin,
                onValueChange = { onEvent(Intent.Update("vin", it)) },
                label = stringResource(R.string.vehicle_form_vin_label),
                placeholder = stringResource(R.string.vehicle_form_vin_hint),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Done),
            )
        }
    }
}

private val PREVIEW_STATE = VehicleFormContract.State(
    manufacturer = "BMW", model = "330e", year = "2020", trim = "M Sport", mileage = "98000", color = "White",
)

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun VehicleFormPreview() = VehicleFormContent(PREVIEW_STATE, onEvent = {})

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun VehicleFormMissingPreview() =
    VehicleFormContent(VehicleFormContract.State(manufacturer = "BMW", showInvalid = true), onEvent = {})

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun VehicleFormLowMileagePreview() =
    VehicleFormContent(PREVIEW_STATE.copy(editing = true, mileage = "47900", minMileage = 48600, photoUri = "preview"), onEvent = {})

@Preview
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun VehicleFormSavingPreview() = VehicleFormContent(PREVIEW_STATE.copy(isSaving = true), onEvent = {})

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun VehicleFormDiscardPreview() = VehicleFormContent(PREVIEW_STATE.copy(isAskingToDiscard = true), onEvent = {})

@Preview
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun VehicleFormLoadingPreview() = VehicleFormContent(PREVIEW_STATE.copy(editing = true, isLoading = true), onEvent = {})

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun VehicleFormLoadFailedPreview() = VehicleFormContent(VehicleFormContract.State(editing = true, loadFailed = true), onEvent = {})

@Preview(fontScale = 1.3f)
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun VehicleFormLargeFontPreview() = VehicleFormContent(PREVIEW_STATE.copy(showInvalid = true, year = "", mileage = ""), onEvent = {})
