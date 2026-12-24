package com.almudier.mygarage.maintenance.presentation.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.almudier.mygarage.core.domain.maintenance.cost
import com.almudier.mygarage.core.domain.vehicle.MaintenanceItem
import com.almudier.mygarage.core.domain.vehicle.MaintenanceRecord
import com.almudier.mygarage.core.domain.vehicle.RecordType
import com.almudier.mygarage.core.presentation.R as CoreR
import com.almudier.mygarage.core.presentation.components.buttons.GarageIconButton
import com.almudier.mygarage.core.presentation.components.buttons.GarageIconButtonStyle
import com.almudier.mygarage.core.presentation.components.display.GarageSectionHeader
import com.almudier.mygarage.core.presentation.components.display.LateSpinner
import com.almudier.mygarage.core.presentation.components.icons.GarageIcons
import com.almudier.mygarage.core.presentation.components.layout.GarageCard
import com.almudier.mygarage.core.presentation.components.layout.GarageScaffold
import com.almudier.mygarage.core.presentation.components.layout.GarageTone
import com.almudier.mygarage.core.presentation.components.navigation.GarageTopBar
import com.almudier.mygarage.core.presentation.components.navigation.GarageTopBarTitle
import com.almudier.mygarage.core.presentation.components.overlay.BackUntilWindowHasFocus
import com.almudier.mygarage.core.presentation.components.overlay.GarageDialog
import com.almudier.mygarage.core.presentation.components.overlay.GarageDialogButton
import com.almudier.mygarage.core.presentation.motion.garageCardText
import com.almudier.mygarage.core.presentation.motion.garageSharedBounds
import com.almudier.mygarage.core.presentation.motion.garageSharedCard
import com.almudier.mygarage.core.presentation.motion.garageSharedElement
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.shared.Amount
import com.almudier.mygarage.core.presentation.shared.AmountSize
import com.almudier.mygarage.core.presentation.shared.LoadFailed
import com.almudier.mygarage.core.presentation.shared.LocalCurrency
import com.almudier.mygarage.core.presentation.shared.ReceiptPreview
import com.almudier.mygarage.core.presentation.shared.RecordPart
import com.almudier.mygarage.core.presentation.shared.accent
import com.almudier.mygarage.core.presentation.shared.formatMoney
import com.almudier.mygarage.core.presentation.shared.icon
import com.almudier.mygarage.core.presentation.shared.label
import com.almudier.mygarage.core.presentation.shared.pick
import com.almudier.mygarage.core.presentation.shared.placeInList
import com.almudier.mygarage.core.presentation.shared.sharedKey
import com.almudier.mygarage.core.presentation.text.formatDate
import com.almudier.mygarage.core.presentation.text.formatNumber
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme
import com.almudier.mygarage.maintenance.R
import com.almudier.mygarage.maintenance.api.MaintenanceDetailRoute
import com.almudier.mygarage.maintenance.presentation.detail.MaintenanceDetailContract.Intent

private val SectionHeight = 44.dp
private val ReceiptHeight = 180.dp

@Composable
fun MaintenanceDetailScreen(route: MaintenanceDetailRoute, viewModel: MaintenanceDetailViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(route.vehicleId, route.recordId) { viewModel.onEvent(Intent.Load(route.vehicleId, route.recordId)) }
    MaintenanceDetailContent(
        record = state.record.takeIf { state.hasRecord },
        receipt = state.receipt,
        isLoading = state.isLoading,
        loadFailed = state.loadFailed,
        showDelete = state.showDelete,
        showReceipt = state.showReceipt,
        isDeleting = state.isDeleting,
        onEvent = viewModel::onEvent,
    )
}

/** @param record null while it loads, and when it can't be read. */
@Composable
fun MaintenanceDetailContent(
    record: MaintenanceRecord?,
    receipt: String?,
    isLoading: Boolean,
    loadFailed: Boolean,
    showDelete: Boolean,
    showReceipt: Boolean,
    isDeleting: Boolean,
    onEvent: (Intent) -> Unit,
) {
    GarageScaffold(
        topBar = {
            GarageTopBar(
                navigationIcon = { GarageIconButton(GarageIcons.ArrowBack, stringResource(CoreR.string.common_back), onClick = { onEvent(Intent.Back) }) },
                title = { if (record != null) GarageTopBarTitle(stringResource(record.type.label)) },
                actions = {
                    if (record != null) {
                        GarageIconButton(GarageIcons.Edit, stringResource(CoreR.string.common_edit), onClick = { onEvent(Intent.Edit) }, enabled = !isDeleting)
                        GarageIconButton(
                            GarageIcons.Delete, stringResource(R.string.detail_delete),
                            onClick = { onEvent(Intent.AskDelete) },
                            style = GarageIconButtonStyle.Danger,
                            enabled = !isDeleting,
                        )
                    }
                },
            )
        },
    ) { barPadding ->
        if (record != null) {
            RecordPage(record, receipt, isDeleting, barPadding, onOpenReceipt = { onEvent(Intent.ShowReceipt(true)) })
        } else if (isLoading) {
            LateSpinner()
        } else if (loadFailed) {
            LoadFailed(
                stringResource(R.string.record_load_failed_title),
                stringResource(R.string.detail_load_failed_text),
                onRetry = { onEvent(Intent.Retry) },
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(top = barPadding.calculateTopPadding() + GarageDesignTheme.spacing.xl),
            )
        }
    }

    if (showDelete && record != null) DeleteDialog(record, onEvent)

    if (showReceipt && receipt != null) {
        val close = { onEvent(Intent.ShowReceipt(false)) }
        BackUntilWindowHasFocus(close)
        Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(
                Modifier.fillMaxSize().clickable(onClickLabel = stringResource(CoreR.string.common_close), onClick = close),
                contentAlignment = Alignment.Center,
            ) {
                ReceiptPreview(receipt, Modifier.fillMaxWidth().padding(GarageDesignTheme.spacing.nr), contentScale = ContentScale.Fit)
            }
        }
    }
}

@Composable
private fun RecordPage(
    record: MaintenanceRecord,
    receipt: String?,
    isDeleting: Boolean,
    barPadding: PaddingValues,
    onOpenReceipt: () -> Unit,
) {
    val spacing = GarageDesignTheme.spacing
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = barPadding.calculateTopPadding() + spacing.xs)
            .padding(horizontal = spacing.nr)
            .navigationBarsPadding()
            .padding(bottom = spacing.lr),
    ) {
        TotalCard(record, isDeleting)
        Facts(record, Modifier.padding(top = 10.dp))
        if (record.hasReceipt) {
            SectionTitle(stringResource(R.string.detail_receipt))
            val image = Modifier.fillMaxWidth().height(ReceiptHeight).clip(RoundedCornerShape(GarageDesignTheme.radius.md))
            if (receipt != null) {
                ReceiptPreview(receipt, image.clickable(role = Role.Button, onClickLabel = stringResource(R.string.detail_open_receipt), onClick = onOpenReceipt))
            } else {
                Box(image.background(GarageDesignTheme.colors.surface))
            }
        }
        SectionTitle(
            stringResource(R.string.detail_items),
            trailing = pluralStringResource(R.plurals.detail_items_count, record.items.size, record.items.size),
        )
        GarageCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = spacing.nr)) {
            record.items.forEachIndexed { index, item ->
                if (index > 0) Line()
                ItemRow(item, record.type)
            }
        }
    }
}

/** The total and the date on the colour of the record's type. The record's row grows into it. */
@Composable
private fun TotalCard(record: MaintenanceRecord, isDeleting: Boolean) {
    val accent = record.type.accent
    val key = sharedKey(record.id, RecordPart.Container)
    Row(
        Modifier
            .fillMaxWidth()
            .garageSharedCard(
                key,
                place = record.placeInList.takeUnless { isDeleting },
                color = accent.container,
                shape = RoundedCornerShape(GarageDesignTheme.radius.lg),
            )
            .padding(GarageDesignTheme.spacing.nr)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            record.type.icon,
            contentDescription = null,
            tint = accent.content,
            modifier = Modifier.garageSharedElement(sharedKey(record.id, RecordPart.Icon)).size(32.dp),
        )
        Column(Modifier.weight(1f)) {
            Amount(record.cost, Modifier.garageSharedBounds(sharedKey(record.id, RecordPart.Amount)), size = AmountSize.Heading)
            Text(formatDate(record.date), Modifier.garageCardText(key), style = GarageDesignTheme.typography.label.copy(color = accent.content))
        }
    }
}

/** Where, at what mileage, and the notes. Only what was filled in, and no card when nothing was. */
@Composable
private fun Facts(record: MaintenanceRecord, modifier: Modifier = Modifier) {
    val facts = buildList {
        if (record.workshop.isNotBlank()) {
            add(stringResource(record.type.pick(R.string.form_workshop, R.string.form_installed_by, R.string.detail_done_by)) to record.workshop)
        }
        if (record.type.tracksMileage && record.mileage > 0) {
            add(stringResource(R.string.form_mileage) to stringResource(R.string.detail_mileage, formatNumber(record.mileage)))
        }
    }
    if (facts.isEmpty() && record.notes.isBlank()) return
    val typography = GarageDesignTheme.typography
    val dim = typography.body.copy(color = GarageDesignTheme.colors.dim)
    GarageCard(modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 14.dp)) {
        facts.forEachIndexed { index, (label, value) ->
            if (index > 0) Line()
            Row(
                Modifier.fillMaxWidth().heightIn(min = 50.dp).padding(vertical = GarageDesignTheme.spacing.xs).semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.spacedBy(GarageDesignTheme.spacing.nr),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(label, style = dim)
                Text(value, style = typography.label, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
            }
        }
        if (record.notes.isNotBlank()) {
            if (facts.isNotEmpty()) Line()
            Column(Modifier.padding(top = 11.dp, bottom = 13.dp)) {
                Text(stringResource(R.string.detail_notes), style = dim)
                Text(record.notes, style = typography.label, modifier = Modifier.padding(top = 2.dp))
            }
        }
    }
}

/** An item's name and total, what of it was parts and labor, and its notes. */
@Composable
private fun ItemRow(item: MaintenanceItem, type: RecordType) {
    val typography = GarageDesignTheme.typography
    val currency = LocalCurrency.current
    Column(Modifier.fillMaxWidth().padding(vertical = 13.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(GarageDesignTheme.spacing.sm)) {
            Text(item.service, style = typography.h3, modifier = Modifier.weight(1f))
            Text(formatMoney(item.cost + item.laborCost, currency), style = typography.h3)
        }
        if (type.tracksLabor) {
            FlowRow(Modifier.padding(top = GarageDesignTheme.spacing.xxs), horizontalArrangement = Arrangement.spacedBy(GarageDesignTheme.spacing.lr)) {
                CostPart(stringResource(R.string.form_parts), item.cost)
                CostPart(stringResource(R.string.form_labor), item.laborCost)
            }
        }
        if (item.notes.isNotBlank()) {
            Text(item.notes, style = typography.body.copy(fontSize = 15.sp), modifier = Modifier.padding(top = GarageDesignTheme.spacing.xxs))
        }
    }
}

@Composable
private fun CostPart(label: String, amount: Double) {
    val colors = GarageDesignTheme.colors
    Text(
        buildAnnotatedString {
            append("$label ")
            withStyle(SpanStyle(color = colors.text)) { append(formatMoney(amount, LocalCurrency.current)) }
        },
        style = GarageDesignTheme.typography.body.copy(fontSize = 15.sp, color = colors.dim),
    )
}

@Composable
private fun SectionTitle(title: String, trailing: String? = null) {
    Box(Modifier.heightIn(min = SectionHeight), contentAlignment = Alignment.CenterStart) {
        GarageSectionHeader(title, trailing = trailing?.let { { Text(it) } })
    }
}

@Composable
private fun Line() = Box(Modifier.fillMaxWidth().height(GarageDesignTheme.stroke.thin).background(GarageDesignTheme.colors.line))

@Composable
private fun DeleteDialog(record: MaintenanceRecord, onEvent: (Intent) -> Unit) {
    val type = record.type
    val items = pluralStringResource(R.plurals.detail_items_count, record.items.size, record.items.size)
    GarageDialog(
        onDismissRequest = { onEvent(Intent.CancelDelete) },
        icon = GarageIcons.Delete,
        title = { Text(stringResource(type.pick(R.string.detail_delete_title_maintenance, R.string.detail_delete_title_upgrade, R.string.detail_delete_title_detailing))) },
        text = {
            Text(
                stringResource(
                    type.pick(R.string.detail_delete_text_maintenance, R.string.detail_delete_text_upgrade, R.string.detail_delete_text_detailing),
                    items,
                    formatMoney(record.cost, LocalCurrency.current),
                ),
            )
        },
        dismissButton = { GarageDialogButton(stringResource(CoreR.string.common_cancel), onClick = { onEvent(Intent.CancelDelete) }) },
        confirmButton = {
            GarageDialogButton(
                stringResource(type.pick(R.string.detail_delete_confirm_maintenance, R.string.detail_delete_confirm_upgrade, R.string.detail_delete_confirm_detailing)),
                onClick = { onEvent(Intent.ConfirmDelete) },
                tone = GarageTone.Danger,
                emphasized = true,
            )
        },
    )
}

private val previewUpgrade = MaintenanceRecord(
    "1", "v", "2026-09-22", 0, "Rev7, Golden Tiger, Bavaria", 1115.0,
    notes = "Golden Tiger installed exhaust tips\nBavaria installed downpipe",
    items = listOf(
        "Diffuser" to 90.0, "Front lip" to 100.0, "Side skirts" to 75.0, "Spoiler" to 50.0, "Downpipe" to 290.0,
        "Tune" to 250.0, "Exhaust tips" to 220.0, "Mirror caps" to 25.0, "Grille" to 15.0,
    ).map { (name, cost) -> MaintenanceItem(name, cost) },
    type = RecordType.Upgrade,
)

@Composable
private fun DetailPreviewContent(
    record: MaintenanceRecord? = previewUpgrade,
    receipt: String? = null,
    showDelete: Boolean = false,
    isLoading: Boolean = false,
    loadFailed: Boolean = false,
    isDeleting: Boolean = false,
) {
    MaintenanceDetailContent(record, receipt, isLoading, loadFailed, showDelete, showReceipt = false, isDeleting = isDeleting, onEvent = {})
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun MaintenanceDetailPreview() = DetailPreviewContent()

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun MaintenanceDetailReceiptPreview() = DetailPreviewContent(
    record = MaintenanceRecord(
        "2", "v", "2026-10-16", 98000, "Bavaria", 35.0, hasReceipt = true,
        items = listOf(MaintenanceItem("Engine oil replacement", 30.0, 5.0, "5W-30, next one in a year")),
    ),
    receipt = "content://receipt",
)

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun MaintenanceDetailOnlyItemsPreview() = DetailPreviewContent(
    record = MaintenanceRecord("3", "v", "2026-10-12", 0, "", 5.0, items = listOf(MaintenanceItem("Car wash", 5.0)), type = RecordType.Detailing),
)

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun MaintenanceDetailDeletePreview() = DetailPreviewContent(showDelete = true)

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun MaintenanceDetailLoadingPreview() = DetailPreviewContent(record = null, isLoading = true)

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun MaintenanceDetailLoadFailedPreview() = DetailPreviewContent(record = null, loadFailed = true)

@Preview(fontScale = 1.3f)
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun MaintenanceDetailLongTextPreview() = DetailPreviewContent(
    record = MaintenanceRecord(
        "4", "v", "2026-10-16", 1234567, "Bavaria Motors service center, Bayader Wadi Al Seer", 124707.25,
        items = listOf(MaintenanceItem("Full front and rear brake discs with ceramic pads", 123456.75, 1250.5, "Original parts, two years of warranty")),
    ),
)
