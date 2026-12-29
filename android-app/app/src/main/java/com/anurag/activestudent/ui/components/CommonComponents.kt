package com.anurag.activestudent.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.anurag.activestudent.ui.theme.MetricLabelStyle
import com.anurag.activestudent.ui.theme.muted
import com.anurag.activestudent.ui.theme.success
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

const val UpToDateMessage = "All campus ledgers & feeds are up to date"

/** Mockup snackbar lifetime: 2.6s, no dismiss button. */
suspend fun SnackbarHostState.flash(message: String, millis: Long = 2600) {
    withTimeoutOrNull(millis) { showSnackbar(message, duration = SnackbarDuration.Indefinite) }
}

/**
 * Screen frame: 64dp left-aligned title/subtitle bar with one 44dp action icon, plus the 8dp inverse snackbar.
 * [actionIcon] defaults to an "up to date" snackbar when [onAction] is null.
 */
@Composable
fun AppScaffold(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    error: String? = null,
    success: String? = null,
    onClearMessages: () -> Unit = {},
    actionIcon: ImageVector? = null,
    actionLabel: String = "Status",
    onAction: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
    content: @Composable ColumnScope.() -> Unit
) {
    val scope = rememberCoroutineScope()
    val message = error ?: success
    LaunchedEffect(message) {
        if (message != null) {
            snackbar.flash(message, if (error != null) 4000 else 2600)
            onClearMessages()
        }
    }
    val cs = MaterialTheme.colorScheme
    Scaffold(
        topBar = {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(cs.surface)
                    .statusBarsPadding()
                    .heightIn(min = 64.dp)
                    .padding(start = if (onBack != null) 8.dp else 20.dp, end = 20.dp, top = 10.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) HeaderIconButton(Icons.AutoMirrored.Filled.ArrowBack, "Back", onBack)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleLarge,
                        letterSpacing = (-0.2).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitle != null) {
                        Text(
                            subtitle,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                actions()
                if (actionIcon != null) {
                    HeaderIconButton(actionIcon, actionLabel) {
                        onAction?.invoke() ?: scope.launch { snackbar.flash(UpToDateMessage) }
                    }
                }
            }
        },
        snackbarHost = {
            SnackbarHost(snackbar) {
                Snackbar(shape = RoundedCornerShape(8.dp), modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text(it.visuals.message, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }
        },
        floatingActionButton = floatingActionButton,
        containerColor = cs.surface,
        contentWindowInsets = WindowInsets(0)
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding), content = content)
    }
}

/** 44dp round icon button in onSurfaceVariant (app bar, sheet close). */
@Composable
fun HeaderIconButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Viewport: 14/16/28 padding, 14dp gap. */
val ListPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 28.dp)
val ListSpacing = Arrangement.spacedBy(14.dp)

/** #121212 card, 1dp #2A2A2A border, 16dp radius, 16dp padding, 12dp gap. */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    gap: Dp = 12.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val inner: @Composable ColumnScope.() -> Unit = {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(gap), content = content)
    }
    val colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    val border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    val shape = MaterialTheme.shapes.medium
    if (onClick != null) {
        OutlinedCard(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = shape, colors = colors, border = border, content = inner)
    } else {
        OutlinedCard(modifier = modifier.fillMaxWidth(), shape = shape, colors = colors, border = border, content = inner)
    }
}

/** Bordered #141414 text box shared by the search pill and form inputs. */
@Composable
private fun BoxField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    shape: Shape,
    textSize: TextUnit,
    contentPadding: PaddingValues,
    minHeight: Dp,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    var focused by remember { mutableStateOf(false) }
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
        singleLine = singleLine,
        minLines = minLines,
        textStyle = TextStyle(fontSize = textSize, color = cs.onSurface),
        cursorBrush = SolidColor(cs.primary),
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        decorationBox = { inner ->
            Row(
                Modifier
                    .heightIn(min = minHeight)
                    .clip(shape)
                    .background(cs.surfaceContainerHigh)
                    .border(1.dp, if (focused) cs.primary else cs.outlineVariant, shape)
                    .padding(contentPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                leading?.invoke()
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(placeholder, fontSize = textSize, color = cs.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    inner()
                }
                trailing?.invoke()
            }
        }
    )
}

/** Label (12sp/500) above a 48dp, 12dp-radius input. */
@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    minLines: Int = 1,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FieldLabel(label)
        BoxField(
            value = value,
            onValueChange = onValueChange,
            placeholder = placeholder,
            shape = RoundedCornerShape(12.dp),
            textSize = 14.sp,
            contentPadding = PaddingValues(start = 14.dp, end = if (trailingIcon != null) 4.dp else 14.dp, top = if (singleLine) 0.dp else 12.dp, bottom = if (singleLine) 0.dp else 12.dp),
            minHeight = 48.dp,
            singleLine = singleLine,
            minLines = minLines,
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            trailing = trailingIcon
        )
    }
}

@Composable
fun FieldLabel(text: String) {
    Text(text, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** 56dp pill search bar. */
@Composable
fun SearchField(value: String, onValueChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier) {
    BoxField(
        value = value,
        onValueChange = onValueChange,
        placeholder = placeholder,
        shape = CircleShape,
        textSize = 15.sp,
        contentPadding = PaddingValues(start = 18.dp, end = 12.dp),
        minHeight = 56.dp,
        modifier = modifier,
        leading = { Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp)) }
    )
}

/** Top-of-screen explainer: icon tile + bold title + one-line description. */
@Composable
fun InfoBanner(icon: ImageVector, title: String, description: String) {
    AppCard {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            MonoIconBox(icon, size = 40.dp, radius = 12.dp, iconSize = 24.dp)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(description, style = MaterialTheme.typography.bodyMedium, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Bordered #1E1E1E tile holding a single icon (banner icon, avatars). */
@Composable
fun MonoIconBox(icon: ImageVector = Icons.Default.Person, size: Dp = 40.dp, radius: Dp = 12.dp, iconSize: Dp = 20.dp) {
    val shape = RoundedCornerShape(radius)
    Box(
        Modifier
            .size(size)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(iconSize))
    }
}

/** Status dot semantics shared by every list: red = due within a day, green = open / time left, blue = paid / done. */
enum class DotStatus { Urgent, Open, Done, Closed }

@Composable
fun DotStatus.color(): Color = with(MaterialTheme.colorScheme) {
    when (this@color) {
        DotStatus.Urgent -> error
        DotStatus.Open -> success
        DotStatus.Done -> primary
        DotStatus.Closed -> outline
    }
}

@Composable
fun StatusDot(status: DotStatus, modifier: Modifier = Modifier, size: Dp = 10.dp) {
    Box(modifier.size(size).clip(CircleShape).background(status.color()))
}

/** Legend explaining the three dot colours. */
@Composable
fun DotLegend(urgent: String = "1 day left", open: String = "Time left", done: String = "Paid") {
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(DotStatus.Urgent to urgent, DotStatus.Open to open, DotStatus.Done to done).forEach { (s, label) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusDot(s, size = 8.dp)
                Text(label, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

/** 26dp skill tag. */
@Composable
fun Tag(text: String) {
    val shape = RoundedCornerShape(13.dp)
    Box(
        Modifier
            .height(26.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

/** 24dp "TOKEN PK-42" pill. */
@Composable
fun PickupToken(text: String) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        Modifier
            .height(24.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.4.sp, maxLines = 1)
    }
}

/** Card header: content left, status dot right (top-aligned with 6dp offset, or centred). */
@Composable
fun CardTop(status: DotStatus?, centered: Boolean = false, gap: Dp = 12.dp, content: @Composable RowScope.() -> Unit) {
    val align = if (centered) Alignment.CenterVertically else Alignment.Top
    Row(Modifier.fillMaxWidth(), verticalAlignment = align, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.weight(1f), verticalAlignment = align, horizontalArrangement = Arrangement.spacedBy(gap), content = content)
        if (status != null) StatusDot(status, if (centered) Modifier else Modifier.padding(top = 6.dp))
    }
}

@Composable
fun CardTitleRow(title: String, status: DotStatus?, leading: (@Composable () -> Unit)? = null) {
    CardTop(status) {
        leading?.invoke()
        Text(title, style = MaterialTheme.typography.titleMedium)
    }
}

/** Meta text left, action right, bottom-aligned. */
@Composable
fun CardBottom(left: @Composable ColumnScope.() -> Unit, right: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp), content = left)
        right()
    }
}

@Composable
fun MetaText(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.muted, modifier = modifier)
}

enum class BtnSize { Normal, Full, Compact }

/** Flat #0A84FF pill. [completed] = tonal blue with blue outline ("Enrolled ✓"). */
@Composable
fun BlueButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: BtnSize = BtnSize.Normal,
    completed: Boolean = false,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    val cs = MaterialTheme.colorScheme
    val height = when (size) { BtnSize.Normal -> 40.dp; BtnSize.Full -> 44.dp; BtnSize.Compact -> 36.dp }
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
        Button(
            onClick = onClick,
            modifier = modifier.height(height).then(if (size == BtnSize.Full) Modifier.fillMaxWidth() else Modifier),
            enabled = enabled,
            shape = CircleShape,
            colors = if (completed) {
                ButtonDefaults.buttonColors(containerColor = cs.primaryContainer, contentColor = cs.onPrimaryContainer)
            } else {
                ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary)
            },
            border = if (completed) BorderStroke(1.dp, cs.primary) else null,
            contentPadding = PaddingValues(horizontal = if (size == BtnSize.Compact) 16.dp else 18.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text,
                fontSize = if (size == BtnSize.Compact) 13.sp else 14.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.1.sp,
                maxLines = 1
            )
        }
    }
}

/** 48x28 switch. Pass null [onCheckedChange] when the parent row is toggleable. */
@Composable
fun AppSwitch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?) {
    val cs = MaterialTheme.colorScheme
    val x by animateDpAsState(if (checked) 20.dp else 0.dp, label = "thumb")
    Box(
        Modifier
            .size(48.dp, 28.dp)
            .clip(CircleShape)
            .background(if (checked) cs.primary else cs.surfaceContainerHighest)
            .border(1.dp, if (checked) cs.primary else cs.outline, CircleShape)
            .then(if (onCheckedChange != null) Modifier.toggleable(checked, role = Role.Switch, onValueChange = onCheckedChange) else Modifier)
            .padding(4.dp)
    ) {
        Box(Modifier.offset(x = x).size(20.dp).clip(CircleShape).background(if (checked) cs.onPrimary else cs.onSurfaceVariant))
    }
}

/** Label + value header over an 8dp bar; [leading] = winner (blue fill, bold label). */
@Composable
fun TallyRow(label: String, value: String, fraction: Float, leading: Boolean) {
    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                label,
                fontSize = 12.sp,
                fontWeight = if (leading) FontWeight.SemiBold else FontWeight.Medium,
                color = if (leading) cs.onSurface else cs.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Text(value, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = cs.onSurfaceVariant)
        }
        val shape = RoundedCornerShape(4.dp)
        Box(Modifier.fillMaxWidth().height(8.dp).clip(shape).background(cs.surfaceContainerHighest)) {
            Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).fillMaxHeight().clip(shape).background(if (leading) cs.primary else cs.outline))
        }
    }
}

/** Modal sheet: 28dp top radius, 32x4 handle, header row + close button, 20dp side padding. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSheet(
    onDismiss: () -> Unit,
    header: @Composable RowScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val cs = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = cs.surfaceContainer,
        contentColor = cs.onSurface,
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = 0.72f),
        dragHandle = {
            Box(Modifier.padding(top = 14.dp, bottom = 14.dp).size(32.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(cs.outline))
        }
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 28.dp)) {
            Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), content = header)
                HeaderIconButton(Icons.Default.Close, "Close", onDismiss)
            }
            content()
        }
    }
}

/** 48dp tabs, 13sp, 3dp rounded-top indicator, hairline divider. */
@Composable
fun AppTabs(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    PrimaryTabRow(
        selectedTabIndex = selected,
        containerColor = MaterialTheme.colorScheme.surface,
        divider = { HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant) }
    ) {
        labels.forEachIndexed { i, label ->
            Tab(
                selected = selected == i,
                onClick = { onSelect(i) },
                modifier = Modifier.height(48.dp),
                text = {
                    Text(
                        label,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        fontWeight = if (selected == i) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                selectedContentColor = MaterialTheme.colorScheme.onSurface,
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** 36dp filter chip: #1E1E1E with hairline border, or solid blue when selected. */
@Composable
fun AppChip(text: String, selected: Boolean, onClick: () -> Unit, leading: (@Composable () -> Unit)? = null) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier
            .height(36.dp)
            .clip(CircleShape)
            .background(if (selected) cs.primary else cs.surfaceContainerHighest)
            .border(1.dp, if (selected) cs.primary else cs.outlineVariant, CircleShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        leading?.invoke()
        Text(
            text,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) cs.onPrimary else cs.onSurface,
            maxLines = 1
        )
    }
}

/** Single-select horizontal chip row (8dp gap, scrolls inside the parent padding). */
@Composable
fun ChoiceChips(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: (String) -> String = { it }
) {
    Row(modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option -> AppChip(label(option), option == selected, { onSelect(option) }) }
    }
}

/** Small tonal status label. */
@Composable
fun StatusPill(text: String, color: Color = MaterialTheme.colorScheme.primary) {
    Surface(color = color.copy(alpha = 0.12f), contentColor = color, shape = CircleShape) {
        Text(
            text,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

/** Inline message card; used where a snackbar would be too easy to miss (auth forms, scan results). */
@Composable
fun MessageBanner(
    message: String?,
    modifier: Modifier = Modifier,
    isError: Boolean = true,
    onDismiss: (() -> Unit)? = null
) {
    if (message.isNullOrBlank()) return
    val cs = MaterialTheme.colorScheme
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isError) cs.errorContainer else cs.secondaryContainer,
            contentColor = if (isError) cs.onErrorContainer else cs.onSecondaryContainer
        )
    ) {
        Row(Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (isError) Icons.Default.ErrorOutline else Icons.Default.Info, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(vertical = 8.dp))
            if (onDismiss != null) {
                IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Dismiss") }
            }
        }
    }
}

@Composable
fun LoadingBox(message: String = "Loading…") {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator()
        Spacer(Modifier.height(16.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    body: String? = null,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    AppCard(modifier) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(36.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            if (body != null) {
                Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
            action?.invoke()
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = false
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            Button(
                onClick = { onDismiss(); onConfirm() },
                colors = if (destructive) ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ) else ButtonDefaults.buttonColors()
            ) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

/** Label over a big value; for KPI rows. */
@Composable
fun Metric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    align: Alignment.Horizontal = Alignment.Start
) {
    Column(modifier, horizontalAlignment = align, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label.uppercase(), style = MetricLabelStyle, color = MaterialTheme.colorScheme.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, style = MaterialTheme.typography.titleMedium, color = color)
    }
}

/** Donut chart + legend from (label, count) slices. */
@Composable
fun DonutChart(slices: List<Pair<String, Int>>, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val palette = listOf(
        cs.primary, cs.tertiary, cs.success, cs.error, cs.secondary,
        cs.primary.copy(alpha = 0.5f), cs.tertiary.copy(alpha = 0.5f), cs.secondary.copy(alpha = 0.5f)
    )
    val total = slices.sumOf { it.second }.coerceAtLeast(1).toFloat()
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(120.dp).padding(12.dp)) {
            var start = -90f
            slices.forEachIndexed { i, (_, count) ->
                val sweep = count / total * 360f
                drawArc(palette[i % palette.size], start, sweep, useCenter = false, style = Stroke(width = 24.dp.toPx()))
                start += sweep
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            slices.forEachIndexed { i, (label, count) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(palette[i % palette.size]))
                    Spacer(Modifier.width(8.dp))
                    Text("$label ($count)", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
fun AvatarOrImage(
    url: String,
    name: String,
    modifier: Modifier = Modifier,
    isCircle: Boolean = false
) {
    val shape = if (isCircle) CircleShape else RoundedCornerShape(12.dp)
    val initials = remember(name) {
        name.trim().split(" ").filter { it.isNotBlank() }.take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }.ifBlank { "A" }
    }
    val fallback: @Composable () -> Unit = {
        Box(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(initials, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
    Box(modifier.clip(shape), contentAlignment = Alignment.Center) {
        if (url.startsWith("http://") || url.startsWith("https://")) {
            SubcomposeAsyncImage(
                model = url,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = { fallback() },
                error = { fallback() },
                onError = { android.util.Log.w("Avatar", "Couldn't load $url", it.result.throwable) }
            )
        } else {
            fallback()
        }
    }
}

/** QR stays black-on-white in both themes so scanners can read it. */
@Composable
fun QrCodeImage(content: String, modifier: Modifier = Modifier, size: Dp = 180.dp) {
    val bitmap = remember(content) { generateQrBitmap(content, 512) }
    Surface(modifier = modifier.size(size), color = Color.White, shape = RoundedCornerShape(12.dp)) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "QR code for $content",
                modifier = Modifier.fillMaxSize().padding(10.dp)
            )
        } else {
            Box(contentAlignment = Alignment.Center) { Text(content, color = Color.Black) }
        }
    }
}

private fun generateQrBitmap(content: String, sizePx: Int): Bitmap? {
    if (content.isBlank()) return null
    return try {
        val matrix = MultiFormatWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx)
        val pixels = IntArray(sizePx * sizePx) { i ->
            if (matrix[i % sizePx, i / sizePx]) android.graphics.Color.BLACK else android.graphics.Color.WHITE
        }
        Bitmap.createBitmap(pixels, sizePx, sizePx, Bitmap.Config.ARGB_8888)
    } catch (_: Exception) {
        null
    }
}
