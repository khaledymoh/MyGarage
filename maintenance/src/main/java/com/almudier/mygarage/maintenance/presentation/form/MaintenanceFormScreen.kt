package com.almudier.mygarage.maintenance.presentation.form

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.almudier.mygarage.core.domain.vehicle.RecordType
import com.almudier.mygarage.core.presentation.R as CoreR
import com.almudier.mygarage.core.presentation.components.buttons.GarageButton
import com.almudier.mygarage.core.presentation.components.buttons.GarageChip
import com.almudier.mygarage.core.presentation.components.buttons.GarageChipSize
import com.almudier.mygarage.core.presentation.components.buttons.GarageChipStyle
import com.almudier.mygarage.core.presentation.components.buttons.GarageIconButton
import com.almudier.mygarage.core.presentation.components.buttons.GarageIconButtonStyle
import com.almudier.mygarage.core.presentation.components.buttons.GarageTextButton
import com.almudier.mygarage.core.presentation.components.display.GarageSectionHeader
import com.almudier.mygarage.core.presentation.components.display.GarageSectionHeaderStyle
import com.almudier.mygarage.core.presentation.components.display.LateSpinner
import com.almudier.mygarage.core.presentation.components.icons.GarageIcons
import com.almudier.mygarage.core.presentation.components.input.FieldMarks
import com.almudier.mygarage.core.presentation.components.input.GarageDateSheet
import com.almudier.mygarage.core.presentation.components.input.GarageFieldGroup
import com.almudier.mygarage.core.presentation.components.input.GarageFieldRow
import com.almudier.mygarage.core.presentation.components.input.GarageSearchPickerField
import com.almudier.mygarage.core.presentation.components.input.GarageTextField
import com.almudier.mygarage.core.presentation.components.input.GroupedDigits
import com.almudier.mygarage.core.presentation.components.input.marks
import com.almudier.mygarage.core.presentation.components.input.placeOf
import com.almudier.mygarage.core.presentation.components.input.rememberFieldMarks
import com.almudier.mygarage.core.presentation.components.layout.GarageScaffold
import com.almudier.mygarage.core.presentation.components.navigation.GarageTopBar
import com.almudier.mygarage.core.presentation.components.navigation.GarageTopBarTitle
import com.almudier.mygarage.core.presentation.motion.GarageMotion
import com.almudier.mygarage.core.presentation.motion.garageContainerIcon
import com.almudier.mygarage.core.presentation.motion.garageSharedContainer
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.shared.ADD_RECORD_KEY
import com.almudier.mygarage.core.presentation.shared.AttachmentField
import com.almudier.mygarage.core.presentation.shared.DiscardChangesDialog
import com.almudier.mygarage.core.presentation.shared.LoadFailed
import com.almudier.mygarage.core.presentation.shared.LocalCurrency
import com.almudier.mygarage.core.presentation.shared.RecordTypeTabs
import com.almudier.mygarage.core.presentation.shared.accent
import com.almudier.mygarage.core.presentation.shared.formatMoney
import com.almudier.mygarage.core.presentation.shared.pick
import com.almudier.mygarage.core.presentation.text.formatDate
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme
import com.almudier.mygarage.maintenance.R
import com.almudier.mygarage.maintenance.api.MaintenanceFormRoute
import com.almudier.mygarage.maintenance.presentation.form.MaintenanceFormContract.Intent
import com.almudier.mygarage.maintenance.presentation.form.MaintenanceFormContract.ItemForm
import java.time.LocalDate

private val SECTION_HEIGHT = 44.dp

@Composable
fun MaintenanceFormScreen(route: MaintenanceFormRoute, viewModel: MaintenanceFormViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var refusedSaves by remember { mutableIntStateOf(0) }
    val isEditing = route.recordId != null
    // Until Load arrives the state is an empty new record, which would show for a frame and then change.
    val isWaiting = (isEditing || route.type != null) && state.vehicleId != route.vehicleId

    LaunchedEffect(route.vehicleId, route.recordId) {
        viewModel.onEvent(Intent.Load(route.vehicleId, route.recordId, RecordType.fromStored(route.type)))
    }

    LaunchedEffect(viewModel) {
        viewModel.uiEffect.collect { effect ->
            when (effect) {
                MaintenanceFormContract.Effect.SaveRefused -> refusedSaves++
            }
        }
    }

    BackHandler(enabled = state.hasUnsavedChanges) { viewModel.onEvent(Intent.Back) }

    MaintenanceFormContent(
        isEditing = isEditing,
        type = state.type,
        date = state.date,
        mileage = state.mileage,
        workshop = state.workshop,
        notes = state.notes,
        receipt = state.receipt,
        hasUnloadedReceipt = state.hasUnloadedReceipt,
        items = state.items,
        services = state.services,
        totalCost = state.totalCost,
        missing = state.missing,
        showMissing = state.showMissing,
        isSaving = state.isSaving,
        isLoading = state.isLoading || isWaiting,
        loadFailed = state.loadFailed,
        isAskingToDiscard = state.isAskingToDiscard,
        onEvent = viewModel::onEvent,
        modifier = if (isEditing) Modifier else Modifier.garageSharedContainer(ADD_RECORD_KEY),
        refusedSaves = refusedSaves,
    )
}

/**
 * @param hasUnloadedReceipt the record has a saved receipt that isn't in [receipt].
 * @param loadFailed the record couldn't be read: only a message with Try again is shown.
 * @param missing what stops the form from being saved. It is only marked when [showMissing] is set.
 * @param refusedSaves how often saving was refused. When it grows, the missing fields shake and the
 * first one is scrolled into view and focused.
 */
@Composable
fun MaintenanceFormContent(
    isEditing: Boolean,
    type: RecordType,
    date: String,
    mileage: String,
    workshop: String,
    notes: String,
    receipt: String?,
    hasUnloadedReceipt: Boolean,
    items: List<ItemForm>,
    services: List<String>,
    totalCost: Double,
    missing: List<FormField>,
    showMissing: Boolean,
    isSaving: Boolean,
    isLoading: Boolean,
    loadFailed: Boolean,
    isAskingToDiscard: Boolean,
    onEvent: (Intent) -> Unit,
    modifier: Modifier = Modifier,
    refusedSaves: Int = 0,
) {
    val spacing = GarageDesignTheme.spacing
    val focusManager = LocalFocusManager.current
    var showDatePicker by remember { mutableStateOf(false) }
    val pickReceipt = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onEvent(Intent.SetReceipt(uri.toString()))
    }
    val fields = rememberFieldMarks(missing, showMissing, refusedSaves, canType = { it != FormField.Date && it !is FormField.Service })

    if (showDatePicker) {
        GarageDateSheet(
            selected = runCatching { LocalDate.parse(date) }.getOrNull(),
            onPick = {
                onEvent(Intent.Update("date", it.toString()))
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }

    if (isAskingToDiscard) DiscardChangesDialog(onKeepEditing = { onEvent(Intent.KeepEditing) }, onDiscard = { onEvent(Intent.Discard) })

    GarageScaffold(
        modifier = modifier,
        topBar = {
            GarageTopBar(
                navigationIcon = {
                    GarageIconButton(
                        icon = GarageIcons.Close,
                        contentDescription = stringResource(CoreR.string.common_close),
                        onClick = { onEvent(Intent.Back) },
                        iconModifier = if (isEditing) Modifier else Modifier.garageContainerIcon(ADD_RECORD_KEY, isOpened = true),
                    )
                },
                title = { GarageTopBarTitle(stringResource(if (isEditing) R.string.form_edit_title else R.string.form_add_title)) },
            )
        },
        bottomBar = if (isLoading || loadFailed) null else ({ SaveBar(totalCost, isSaving, onSave = { onEvent(Intent.Save) }) }),
    ) { barPadding ->
        if (isLoading) {
            LateSpinner()
            return@GarageScaffold
        }
        if (loadFailed) {
            LoadFailed(
                stringResource(R.string.record_load_failed_title),
                stringResource(R.string.form_load_failed_text),
                onRetry = { onEvent(Intent.Retry) },
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(top = barPadding.calculateTopPadding() + spacing.xl),
            )
            return@GarageScaffold
        }
        Column(
            Modifier
                .fillMaxSize()
                // Outside the scroll: it ends above Save and the keyboard, so the focused field is never behind them.
                .padding(bottom = barPadding.calculateBottomPadding())
                .verticalScroll(rememberScrollState())
                .padding(top = barPadding.calculateTopPadding() + spacing.xs, bottom = spacing.xs)
                .padding(horizontal = spacing.nr),
        ) {
            RecordTypeTabs(type, onSelect = { onEvent(Intent.SetType(it)) })
            VisitFields(
                type = type,
                date = date,
                mileage = mileage,
                workshop = workshop,
                notes = notes,
                receipt = receipt,
                hasUnloadedReceipt = hasUnloadedReceipt,
                fields = fields,
                onPickDate = {
                    focusManager.clearFocus()
                    showDatePicker = true
                },
                onPickReceipt = { pickReceipt.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                onEvent = onEvent,
                modifier = Modifier.padding(top = spacing.sm),
            )
            Box(Modifier.heightIn(min = SECTION_HEIGHT), contentAlignment = Alignment.CenterStart) {
                GarageSectionHeader(stringResource(R.string.form_items))
            }
            AnimatedVisibility(
                visible = type == RecordType.DETAILING,
                enter = expandVertically(GarageMotion.standard()) + fadeIn(GarageMotion.standard()),
                exit = shrinkVertically(GarageMotion.standard()) + fadeOut(GarageMotion.quick()),
            ) { QuickPicks(items.firstOrNull()?.service.orEmpty(), onEvent) }
            AnimatedItems(items) { index, item, isRemoved ->
                ItemEditor(
                    index = index,
                    item = item,
                    type = type,
                    services = services,
                    isOnlyItem = items.size == 1,
                    fields = fields,
                    onEvent = { if (!isRemoved) onEvent(it) },
                    modifier = Modifier.padding(top = if (index > 0) spacing.xs else 0.dp),
                )
            }
            GarageTextButton(
                stringResource(if (type == RecordType.UPGRADE) R.string.form_add_upgrade else R.string.form_add_item),
                onClick = { onEvent(Intent.AddItem) },
                leadingIcon = GarageIcons.Add,
            )
        }
    }
}

/** The page's main action, with the running total. It stays above the keyboard. */
@Composable
private fun SaveBar(totalCost: Double, isSaving: Boolean, onSave: () -> Unit) {
    GarageButton(
        onClick = onSave,
        loading = isSaving,
        modifier = Modifier
            .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
            .padding(horizontal = GarageDesignTheme.spacing.nr, vertical = 10.dp)
            .fillMaxWidth(),
    ) {
        Text(stringResource(CoreR.string.common_save))
        Text(
            stringResource(R.string.form_total, formatMoney(totalCost, LocalCurrency.current)),
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}

/** The facts of the visit, joined in one box. */
@Composable
private fun VisitFields(
    type: RecordType,
    date: String,
    mileage: String,
    workshop: String,
    notes: String,
    receipt: String?,
    hasUnloadedReceipt: Boolean,
    fields: FieldMarks<FormField>,
    onPickDate: () -> Unit,
    onPickReceipt: () -> Unit,
    onEvent: (Intent) -> Unit,
    modifier: Modifier = Modifier,
) {
    fun update(field: String, value: String) = onEvent(Intent.Update(field, value))
    val dateMessage = stringResource(R.string.form_missing_date).takeIf { fields.isMarked(FormField.Date) }
    val mileageMessage = stringResource(R.string.form_invalid_mileage).takeIf { fields.isMarked(FormField.Mileage) }
    val optional = stringResource(R.string.form_optional)

    GarageFieldGroup(modifier) {
        GarageFieldRow(
            modifier = Modifier.placeOf(fields, FormField.Date).placeOf(fields, FormField.Mileage),
            isFirst = true,
            message = joinMessages(dateMessage, mileageMessage),
            showEnd = type.tracksMileage,
            start = {
                GarageTextField(
                    value = formatDate(date),
                    onValueChange = {},
                    label = stringResource(R.string.form_date),
                    placeholder = stringResource(R.string.form_not_chosen),
                    readOnly = true,
                    onClick = onPickDate,
                    trailing = { Icon(GarageIcons.Calendar, contentDescription = null, Modifier.size(22.dp)) },
                    isError = dateMessage != null,
                    supportingText = dateMessage,
                    modifier = Modifier.marks(fields, FormField.Date),
                )
            },
            end = {
                GarageTextField(
                    value = mileage,
                    onValueChange = { update("mileage", it) },
                    label = stringResource(R.string.form_mileage),
                    placeholder = optional,
                    trailing = { Text(stringResource(R.string.form_km)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    visualTransformation = GroupedDigits,
                    isError = mileageMessage != null,
                    supportingText = mileageMessage,
                    modifier = Modifier.marks(fields, FormField.Mileage),
                )
            },
        )
        GarageFieldRow {
            GarageTextField(
                value = workshop,
                onValueChange = { update("workshop", it) },
                label = stringResource(type.pick(R.string.form_workshop, R.string.form_installed_by, R.string.form_detailer)),
                placeholder = optional,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )
        }
        GarageFieldRow {
            GarageTextField(
                value = notes,
                onValueChange = { update("notes", it) },
                label = stringResource(type.pick(R.string.form_visit_notes, R.string.form_upgrade_notes, R.string.form_detailing_notes)),
                placeholder = optional,
                singleLine = false,
            )
        }
        GarageFieldRow(isLast = true) {
            AttachmentField(
                photo = receipt,
                onPick = onPickReceipt,
                onRemove = { onEvent(Intent.SetReceipt(null)) },
                label = stringResource(if (hasUnloadedReceipt) CoreR.string.attachment_saved else CoreR.string.attachment_receipt),
            )
        }
    }
}

/** One tap for the usual detailing jobs. They fill the first item. */
@Composable
private fun QuickPicks(selected: String, onEvent: (Intent) -> Unit) {
    FlowRow(
        Modifier.padding(bottom = GarageDesignTheme.spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(GarageDesignTheme.spacing.xs),
    ) {
        listOf(
            R.string.preset_car_wash, R.string.preset_full, R.string.preset_polish,
            R.string.preset_wax, R.string.preset_engine_bay,
        ).forEach { res ->
            val preset = stringResource(res)
            GarageChip(
                text = preset,
                selected = selected.equals(preset, ignoreCase = true),
                onClick = { onEvent(Intent.Preset(preset)) },
                style = GarageChipStyle.Tinted(RecordType.DETAILING.accent),
                size = GarageChipSize.LARGE,
            )
        }
    }
}

/** One item, joined in one box: service, parts and labor (one cost for detailing), notes. */
@Composable
private fun ItemEditor(
    index: Int,
    item: ItemForm,
    type: RecordType,
    services: List<String>,
    isOnlyItem: Boolean,
    fields: FieldMarks<FormField>,
    onEvent: (Intent) -> Unit,
    modifier: Modifier = Modifier,
) {
    fun update(field: String, value: String) = onEvent(Intent.UpdateItem(index, field, value))
    val currency = LocalCurrency.current
    val hasLabor = type.tracksLabor
    val chooseService = stringResource(if (type == RecordType.UPGRADE) R.string.form_choose_upgrade else R.string.form_choose_service)
    val serviceField = FormField.Service(item.id)
    val costField = FormField.Cost(item.id)
    val laborField = FormField.Labor(item.id)
    val serviceMessage = chooseService.takeIf { fields.isMarked(serviceField) }
    val costMessage = stringResource(if (hasLabor) R.string.form_missing_parts else R.string.form_missing_cost).takeIf { fields.isMarked(costField) }
    val laborMessage = stringResource(R.string.form_invalid_labor).takeIf { fields.isMarked(laborField) }
    val amountKeyboard = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next)

    Column(modifier) {
        AnimatedVisibility(
            visible = !isOnlyItem,
            enter = expandVertically(GarageMotion.standard()) + fadeIn(GarageMotion.standard()),
            exit = shrinkVertically(GarageMotion.standard()) + fadeOut(GarageMotion.quick()),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GarageSectionHeader(stringResource(R.string.form_item, index + 1), Modifier.weight(1f), style = GarageSectionHeaderStyle.LABEL)
                GarageIconButton(
                    GarageIcons.Delete, stringResource(R.string.form_remove_item, index + 1),
                    onClick = { onEvent(Intent.RemoveItem(index)) },
                    style = GarageIconButtonStyle.GHOST,
                )
            }
        }
        GarageFieldGroup {
            GarageFieldRow(Modifier.placeOf(fields, serviceField), isFirst = true, message = serviceMessage) {
                GarageSearchPickerField(
                    value = item.service,
                    onValueChange = { update("service", it) },
                    label = stringResource(if (type == RecordType.UPGRADE) R.string.form_upgrade else R.string.form_service),
                    options = services,
                    placeholder = stringResource(R.string.form_not_chosen),
                    sheetTitle = chooseService,
                    searchOnOpen = false,
                    isError = serviceMessage != null,
                    supportingText = serviceMessage,
                    modifier = Modifier.marks(fields, serviceField),
                )
            }
            GarageFieldRow(
                modifier = Modifier.placeOf(fields, costField).placeOf(fields, laborField),
                message = joinMessages(costMessage, laborMessage),
                showEnd = hasLabor,
                start = {
                    GarageTextField(
                        value = item.cost,
                        onValueChange = { update("cost", it) },
                        label = stringResource(if (hasLabor) R.string.form_parts else R.string.form_cost),
                        placeholder = "0",
                        trailing = { Text(currency) },
                        keyboardOptions = amountKeyboard,
                        isError = costMessage != null,
                        supportingText = costMessage,
                        modifier = Modifier.marks(fields, costField),
                    )
                },
                end = {
                    GarageTextField(
                        value = item.laborCost,
                        onValueChange = { update("labor", it) },
                        label = stringResource(R.string.form_labor),
                        placeholder = "0",
                        trailing = { Text(currency) },
                        keyboardOptions = amountKeyboard,
                        isError = laborMessage != null,
                        supportingText = laborMessage,
                        modifier = Modifier.marks(fields, laborField),
                    )
                },
            )
            GarageFieldRow(isLast = true) {
                GarageTextField(
                    value = item.notes,
                    onValueChange = { update("notes", it) },
                    label = stringResource(R.string.form_item_notes),
                    placeholder = stringResource(R.string.form_optional),
                    singleLine = false,
                )
            }
        }
    }
}

/** The messages of two fields in one row, one per line; null when neither has one. */
private fun joinMessages(first: String?, second: String?): String? =
    listOfNotNull(first, second).takeIf { it.isNotEmpty() }?.joinToString("\n")

private val PREVIEW_ITEM = ItemForm(id = 1, service = "Engine oil replacement", cost = "30", laborCost = "5")

@Composable
private fun FormPreviewContent(
    type: RecordType = RecordType.MAINTENANCE,
    isEditing: Boolean = false,
    workshop: String = "Bavaria",
    notes: String = "",
    receipt: String? = null,
    hasUnloadedReceipt: Boolean = false,
    items: List<ItemForm> = listOf(PREVIEW_ITEM),
    showMissing: Boolean = false,
    isSaving: Boolean = false,
    isLoading: Boolean = false,
    loadFailed: Boolean = false,
    isAskingToDiscard: Boolean = false,
) {
    MaintenanceFormContent(
        isEditing = isEditing,
        type = type,
        date = "2026-10-16",
        mileage = "98000",
        workshop = workshop,
        notes = notes,
        receipt = receipt,
        hasUnloadedReceipt = hasUnloadedReceipt,
        items = items,
        services = emptyList(),
        totalCost = items.sumOf { it.total(type) },
        missing = missingFields(type, "2026-10-16", "98000", items),
        showMissing = showMissing,
        isSaving = isSaving,
        isLoading = isLoading,
        loadFailed = loadFailed,
        isAskingToDiscard = isAskingToDiscard,
        onEvent = {},
    )
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun MaintenanceFormNewPreview() = FormPreviewContent()

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun MaintenanceFormMissingPreview() = FormPreviewContent(items = listOf(ItemForm(id = 1)), showMissing = true)

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun MaintenanceFormEditPreview() = FormPreviewContent(
    type = RecordType.UPGRADE,
    isEditing = true,
    notes = "Golden Tiger installed exhaust tips\nBavaria installed downpipe",
    receipt = "content://receipt",
    items = listOf(ItemForm(id = 1, service = "Diffuser", cost = "90"), ItemForm(id = 2, service = "Front lip", cost = "100", laborCost = "20")),
)

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun MaintenanceFormDetailingPreview() =
    FormPreviewContent(type = RecordType.DETAILING, workshop = "Shine Car Wash", items = listOf(ItemForm(id = 1, service = "Car wash", cost = "5")))

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun MaintenanceFormSavingPreview() = FormPreviewContent(isSaving = true)

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun MaintenanceFormDiscardPreview() = FormPreviewContent(isAskingToDiscard = true)

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun MaintenanceFormLoadingPreview() = FormPreviewContent(isEditing = true, isLoading = true)

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun MaintenanceFormLoadFailedPreview() = FormPreviewContent(isEditing = true, loadFailed = true)

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun MaintenanceFormUnloadedReceiptPreview() = FormPreviewContent(isEditing = true, hasUnloadedReceipt = true)

@Preview(fontScale = 1.3f)
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun MaintenanceFormLongTextPreview() = FormPreviewContent(
    workshop = "Bavaria Motors service center, Bayader Wadi Al Seer",
    items = listOf(ItemForm(id = 1, service = "Full front and rear brake discs with ceramic pads", cost = "123456.75", laborCost = "1250.5")),
    showMissing = true,
)
