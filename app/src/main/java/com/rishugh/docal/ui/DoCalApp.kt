package com.rishugh.docal.ui

import android.os.SystemClock
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rishugh.docal.model.Goal
import com.rishugh.docal.model.RepeatFrequency
import com.rishugh.docal.model.RepeatRule
import com.rishugh.docal.model.Task
import com.rishugh.docal.viewmodel.TaskViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
// Constants, Cached Formatters & Palette (Zero Subcomposition Architecture)
// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
private val DRAWER_WIDTH       = 292.dp
private val HOUR_HEIGHT        = 64.dp
private val TIME_COL_WIDTH     = 44.dp
private val DAY_HEADER_HEIGHT  = 56.dp
private val RESIZE_HANDLE_ZONE = 18.dp
private const val HOLD_DURATION_MS = 300L
internal const val SECTION_UNORGANISED = "__unorganised__"

// Free-flowing horizontal timeline: render a wide strip of days and translate it
// continuously so the viewport can straddle two weeks (e.g. 5 days + 2 days).
private const val RENDER_DAYS = 28
private const val RENDER_EDGE_MARGIN_DAYS = 7
private const val INITIAL_BACK_DAYS = 7L

private val BgSurface     = Color(0xFFF8FAFC)
private val CardWhite     = Color(0xFFFFFFFF)
private val TextPrimary   = Color(0xFF0F172A)
private val TextSecondary = Color(0xFF64748B)
private val TextMuted     = Color(0xFF94A3B8)
private val BorderSubtle  = Color(0xFFE2E8F0)
private val GridLineColor = Color(0xFFEDF2F7)
private val BrandPrimary  = Color(0xFF4F46E5)
private val BrandLight    = Color(0xFFEEF2FF)
private val DangerRed     = Color(0xFFEF4444)

private val AppTextSelectionColors = TextSelectionColors(
    handleColor = Color(0xFF3B82F6),
    backgroundColor = Color(0xFF3B82F6).copy(alpha = 0.35f)
)

private val FMT_MONTH_YEAR: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy")
private val FMT_MMM: DateTimeFormatter        = DateTimeFormatter.ofPattern("MMM")
private val FMT_MMM_YEAR: DateTimeFormatter   = DateTimeFormatter.ofPattern("MMM yyyy")
private val FMT_TIME_AMPM: DateTimeFormatter  = DateTimeFormatter.ofPattern("h:mm a")
private val FMT_TIME_SHORT: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm")
private val FMT_DAY_DATE: DateTimeFormatter   = DateTimeFormatter.ofPattern("EEE, MMM d")

private val HOUR_LABELS = Array(24) { h ->
    when {
        h == 0  -> "12 AM"
        h < 12  -> "$h AM"
        h == 12 -> "12 PM"
        else    -> "${h - 12} PM"
    }
}

private val Shape6  = RoundedCornerShape(6.dp)
private val Shape8  = RoundedCornerShape(8.dp)
private val Shape10 = RoundedCornerShape(10.dp)
private val Shape12 = RoundedCornerShape(12.dp)
private val Shape18 = RoundedCornerShape(18.dp)
private val ShapeDrawer = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp)
private val ShapeSheet  = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)

private val HourLabelTextStyle = TextStyle(
    fontSize = 9.5.sp,
    fontWeight = FontWeight.Medium,
    color = TextMuted
)

private val DayNameStyleNormal = TextStyle(
    fontSize = 10.sp,
    lineHeight = 12.sp,
    fontWeight = FontWeight.SemiBold,
    color = TextSecondary,
    textAlign = TextAlign.Center,
    platformStyle = PlatformTextStyle(includeFontPadding = false)
)

private val DayNameStyleToday = DayNameStyleNormal.copy(
    fontWeight = FontWeight.Bold,
    color = BrandPrimary
)

private val DayNumStyleNormal = TextStyle(
    fontSize = 13.sp,
    lineHeight = 13.sp,
    fontWeight = FontWeight.SemiBold,
    color = TextPrimary,
    textAlign = TextAlign.Center,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.Both
    )
)

private val DayNumStyleToday = DayNumStyleNormal.copy(
    fontWeight = FontWeight.Bold,
    color = Color.White
)

private val GridDashEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f))

private val PALETTE = listOf(
    0xFF4F46E5L, // Indigo
    0xFF0EA5E9L, // Sky Blue
    0xFF10B981L, // Emerald
    0xFFF59E0BL, // Amber
    0xFFEF4444L, // Rose Red
    0xFF8B5CF6L, // Violet
    0xFFEC4899L, // Pink
    0xFF14B8A6L  // Teal
)

// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
// Drag State
// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
internal enum class DragMode { MOVE, RESIZE_TOP, RESIZE_BOTTOM }

@Immutable
private data class PositionedTask(
    val key: String,
    val task: Task,
    val originalIndex: Int,
    val displayDate: LocalDate,
    val occurrenceDate: LocalDate,
    val displayTime: LocalTime,
    val displayDur: Int,
    val dayOff: Int,
    val startMin: Int,
    val endMin: Int,
    val clusterStartMin: Int,
    val clusterEndMin: Int,
    val isMovingThis: Boolean,
    val isThisDragging: Boolean,
    val isContinuation: Boolean,
    val isFirstSegment: Boolean,
    val isFinalSegment: Boolean,
    val moveShiftMinutes: Int
)

@Immutable
private data class ChipClusterMeta(
    val clusterSize: Int,
    val indexInCluster: Int
)

@Immutable
internal data class DragState(
    val task: Task,
    val mode: DragMode,
    val windowPos: Offset,
    val startWindowPos: Offset,
    val grabOffsetY: Float = 0f,
    val snappedDate: LocalDate? = task.date,
    val snappedTime: LocalTime? = task.time,
    val snappedDuration: Int = task.durationMinutes,
    val originDate: LocalDate? = task.date,
    val originTime: LocalTime? = task.time,
    val originDuration: Int = task.durationMinutes,
    val moveShiftMinutes: Int = 0,
    val fromDrawer: Boolean = task.date == null,
    val isOverDrawer: Boolean = task.date == null,
    val targetSectionId: String? = null,
    /** Live insertion index inside [targetSectionId] (excludes the dragged task). */
    val targetIndex: Int? = null
)

@Immutable
private data class DrawerPreviewEntry(
    val task: Task? = null,
    val isGhost: Boolean = false,
    val isPlaceholder: Boolean = false
)

@Immutable
private data class RepeatMoveRequest(
    val taskId: String,
    val occurrenceDate: LocalDate,
    val newDate: LocalDate,
    val newTime: LocalTime
)

// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
// Root Composable (Zero Subcomposition, Single ScrollState, Instant Startup)
// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DoCalApp(viewModel: TaskViewModel = viewModel()) {
    val tasks          by viewModel.tasks.collectAsState()
    val goals          by viewModel.goals.collectAsState()
    val weekStart      by viewModel.currentWeekStart.collectAsState()
    val isDrawerOpen   by viewModel.isDrawerOpen.collectAsState()
    val selectedTaskId by viewModel.selectedTaskId.collectAsState()

    val haptic             = LocalHapticFeedback.current
    val density            = LocalDensity.current
    val focusManager       = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope              = rememberCoroutineScope()

    val dismissKeyboard: () -> Unit = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    LaunchedEffect(isDrawerOpen) {
        if (!isDrawerOpen) {
            dismissKeyboard()
        }
    }

    // Free-flowing horizontal timeline (continuous pixel offset over a lazily rebased day strip)
    val screenWidthDp = LocalConfiguration.current.screenWidthDp.dp
    val baseDayWidth = remember(screenWidthDp) {
        ((screenWidthDp - TIME_COL_WIDTH) / 7f).coerceAtLeast(36.dp)
    }
    val baseDayWidthPx = with(density) { baseDayWidth.toPx() }
    val viewportGridWidthPx = baseDayWidthPx * 7f

    val vertScroll = rememberScrollState(initial = with(density) { (HOUR_HEIGHT * 8).roundToPx() })
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var renderStart by remember { mutableStateOf(weekStart.minusDays(INITIAL_BACK_DAYS)) }
    var gridOffsetPx by remember { mutableFloatStateOf(INITIAL_BACK_DAYS.toFloat() * baseDayWidthPx) }
    var scrollStartFirstDate by remember { mutableStateOf<LocalDate?>(null) }
    var animTargetFirstDate by remember { mutableStateOf<LocalDate?>(null) }
    var scrollJob by remember { mutableStateOf<Job?>(null) }

    fun dayWidthPxAt(scale: Float = zoomScale): Float = baseDayWidthPx * scale

    fun firstVisibleDateFor(offsetPx: Float): LocalDate {
        val dayW = dayWidthPxAt().coerceAtLeast(1f)
        return renderStart.plusDays(floor(offsetPx / dayW + 0.001f).toLong())
    }

    fun applyGridOffset(newOffset: Float, scale: Float = zoomScale) {
        val dayW = dayWidthPxAt(scale)
        if (dayW <= 0f) return
        val firstVisible = floor(newOffset / dayW).toInt()
        val visibleDays = ceil(viewportGridWidthPx / dayW).toInt().coerceAtLeast(1)
        val minFirst = RENDER_EDGE_MARGIN_DAYS
        val maxFirst = (RENDER_DAYS - RENDER_EDGE_MARGIN_DAYS - visibleDays).coerceAtLeast(minFirst)
        val shift = when {
            firstVisible < minFirst -> firstVisible - minFirst
            firstVisible > maxFirst -> firstVisible - maxFirst
            else -> 0
        }
        if (shift != 0) {
            renderStart = renderStart.plusDays(shift.toLong())
            gridOffsetPx = newOffset - shift * dayW
        } else {
            gridOffsetPx = newOffset
        }
    }

    fun animateGridOffsetTo(target: Float, durationMs: Int = 300) {
        animTargetFirstDate = firstVisibleDateFor(target)
        scrollJob?.cancel()
        scrollJob = scope.launch {
            animate(
                initialValue = gridOffsetPx,
                targetValue = target,
                animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing)
            ) { value, _ ->
                gridOffsetPx = value
            }
            applyGridOffset(gridOffsetPx)
        }
    }

    fun animateScrollByDays(deltaDays: Float) {
        animateGridOffsetTo(gridOffsetPx + deltaDays * dayWidthPxAt())
    }

    // Fast flick: animate a full week in the swipe direction, aligned to Monday.
    // Consecutive flicks chain from the in-flight animation target so each flick
    // adds another full week even when triggered mid-animation.
    fun animateWeekJump(dir: Int) {
        val dayW = dayWidthPxAt().coerceAtLeast(1f)
        val baseDate = scrollStartFirstDate ?: firstVisibleDateFor(gridOffsetPx)
        val targetDate = baseDate.with(DayOfWeek.MONDAY).plusWeeks(dir.toLong())
        val targetOffset = ChronoUnit.DAYS.between(renderStart, targetDate).toFloat() * dayW
        animateGridOffsetTo(targetOffset, durationMs = 260)
    }

    // Free scrolling is allowed mid-gesture, but on release the timeline snaps to
    // the nearest whole day so the day columns stay aligned to the grid.
    fun snapGridOffsetToNearestDay() {
        val dayW = dayWidthPxAt()
        if (dayW <= 0f) return
        val snapped = (gridOffsetPx / dayW).roundToInt() * dayW
        if (abs(snapped - gridOffsetPx) < 0.5f) return
        animateGridOffsetTo(snapped, durationMs = 180)
    }

    fun jumpToDate(date: LocalDate) {
        scrollJob?.cancel()
        renderStart = date.minusDays(INITIAL_BACK_DAYS)
        gridOffsetPx = INITIAL_BACK_DAYS.toFloat() * dayWidthPxAt()
    }

    // Keep the top bar's month/week label in sync with the leftmost visible day.
    // Derived state ensures scrolling only invalidates this tiny value instead of
    // recomposing the entire calendar on every pixel of movement.
    val visibleMonday by remember(baseDayWidthPx) {
        derivedStateOf { firstVisibleDateFor(gridOffsetPx).with(DayOfWeek.MONDAY) }
    }
    LaunchedEffect(visibleMonday) {
        if (viewModel.currentWeekStart.value != visibleMonday) {
            viewModel.setWeekStart(visibleMonday)
        }
    }

    var drag             by remember { mutableStateOf<DragState?>(null) }
    var draggedGoal      by remember { mutableStateOf<Goal?>(null) }
    var goalDragWinPos   by remember { mutableStateOf<Offset?>(null) }
    var viewportBounds   by remember { mutableStateOf<Rect?>(null) }
    var rootCoords       by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val itemBoundsMap    = remember { mutableStateMapOf<String, Rect>() }
    val sectionBoundsMap = remember { mutableStateMapOf<String, Rect>() }

    var activeSheetTask by remember { mutableStateOf<Task?>(null) }
    var activeSheetGoal by remember { mutableStateOf<Goal?>(null) }
    var activeSheetOccurrenceDate by remember { mutableStateOf<LocalDate?>(null) }
    var selectedOccurrenceDate by remember { mutableStateOf<LocalDate?>(null) }
    var deleteDialogTask by remember { mutableStateOf<Task?>(null) }
    var deleteDialogDate by remember { mutableStateOf<LocalDate?>(null) }
    var repeatMoveRequest by remember { mutableStateOf<RepeatMoveRequest?>(null) }

    // ── Stable, Direct Snap Helper (Zoom & Free-Scroll Aware!) ─────────────
    fun snapToGrid(windowPos: Offset, grabOffsetY: Float): Pair<LocalDate?, LocalTime?> {
        val vp = viewportBounds ?: return null to null
        val gutterPx  = with(density) { TIME_COL_WIDTH.toPx() }
        val headerPx  = with(density) { DAY_HEADER_HEIGHT.toPx() }
        val hourPx    = with(density) { HOUR_HEIGHT.toPx() }

        val gridLeft   = vp.left + gutterPx
        val gridRight  = vp.right
        val gridTop    = vp.top + headerPx
        val gridBottom = vp.bottom

        if (windowPos.x < gridLeft - 48f || windowPos.x > gridRight + 48f ||
            windowPos.y < gridTop - 64f || windowPos.y > gridBottom + 64f
        ) {
            return null to null
        }

        val dayW = dayWidthPxAt().coerceAtLeast(1f)
        val relXInContent = (windowPos.x - gridLeft) + gridOffsetPx
        val dayIdx = floor(relXInContent / dayW).toInt().coerceIn(0, RENDER_DAYS - 1)

        val relYInScroll = (windowPos.y - gridTop) + vertScroll.value - grabOffsetY
        val maxScrollY = hourPx * 24f - 1f
        val clampedY = relYInScroll.coerceIn(0f, maxScrollY)

        val rawMinutes = (clampedY / hourPx * 60f).roundToInt()
        val snappedTotalMin = ((rawMinutes / 15f).roundToInt() * 15).coerceIn(0, 23 * 60 + 45)
        val h = snappedTotalMin / 60
        val m = snappedTotalMin % 60

        return renderStart.plusDays(dayIdx.toLong()) to LocalTime.of(h, m)
    }

    // Converts the snapped chip-top position back into the task's real start,
    // accounting for how far into a multi-day task the grabbed segment begins.
    fun resolveMoveStart(gridDate: LocalDate, gridTime: LocalTime, shiftMinutes: Int): Pair<LocalDate, LocalTime> {
        val dayOff = ChronoUnit.DAYS.between(renderStart, gridDate).toInt()
        val totalMin = dayOff * 24 * 60 + gridTime.hour * 60 + gridTime.minute - shiftMinutes
        val newDayOff = Math.floorDiv(totalMin, 24 * 60)
        val newMin = Math.floorMod(totalMin, 24 * 60)
        return renderStart.plusDays(newDayOff.toLong()) to LocalTime.of(newMin / 60, newMin % 60)
    }

    // ── Edge Auto-Scroll (vertical smooth, horizontal smooth day steps while dragging) ──
    val isDraggingMove = drag?.mode == DragMode.MOVE && drag?.isOverDrawer == false
    LaunchedEffect(isDraggingMove) {
        if (isDraggingMove) {
            var lastStepDir = 0
            var dayStepAccumMs = 0L

            while (true) {
                delay(24)
                val current = drag ?: break
                if (current.mode != DragMode.MOVE || current.isOverDrawer) break
                val vp = viewportBounds ?: continue

                val gutterPx = with(density) { TIME_COL_WIDTH.toPx() }
                val headerPx = with(density) { DAY_HEADER_HEIGHT.toPx() }
                val gridLeft = vp.left + gutterPx
                val gridRight = vp.right
                val gridTop = vp.top + headerPx
                val gridBottom = vp.bottom

                // 1. Vertical auto-scroll near top or bottom
                val vZonePx = with(density) { 54.dp.toPx() }
                val maxVSpeed = with(density) { 11.dp.toPx() }
                val wy = current.windowPos.y
                if (wy in gridTop..(gridTop + vZonePx) && vertScroll.value > 0) {
                    val ratio = 1f - ((wy - gridTop) / vZonePx).coerceIn(0f, 1f)
                    vertScroll.scrollBy(-maxVSpeed * ratio)
                } else if (wy in (gridBottom - vZonePx)..gridBottom && vertScroll.value < vertScroll.maxValue) {
                    val ratio = 1f - ((gridBottom - wy) / vZonePx).coerceIn(0f, 1f)
                    vertScroll.scrollBy(maxVSpeed * ratio)
                }

                // 2. Smooth, day-by-day horizontal stepping while a task is held.
                //    Each step is a short eased animation to the next whole day; the
                //    cadence slows down near the shallow edge and speeds up as the
                //    finger is pushed deeper.
                val hZonePx = with(density) { 44.dp.toPx() }
                val wx = current.windowPos.x
                val dir = when {
                    wx <= gridLeft + hZonePx -> -1
                    wx >= gridRight - hZonePx -> 1
                    else -> 0
                }

                if (dir != 0) {
                    val penetration = if (dir == -1) {
                        gridLeft + hZonePx - wx
                    } else {
                        wx - (gridRight - hZonePx)
                    }
                    val ratio = (penetration / hZonePx).coerceIn(0f, 1f)
                    val intervalMs = (380f - 220f * ratio).toLong().coerceIn(160L, 380L)

                    if (lastStepDir != dir) {
                        lastStepDir = dir
                        dayStepAccumMs = intervalMs // force an immediate first step
                    }
                    dayStepAccumMs += 24L

                    if (dayStepAccumMs >= intervalMs && scrollJob?.isActive != true) {
                        dayStepAccumMs = 0L
                        val dayW = dayWidthPxAt().coerceAtLeast(1f)
                        val currentDay = (gridOffsetPx / dayW).roundToInt()
                        val stepDurationMs = (intervalMs * 3 / 4).toInt().coerceIn(110, 190)
                        animateGridOffsetTo((currentDay + dir) * dayW, stepDurationMs)
                    }
                } else {
                    lastStepDir = 0
                    dayStepAccumMs = 0L
                }

                // Keep the dragged preview glued to the day under the finger while
                // the timeline is animating underneath it.
                val latest = drag ?: break
                val (nd, nt) = snapToGrid(latest.windowPos, latest.grabOffsetY)
                if (nd != null && nt != null) {
                    val (sd, st) = resolveMoveStart(nd, nt, latest.moveShiftMinutes)
                    if (sd != latest.snappedDate || st != latest.snappedTime) {
                        drag = latest.copy(snappedDate = sd, snappedTime = st)
                    }
                }
            }
        }
    }

    // ── Drag Callbacks ──────────────────────────────────────────────────────
    val onMoveStart: (Task, Offset, Float, Boolean, Int) -> Unit = { task, windowPos, grabOffsetY, fromDrawer, moveShiftMinutes ->
        dismissKeyboard()
        scrollJob?.cancel()
        if (!fromDrawer) {
            viewModel.selectTask(task.id)
            selectedOccurrenceDate = task.date
        }
        val (initDate, initTime) = if (!fromDrawer) {
            task.date to task.time
        } else {
            null to null
        }
        val initialSection = if (fromDrawer) (task.goalId ?: SECTION_UNORGANISED) else null
        val initialIndex = if (fromDrawer) {
            val sectionAll = tasks.filter { it.date == null && it.goalId == task.goalId }
            val idx = sectionAll.indexOfFirst { it.id == task.id }
            if (idx < 0) sectionAll.size else idx
        } else null
        drag = DragState(
            task = task,
            mode = DragMode.MOVE,
            windowPos = windowPos,
            startWindowPos = windowPos,
            grabOffsetY = grabOffsetY,
            snappedDate = initDate,
            snappedTime = initTime,
            snappedDuration = task.durationMinutes,
            originDate = task.date,
            originTime = task.time,
            originDuration = task.durationMinutes,
            moveShiftMinutes = moveShiftMinutes,
            fromDrawer = fromDrawer,
            isOverDrawer = fromDrawer && isDrawerOpen,
            targetSectionId = initialSection,
            targetIndex = initialIndex
        )
    }

    val onResizeStart: (Task, Offset, DragMode) -> Unit = { task, windowPos, mode ->
        dismissKeyboard()
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        viewModel.selectTask(task.id)
        selectedOccurrenceDate = task.date
        drag = DragState(
            task = task,
            mode = mode,
            windowPos = windowPos,
            startWindowPos = windowPos,
            grabOffsetY = 0f,
            snappedDate = task.date,
            snappedTime = task.time,
            snappedDuration = task.durationMinutes,
            originDate = task.date,
            originTime = task.time,
            originDuration = task.durationMinutes,
            fromDrawer = false,
            isOverDrawer = false
        )
    }

    val onDragDelta: (Offset) -> Unit = { delta ->
        drag?.let { d ->
            val newPos = d.windowPos + delta
            val hourPx = with(density) { HOUR_HEIGHT.toPx() }

            when (d.mode) {
                DragMode.MOVE -> {
                    val rootW    = rootCoords?.size?.width?.toFloat() ?: 0f
                    val drawerPx = with(density) { DRAWER_WIDTH.toPx() }
                    val localPos = try { rootCoords?.windowToLocal(newPos) ?: newPos } catch (_: Exception) { newPos }
                    val inDrawerArea = isDrawerOpen && localPos.x >= (rootW - drawerPx)

                    if (inDrawerArea) {
                        val validSections = buildList {
                            add(SECTION_UNORGANISED)
                            goals.forEach { add(it.id) }
                        }
                        var hoveredSection: String? = null
                        for (secId in validSections) {
                            val b = sectionBoundsMap[secId] ?: continue
                            if (newPos.y in b.top..b.bottom) {
                                hoveredSection = secId
                                break
                            }
                        }
                        if (hoveredSection == null) {
                            val maxGapPx = with(density) { 40.dp.toPx() }
                            var bestDist = Float.MAX_VALUE
                            for (secId in validSections) {
                                val b = sectionBoundsMap[secId] ?: continue
                                val dist = when {
                                    newPos.y < b.top -> b.top - newPos.y
                                    newPos.y > b.bottom -> newPos.y - b.bottom
                                    else -> 0f
                                }
                                if (dist <= maxGapPx && dist < bestDist) {
                                    bestDist = dist
                                    hoveredSection = secId
                                }
                            }
                        }
                        val nextTargetSection = hoveredSection ?: d.targetSectionId ?: (d.task.goalId ?: SECTION_UNORGANISED)
                        if (nextTargetSection != d.targetSectionId) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        // Live insertion index inside the hovered section (excluding the
                        // dragged task so it can be reordered against its own section).
                        val nextTargetGoalId = if (nextTargetSection == SECTION_UNORGANISED) null else nextTargetSection
                        val sectionItems = tasks.filter {
                            it.date == null && it.goalId == nextTargetGoalId && it.id != d.task.id
                        }
                        var insertIdx = sectionItems.size
                        for ((idx, item) in sectionItems.withIndex()) {
                            val b = itemBoundsMap[item.id] ?: continue
                            val midY = (b.top + b.bottom) * 0.5f
                            if (newPos.y < midY) {
                                insertIdx = idx
                                break
                            }
                        }
                        drag = d.copy(
                            windowPos = newPos,
                            snappedDate = null,
                            snappedTime = null,
                            isOverDrawer = true,
                            targetSectionId = nextTargetSection,
                            targetIndex = insertIdx
                        )
                    } else {
                        if (isDrawerOpen && d.fromDrawer && localPos.x < (rootW - drawerPx - 24f)) {
                            viewModel.closeDrawer()
                        }
                        val (gridDate, gridTime) = snapToGrid(newPos, d.grabOffsetY)
                        val resolved = if (gridDate != null && gridTime != null) {
                            resolveMoveStart(gridDate, gridTime, d.moveShiftMinutes)
                        } else null
                        val nextDate = resolved?.first ?: d.snappedDate ?: d.originDate
                        val nextTime = resolved?.second ?: d.snappedTime ?: d.originTime
                        if (nextDate != d.snappedDate || nextTime != d.snappedTime) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        drag = d.copy(
                            windowPos = newPos,
                            snappedDate = nextDate,
                            snappedTime = nextTime,
                            isOverDrawer = false,
                            targetSectionId = null,
                            targetIndex = null
                        )
                    }
                }

                DragMode.RESIZE_BOTTOM -> {
                    val totalDeltaY = newPos.y - d.startWindowPos.y
                    val deltaMin = (totalDeltaY / hourPx * 60f).roundToInt()
                    val rawDuration = d.originDuration + deltaMin
                    // Allow tasks to extend past midnight into the next day (up to a full 24h)
                    val maxDuration = 24 * 60
                    val snapped = ((rawDuration / 15f).roundToInt() * 15).coerceIn(15, maxDuration)
                    if (snapped != d.snappedDuration) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    drag = d.copy(windowPos = newPos, snappedDuration = snapped)
                }

                DragMode.RESIZE_TOP -> {
                    val origTime = d.originTime ?: LocalTime.of(9, 0)
                    val origStartMin = origTime.hour * 60 + origTime.minute
                    val origEndMin   = origStartMin + d.originDuration

                    val totalDeltaY = newPos.y - d.startWindowPos.y
                    val deltaMin = (totalDeltaY / hourPx * 60f).roundToInt()
                    val rawNewStart = origStartMin + deltaMin
                    val snappedStart = ((rawNewStart / 15f).roundToInt() * 15)
                        .coerceIn(0, (origEndMin - 15).coerceAtLeast(0))
                    val newDuration = (origEndMin - snappedStart).coerceAtLeast(15)
                    val newTime = LocalTime.of(snappedStart / 60, snappedStart % 60)

                    if (newDuration != d.snappedDuration || newTime != d.snappedTime) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    drag = d.copy(
                        windowPos = newPos,
                        snappedTime = newTime,
                        snappedDuration = newDuration
                    )
                }
            }
        }
    }

    val onDragEnd: () -> Unit = {
        drag?.let { d ->
            when (d.mode) {
                DragMode.MOVE -> {
                    val movedToNewSlot = !d.isOverDrawer &&
                        d.snappedDate != null && d.snappedTime != null &&
                        (d.snappedDate != d.originDate || d.snappedTime != d.originTime)
                    val baseTask = tasks.find { it.id == d.task.id }
                    val occurrenceDate = d.task.date

                    if (!d.fromDrawer && movedToNewSlot && baseTask != null &&
                        baseTask.repeat.isRepeating && baseTask.date != null && occurrenceDate != null
                    ) {
                        repeatMoveRequest = RepeatMoveRequest(
                            taskId = baseTask.id,
                            occurrenceDate = occurrenceDate,
                            newDate = d.snappedDate!!,
                            newTime = d.snappedTime!!
                        )
                    } else if (d.isOverDrawer) {
                        val targetSec = d.targetSectionId ?: (d.task.goalId ?: SECTION_UNORGANISED)
                        val targetGoalId = if (targetSec == SECTION_UNORGANISED) null else targetSec
                        val sectionTasks = tasks.filter { it.date == null && it.goalId == targetGoalId && it.id != d.task.id }
                        val insertIdx = d.targetIndex ?: run {
                            var idx = sectionTasks.size
                            for ((i, item) in sectionTasks.withIndex()) {
                                val b = itemBoundsMap[item.id] ?: continue
                                val midY = (b.top + b.bottom) * 0.5f
                                if (d.windowPos.y < midY) {
                                    idx = i
                                    break
                                }
                            }
                            idx
                        }
                        viewModel.assignTaskToGoal(d.task.id, targetGoalId, insertIdx)
                    } else if (d.snappedDate != null && d.snappedTime != null) {
                        viewModel.updateTaskTime(d.task.id, d.snappedDate, d.snappedTime)
                    } else if (!d.fromDrawer && d.originDate != null && d.originTime != null) {
                        viewModel.updateTaskTime(d.task.id, d.originDate, d.originTime)
                    }
                }
                DragMode.RESIZE_BOTTOM -> {
                    viewModel.updateTaskDuration(d.task.id, d.snappedDuration)
                }
                DragMode.RESIZE_TOP -> {
                    viewModel.updateTaskTimeAndDuration(
                        d.task.id,
                        d.snappedDate ?: d.originDate,
                        d.snappedTime ?: d.originTime,
                        d.snappedDuration
                    )
                }
            }
        }
        drag = null
        snapGridOffsetToNearestDay()
    }

    // ── Drawer animation (GPU-accelerated via graphicsLayer) ────────────────
    val drawerSlidePx = with(density) { (DRAWER_WIDTH + 20.dp).toPx() }
    val drawerProgress by animateFloatAsState(
        targetValue = if (isDrawerOpen) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "drawer"
    )
    val scrimAlpha = drawerProgress * 0.32f

    val unscheduledCount = remember(tasks) { tasks.count { it.date == null } }

    CompositionLocalProvider(LocalTextSelectionColors provides AppTextSelectionColors) {
        Box(
            Modifier
                .fillMaxSize()
                .background(BgSurface)
                .onGloballyPositioned { rootCoords = it }
        ) {
            Scaffold(
                topBar = {
                    CalendarTopBar(
                        weekStart        = weekStart,
                        unscheduledCount = unscheduledCount,
                        isDrawerOpen     = isDrawerOpen,
                        zoomScale        = zoomScale,
                        onResetZoom      = {
                            val centerDate = renderStart.plusDays(
                                floor((gridOffsetPx + viewportGridWidthPx / 2f) / dayWidthPxAt()).toLong()
                            )
                            zoomScale = 1f
                            renderStart = centerDate.minusDays(INITIAL_BACK_DAYS + 3)
                            gridOffsetPx = (INITIAL_BACK_DAYS + 3) * baseDayWidthPx
                        },
                        onPrev           = { animateScrollByDays(-7f) },
                        onNext           = { animateScrollByDays(7f) },
                        onToday          = { jumpToDate(LocalDate.now().with(DayOfWeek.MONDAY)) },
                        onDrawer         = viewModel::toggleDrawer
                    )
                },
                containerColor = BgSurface
            ) { padding ->
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    CalendarWeeklyView(
                        tasks             = tasks,
                        renderStart       = renderStart,
                        renderDays        = RENDER_DAYS,
                        baseDayWidth      = baseDayWidth,
                        gridOffsetPx      = { gridOffsetPx },
                        zoomScale         = zoomScale,
                        onZoomPanChange   = { newScale, newOffset ->
                            scrollJob?.cancel()
                            zoomScale = newScale
                            applyGridOffset(newOffset, newScale)
                        },
                        onPanBy           = { deltaPx ->
                            scrollJob?.cancel()
                            applyGridOffset(gridOffsetPx - deltaPx)
                        },
                        onScrollStart     = {
                            scrollStartFirstDate = if (scrollJob?.isActive == true) {
                                animTargetFirstDate ?: firstVisibleDateFor(gridOffsetPx)
                            } else {
                                firstVisibleDateFor(gridOffsetPx)
                            }
                            animTargetFirstDate = null
                        },
                        onScrollEnd       = { velocity ->
                            val flingThreshold = with(density) { 350.dp.toPx() }
                            if (abs(velocity) >= flingThreshold) {
                                animateWeekJump(if (velocity > 0f) -1 else 1)
                            } else {
                                snapGridOffsetToNearestDay()
                            }
                        },
                        vertScroll        = vertScroll,
                        selectedTaskId    = selectedTaskId,
                        selectedOccurrenceDate = selectedOccurrenceDate,
                        dragState         = drag,
                        onViewportBounds  = { viewportBounds = it },
                        onEmptyTap        = {
                            viewModel.selectTask(null)
                            selectedOccurrenceDate = null
                        },
                        onTaskTap         = { task, occurrenceDate ->
                            viewModel.selectTask(null)
                            selectedOccurrenceDate = null
                            activeSheetTask = task
                            activeSheetOccurrenceDate = occurrenceDate
                        },
                        onTaskHold        = { task, occurrenceDate ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.selectTask(task.id)
                            selectedOccurrenceDate = occurrenceDate
                        },
                        onDuplicateTask   = { task, occurrenceDate ->
                            viewModel.duplicateTask(task.id, occurrenceDate)
                        },
                        onDeleteTask      = { task, occurrenceDate ->
                            val base = tasks.find { it.id == task.id } ?: task
                            if (base.repeat.isRepeating) {
                                deleteDialogTask = base
                                deleteDialogDate = occurrenceDate
                            } else {
                                viewModel.deleteTask(base.id)
                            }
                        },
                        onMoveStart       = { task, pos, grabY, shift -> onMoveStart(task, pos, grabY, false, shift) },
                        onResizeStart     = onResizeStart,
                        onDragDelta       = onDragDelta,
                        onDragEnd         = onDragEnd
                    )

                    // Scrim when drawer is open
                    if (scrimAlpha > 0.005f) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = scrimAlpha))
                                .clickable(
                                    indication = null,
                                    interactionSource = remember { MutableInteractionSource() }
                                ) {
                                    dismissKeyboard()
                                    viewModel.closeDrawer()
                                }
                        )
                    }

                    // Right-side Taskbar / Drawer — composed lazily ONLY when visible, animating,
                    // or while a task is actively being dragged out of the drawer (so the card's
                    // pointerInput coroutine never gets cancelled when the drawer closes mid-drag!).
                    if (isDrawerOpen || drawerProgress > 0.001f || drag?.fromDrawer == true) {
                        TaskDrawerPanel(
                            tasks                 = tasks,
                            goals                 = goals,
                            dragState             = drag,
                            draggedGoal           = draggedGoal,
                            goalDragWinPos        = goalDragWinPos,
                            onGoalDragStateChange = { g, pos ->
                                draggedGoal = g
                                goalDragWinPos = pos
                            },
                            onCloseDrawer   = {
                                dismissKeyboard()
                                viewModel.closeDrawer()
                            },
                            onAddTaskModal  = {
                                dismissKeyboard()
                                activeSheetTask = Task(title = "", color = 0xFF64748BL)
                                activeSheetOccurrenceDate = null
                            },
                            onQuickAddTask  = { title ->
                                viewModel.addTask(title = title, color = 0xFF64748BL, goalId = null)
                            },
                            onAddGoal       = { title, color ->
                                viewModel.addGoal(title = title, color = color)
                            },
                            onAddTaskToGoal = { goal, title ->
                                viewModel.addTask(title = title, color = goal.color, goalId = goal.id)
                            },
                            onDeleteTask    = { taskId ->
                                if (activeSheetTask?.id == taskId) {
                                    activeSheetTask = null
                                    activeSheetOccurrenceDate = null
                                }
                                viewModel.deleteTask(taskId)
                            },
                            onTaskTap       = { tapped ->
                                if (viewModel.tasks.value.any { it.id == tapped.id }) {
                                    dismissKeyboard()
                                    activeSheetTask = tapped
                                    activeSheetOccurrenceDate = tapped.date
                                }
                            },
                            onGoalTap       = { goal ->
                                dismissKeyboard()
                                activeSheetGoal = goal
                            },
                            onReorderGoal   = { goalId, toIndex ->
                                viewModel.reorderGoal(goalId, toIndex)
                            },
                            onToggle        = viewModel::toggleTaskComplete,
                            onItemBounds    = { id, rect -> itemBoundsMap[id] = rect },
                            onSectionBounds = { sectionId, rect -> sectionBoundsMap[sectionId] = rect },
                            onMoveStart     = { task, pos ->
                                dismissKeyboard()
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                val halfChipPx = with(density) { (HOUR_HEIGHT * task.durationMinutes / 120f).toPx() }
                                onMoveStart(task, pos, halfChipPx, true, 0)
                            },
                            onDragDelta     = onDragDelta,
                            onDragEnd       = onDragEnd,
                            modifier        = Modifier
                                .align(Alignment.CenterEnd)
                                .zIndex(2f)
                                .graphicsLayer {
                                    translationX = (1f - drawerProgress) * drawerSlidePx
                                }
                        )
                    }
                }
            }

            // ── Floating drag card ONLY when dragging inside the right Taskbar drawer ──
            drag?.let { d ->
                if (d.mode == DragMode.MOVE && (d.isOverDrawer || d.snappedDate == null)) {
                    val lp = try { rootCoords?.windowToLocal(d.windowPos) ?: d.windowPos } catch (_: Exception) { d.windowPos }
                    val chipW = with(density) { 176.dp.toPx() }
                    val chipH = with(density) { 44.dp.toPx() }
                    val hoveredGoalColor = d.targetSectionId
                        ?.takeIf { it != SECTION_UNORGANISED }
                        ?.let { gId -> goals.find { it.id == gId }?.color }
                    val evtColor = Color(hoveredGoalColor ?: d.task.color)

                    Box(
                        Modifier
                            .zIndex(50f)
                            .offset {
                                IntOffset(
                                    (lp.x - chipW / 2f).roundToInt(),
                                    (lp.y - chipH / 2f).roundToInt()
                                )
                            }
                            .size(176.dp, 44.dp)
                            .shadow(12.dp, RoundedCornerShape(10.dp))
                            .background(CardWhite, RoundedCornerShape(10.dp))
                            .border(1.5.dp, evtColor, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(8.dp).background(evtColor, CircleShape))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                d.task.title,
                                color = TextPrimary,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // ── Floating Goal Drag Hover Card ──────────────────────────
            if (draggedGoal != null && goalDragWinPos != null) {
                val g = draggedGoal!!
                val pos = goalDragWinPos!!
                val lp = try { rootCoords?.windowToLocal(pos) ?: pos } catch (_: Exception) { pos }
                val chipW = with(density) { 186.dp.toPx() }
                val chipH = with(density) { 44.dp.toPx() }
                val gColor = Color(g.color)

                Box(
                    Modifier
                        .zIndex(50f)
                        .offset {
                            IntOffset(
                                (lp.x - chipW / 2f).roundToInt(),
                                (lp.y - chipH / 2f).roundToInt()
                            )
                        }
                        .size(186.dp, 44.dp)
                        .shadow(12.dp, RoundedCornerShape(10.dp))
                        .background(CardWhite, RoundedCornerShape(10.dp))
                        .border(1.8.dp, gColor, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(9.dp).background(gColor, CircleShape))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = g.title,
                            color = TextPrimary,
                            fontSize = 13.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // ── Minimal, Clean, Unified Task Properties & Edit Bottom Sheet ─
            activeSheetTask?.let { sheetTask ->
                val existing = tasks.find { it.id == sheetTask.id }
                val isNew = existing == null
                val currentTask = existing ?: sheetTask
                val occurrenceDate = activeSheetOccurrenceDate
                val initialCompleted = if (occurrenceDate != null) {
                    currentTask.isCompletedOn(occurrenceDate)
                } else {
                    currentTask.isCompleted
                }

                MinimalTaskSheet(
                    task             = currentTask,
                    goals            = goals,
                    occurrenceDate   = occurrenceDate,
                    initialCompleted = initialCompleted,
                    isNew            = isNew,
                    onDismiss        = {
                        activeSheetTask = null
                        activeSheetOccurrenceDate = null
                    },
                    onSave           = { title, desc, color, dur, completed, repeat ->
                        if (isNew) {
                            viewModel.addTask(title, desc, color, dur, repeat, goalId = currentTask.goalId)
                        } else {
                            viewModel.updateTask(currentTask.id, title, desc, color, dur, repeat)
                            if (completed != initialCompleted) {
                                if (repeat.isRepeating && occurrenceDate != null) {
                                    viewModel.toggleOccurrenceComplete(currentTask.id, occurrenceDate)
                                } else {
                                    viewModel.toggleTaskComplete(currentTask.id)
                                }
                            }
                        }
                        activeSheetTask = null
                        activeSheetOccurrenceDate = null
                    },
                    onUnschedule     = {
                        viewModel.updateTaskTime(currentTask.id, null, null)
                        activeSheetTask = null
                        activeSheetOccurrenceDate = null
                    },
                    onDelete         = {
                        if (currentTask.repeat.isRepeating && occurrenceDate != null) {
                            deleteDialogTask = currentTask
                            deleteDialogDate = occurrenceDate
                        } else {
                            viewModel.deleteTask(currentTask.id)
                        }
                        activeSheetTask = null
                        activeSheetOccurrenceDate = null
                    }
                )
            }

            // ── Goal Properties & Edit Bottom Sheet ─────────────────────
            activeSheetGoal?.let { sheetGoal ->
                val existingGoal = goals.find { it.id == sheetGoal.id }
                val currentGoal = existingGoal ?: sheetGoal
                val goalTaskCount = tasks.count { it.date == null && it.goalId == currentGoal.id }

                MinimalGoalSheet(
                    goal = currentGoal,
                    taskCount = goalTaskCount,
                    onDismiss = { activeSheetGoal = null },
                    onSave = { goalId, title, color ->
                        viewModel.updateGoal(goalId, title, color)
                        activeSheetGoal = null
                    },
                    onDelete = {
                        viewModel.deleteGoal(currentGoal.id)
                        activeSheetGoal = null
                    }
                )
            }

            // ── Delete repeating task confirmation ─────────────────────
            deleteDialogTask?.let { task ->
                val date = deleteDialogDate
                if (date != null) {
                    DeleteRepeatDialog(
                        onDeleteThis      = {
                            viewModel.deleteOccurrence(task.id, date)
                            deleteDialogTask = null
                            deleteDialogDate = null
                        },
                        onDeleteFollowing = {
                            viewModel.deleteOccurrenceAndFollowing(task.id, date)
                            deleteDialogTask = null
                            deleteDialogDate = null
                        },
                        onDismiss         = {
                            deleteDialogTask = null
                            deleteDialogDate = null
                        }
                    )
                }
            }

            // ── Move repeating occurrence confirmation ─────────────────
            repeatMoveRequest?.let { request ->
                RepeatMoveDialog(
                    onOnlyThis        = {
                        viewModel.moveOccurrenceOnly(
                            request.taskId, request.occurrenceDate, request.newDate, request.newTime
                        )
                        repeatMoveRequest = null
                    },
                    onThisAndFollowing = {
                        viewModel.moveOccurrenceAndFollowing(
                            request.taskId, request.occurrenceDate, request.newDate, request.newTime
                        )
                        repeatMoveRequest = null
                    },
                    onCancel          = { repeatMoveRequest = null }
                )
            }
        }
    }
}

// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
// Top Bar (Clean & Minimal, zero heavy icon dependencies)
// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarTopBar(
    weekStart: LocalDate,
    unscheduledCount: Int,
    isDrawerOpen: Boolean,
    zoomScale: Float,
    onResetZoom: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    onDrawer: () -> Unit
) {
    val weekEnd = weekStart.plusDays(6)
    val monthText = remember(weekStart) {
        if (weekStart.month == weekEnd.month) {
            weekStart.format(FMT_MONTH_YEAR)
        } else {
            "${weekStart.format(FMT_MMM)} – ${weekEnd.format(FMT_MMM_YEAR)}"
        }
    }

    Surface(color = CardWhite) {
        Column {
            TopAppBar(
                title = {
                    Text(
                        text = monthText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = {
                    if (zoomScale > 1.05f) {
                        TextButton(
                            onClick = onResetZoom,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier.height(30.dp),
                            colors = ButtonDefaults.textButtonColors(
                                containerColor = Color(0xFFF1F5F9),
                                contentColor = TextPrimary
                            )
                        ) {
                            Text(
                                "${((zoomScale * 10f).roundToInt() / 10f)}x · 7d",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                    }
                    IconButton(
                        onClick = onPrev,
                        modifier = Modifier.size(34.dp)
                    ) {
                        ChevronIcon(isLeft = true, tint = TextSecondary)
                    }
                    TextButton(
                        onClick = onToday,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.height(32.dp),
                        colors = ButtonDefaults.textButtonColors(
                            containerColor = BrandLight,
                            contentColor = BrandPrimary
                        )
                    ) {
                        Text("Today", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                    IconButton(
                        onClick = onNext,
                        modifier = Modifier.size(34.dp)
                    ) {
                        ChevronIcon(isLeft = false, tint = TextSecondary)
                    }

                    Spacer(Modifier.width(4.dp))

                    BadgedBox(
                        badge = {
                            if (unscheduledCount > 0) {
                                Badge(
                                    containerColor = BrandPrimary,
                                    contentColor = Color.White
                                ) {
                                    Text(unscheduledCount.toString(), fontSize = 10.sp)
                                }
                            }
                        },
                        modifier = Modifier.padding(end = 10.dp)
                    ) {
                        FilledIconToggleButton(
                            checked = isDrawerOpen,
                            onCheckedChange = { onDrawer() },
                            modifier = Modifier.size(36.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = IconButtonDefaults.filledIconToggleButtonColors(
                                containerColor = Color(0xFFF1F5F9),
                                contentColor = TextPrimary,
                                checkedContainerColor = BrandPrimary,
                                checkedContentColor = Color.White
                            )
                        ) {
                            ChecklistIcon(
                                tint = if (isDrawerOpen) Color.White else TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CardWhite)
            )
            HorizontalDivider(color = BorderSubtle, thickness = 1.dp)
        }
    }
}

// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
// Zero-Subcomposition Weekly View
// - Single verticalScroll shared by BOTH the time gutter and the 7-day grid
// - All 23 hour labels are drawn directly on Canvas using cached TextLayoutResults
// - Zero BoxWithConstraints, zero HorizontalPager overhead
// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
@Composable
internal fun CalendarWeeklyView(
    tasks: List<Task>,
    renderStart: LocalDate,
    renderDays: Int,
    baseDayWidth: Dp,
    gridOffsetPx: () -> Float,
    zoomScale: Float,
    onZoomPanChange: (Float, Float) -> Unit,
    onPanBy: (Float) -> Unit,
    onScrollStart: () -> Unit,
    onScrollEnd: (Float) -> Unit,
    vertScroll: ScrollState,
    selectedTaskId: String?,
    selectedOccurrenceDate: LocalDate?,
    dragState: DragState?,
    onViewportBounds: (Rect) -> Unit,
    onEmptyTap: () -> Unit,
    onTaskTap: (Task, LocalDate) -> Unit,
    onTaskHold: (Task, LocalDate) -> Unit,
    onDuplicateTask: (Task, LocalDate) -> Unit,
    onDeleteTask: (Task, LocalDate) -> Unit,
    onMoveStart: (Task, Offset, Float, Int) -> Unit,
    onResizeStart: (Task, Offset, DragMode) -> Unit,
    onDragDelta: (Offset) -> Unit,
    onDragEnd: () -> Unit
) {
    var today by remember { mutableStateOf(LocalDate.now()) }
    var nowTime by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            val now = LocalTime.now()
            nowTime = now
            today = LocalDate.now()
            val delayMillis = ((60 - now.second) * 1000L - (now.nano / 1_000_000L)).coerceIn(1000L, 60_000L)
            delay(delayMillis)
        }
    }
    val density = LocalDensity.current
    val dayWidth = baseDayWidth * zoomScale
    val viewportGridWidthPx = with(density) { (baseDayWidth * 7f).toPx() }
    val gutterWidthPx = with(density) { TIME_COL_WIDTH.toPx() }

    val updatedZoomScale by rememberUpdatedState(zoomScale)
    val updatedOnZoomPanChange by rememberUpdatedState(onZoomPanChange)
    val updatedOnPanBy by rememberUpdatedState(onPanBy)
    val updatedOnScrollStart by rememberUpdatedState(onScrollStart)
    val updatedOnScrollEnd by rememberUpdatedState(onScrollEnd)

    var lastViewportRect by remember { mutableStateOf<Rect?>(null) }
    val renderEnd = remember(renderStart, renderDays) {
        renderStart.plusDays((renderDays - 1).toLong())
    }

    // Only the days near the viewport are composed. This keeps the first frame and
    // every day-crossing recomposition cheap even though the timeline strip is wide.
    val dayWidthPx = with(density) { dayWidth.toPx() }.coerceAtLeast(1f)
    val visibleDayWindow by remember(dayWidthPx, viewportGridWidthPx) {
        derivedStateOf {
            val first = floor(gridOffsetPx() / dayWidthPx).toInt()
            val span = ceil(viewportGridWidthPx / dayWidthPx).toInt().coerceAtLeast(1)
            first to span
        }
    }
    val windowStart = (visibleDayWindow.first - 1).coerceIn(0, renderDays)
    val windowEnd = (visibleDayWindow.first + visibleDayWindow.second + 1).coerceIn(0, renderDays)

    // Pre-measure the 23 hour labels ONCE so the grid has ZERO Text composables!
    val textMeasurer = rememberTextMeasurer()
    val measuredHourLabels = remember(textMeasurer) {
        Array(24) { h ->
            if (h == 0) null else textMeasurer.measure(HOUR_LABELS[h], HourLabelTextStyle)
        }
    }

    // Keep the currently dragged task in rangeTasks even when the render window shifts
    // so its CalendarEventChip (and its active pointerInput gesture!) never unmounts mid-drag!
    // Repeating tasks are expanded ONLY across the visible day window [windowStart..windowEnd]
    // instead of all 28 days, keeping startup and scrolling fast.
    val visibleStartDate = remember(renderStart, windowStart) {
        renderStart.plusDays((windowStart - 1).coerceAtLeast(0).toLong())
    }
    val visibleEndDate = remember(renderStart, windowEnd, renderDays) {
        renderStart.plusDays(windowEnd.coerceAtMost(renderDays - 1).toLong())
    }
    val weekTasks = remember(
        tasks,
        visibleStartDate,
        visibleEndDate,
        dragState?.task?.id,
        dragState?.task?.date
    ) {
        val dragged = dragState?.task
        buildList {
            tasks.forEach { task ->
                val anchor = task.date
                val isBeingDraggedFromCalendar = dragged?.id == task.id && dragged.date == anchor && anchor != null
                if (anchor == null) {
                    if (isBeingDraggedFromCalendar) add(task)
                    return@forEach
                }

                val dates = if (task.repeat.isRepeating) {
                    val inRange = task.repeat.occurrenceDates(
                        anchor = anchor,
                        rangeStart = visibleStartDate,
                        rangeEnd = visibleEndDate,
                        excluded = if (task.excludedDates.isEmpty()) emptySet() else task.excludedDates.toSet(),
                        until = task.repeatUntil
                    )
                    // Keep the occurrence being dragged composed even if the strip scrolls past it.
                    val draggedDate = dragged?.date
                    if (dragged?.id == task.id && draggedDate != null && draggedDate !in inRange) {
                        inRange + draggedDate
                    } else {
                        inRange
                    }
                } else {
                    if (!anchor.isBefore(visibleStartDate) && !anchor.isAfter(visibleEndDate)) {
                        listOf(anchor)
                    } else if (isBeingDraggedFromCalendar) {
                        listOf(anchor)
                    } else {
                        emptyList()
                    }
                }

                var addedAny = false
                dates.forEach { date ->
                    val occurrence = if (task.repeat.isRepeating) {
                        task.copy(date = date, isCompleted = task.isCompletedOn(date))
                    } else {
                        task
                    }
                    val start = date.atTime(task.time ?: LocalTime.MIDNIGHT)
                    val end = start.plusMinutes(task.durationMinutes.coerceAtLeast(15).toLong())
                    val overlapsRange = end.isAfter(visibleStartDate.atStartOfDay()) &&
                        start.isBefore(visibleEndDate.plusDays(1).atStartOfDay())
                    val isDraggedOccurrence = dragged?.id == task.id && dragged.date == date
                    if (overlapsRange || isDraggedOccurrence) {
                        add(occurrence)
                        addedAny = true
                    }
                }
                if (isBeingDraggedFromCalendar && !addedAny) add(task)
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned {
                val b = it.boundsInWindow()
                if (b != lastViewportRect) {
                    lastViewportRect = b
                    onViewportBounds(b)
                }
            }
            // 2-Finger Horizontal Pinch-to-Zoom (intercepted in Initial pass when 2+ fingers are down)
            .pointerInput(viewportGridWidthPx) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    var prevPinchDist = 0f
                    var prevCentroidX = 0f
                    var isPinching = false

                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.isEmpty()) break

                        if (pressed.size >= 2) {
                            val p1 = pressed[0].position
                            val p2 = pressed[1].position
                            // Emphasize horizontal finger separation so horizontal 2-finger pinch zooms responsively
                            val dx = abs(p1.x - p2.x)
                            val dy = abs(p1.y - p2.y)
                            val dist = hypot(dx * 1.4f, dy * 0.6f).coerceAtLeast(12f)
                            val centroidX = ((p1.x + p2.x) * 0.5f - gutterWidthPx)
                                .coerceIn(0f, viewportGridWidthPx)

                            if (!isPinching) {
                                isPinching = true
                                prevPinchDist = dist
                                prevCentroidX = centroidX
                            } else {
                                val zoomRatio = (dist / prevPinchDist).coerceIn(0.75f, 1.35f)
                                val oldScale = updatedZoomScale
                                val newScale = (oldScale * zoomRatio).coerceIn(1f, 5.5f)
                                val actualRatio = newScale / oldScale
                                val centroidDeltaX = centroidX - prevCentroidX

                                val contentX = gridOffsetPx() + prevCentroidX
                                val newOffset = contentX * actualRatio - centroidX

                                if (abs(newScale - oldScale) > 0.002f || abs(centroidDeltaX) > 0.5f) {
                                    updatedOnZoomPanChange(newScale, newOffset)
                                }
                                prevPinchDist = dist
                                prevCentroidX = centroidX
                            }
                            // Consume 2-finger events so 1-finger scroll / task hold doesn't trigger
                            pressed.forEach { it.consume() }
                        } else {
                            isPinching = false
                        }
                    }
                }
            }
            // 1-Finger free horizontal scrolling of the timeline.
            // Slow drags scroll smoothly and snap to the nearest day; fast flicks
            // jump a whole week with a quick snapped animation.
            .pointerInput(dragState == null, viewportGridWidthPx) {
                if (dragState != null) return@pointerInput
                val velocityTracker = VelocityTracker()
                var dragStartMs = 0L
                var totalDragPx = 0f
                detectHorizontalDragGestures(
                    onDragStart = { startPosition ->
                        dragStartMs = SystemClock.uptimeMillis()
                        totalDragPx = 0f
                        velocityTracker.resetTracking()
                        velocityTracker.addPosition(dragStartMs, startPosition)
                        updatedOnScrollStart()
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        totalDragPx += dragAmount
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        change.consume()
                        updatedOnPanBy(dragAmount)
                    },
                    onDragEnd = {
                        val elapsedMs = (SystemClock.uptimeMillis() - dragStartMs).coerceAtLeast(1L)
                        val averageVelocity = totalDragPx / (elapsedMs / 1000f)
                        val trackedVelocity = velocityTracker.calculateVelocity().x
                        // Use whichever is stronger: a quick flick with very few
                        // samples can otherwise be misread as a slow swipe.
                        val velocity = if (abs(trackedVelocity) >= abs(averageVelocity)) {
                            trackedVelocity
                        } else {
                            averageVelocity
                        }
                        updatedOnScrollEnd(velocity)
                    },
                    onDragCancel = { updatedOnScrollEnd(0f) }
                )
            }
    ) {
        // ── Day Header Row ──────────────────────────────────────────────────
        Row(
            Modifier
                .fillMaxWidth()
                .height(DAY_HEADER_HEIGHT)
                .background(CardWhite)
                .drawBehind {
                    drawLine(BorderSubtle, Offset(0f, size.height), Offset(size.width, size.height), 1.5f)
                }
        ) {
            Box(
                Modifier
                    .width(TIME_COL_WIDTH)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "GMT",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextMuted
                )
            }

            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clipToBounds()
            ) {
                Row(
                    Modifier
                        .wrapContentWidth(Alignment.Start, unbounded = true)
                        .width(dayWidth * (windowEnd - windowStart))
                        .fillMaxHeight()
                        .graphicsLayer {
                            translationX = windowStart * dayWidthPx - gridOffsetPx()
                        }
                ) {
                    for (i in windowStart until windowEnd) {
                        val date = renderStart.plusDays(i.toLong())
                        val isToday = date == today

                        Column(
                            Modifier
                                .width(dayWidth)
                                .fillMaxHeight()
                                .background(if (isToday) BrandLight.copy(alpha = 0.4f) else Color.Transparent)
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = date.dayOfWeek.name.take(3),
                                style = if (isToday) DayNameStyleToday else DayNameStyleNormal
                            )
                            Spacer(Modifier.height(3.dp))
                            Box(
                                Modifier
                                    .size(28.dp)
                                    .background(
                                        if (isToday) BrandPrimary else Color.Transparent,
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = date.dayOfMonth.toString(),
                                    style = if (isToday) DayNumStyleToday else DayNumStyleNormal
                                )
                            }
                        }
                    }
                }
            }
        }

        // ── Single Unified Vertical Scroll Body (Time Gutter + 7-Day Grid together!) ──
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(vertScroll)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(HOUR_HEIGHT * 24)
                    .background(CardWhite)
            ) {
                // Left Time Gutter drawn directly via drawBehind (zero extra layout node)
                Spacer(
                    Modifier
                        .width(TIME_COL_WIDTH)
                        .fillMaxHeight()
                        .drawBehind {
                            val dh = size.height / 24f
                            val endPad = 5.dp.toPx()
                            for (h in 1..23) {
                                val layoutResult = measuredHourLabels[h] ?: continue
                                val x = size.width - layoutResult.size.width - endPad
                                val y = h * dh - layoutResult.size.height / 2f
                                drawText(layoutResult, topLeft = Offset(x, y))
                            }
                        }
                )

                // Right Clipped Viewport containing the Free-Scrolling Day Grid + Scheduled Events
                val todayIdx = ChronoUnit.DAYS.between(renderStart, today).toInt()
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clipToBounds()
                ) {
                    Box(
                        Modifier
                            .wrapContentWidth(Alignment.Start, unbounded = true)
                            .width(dayWidth * renderDays)
                            .fillMaxHeight()
                            .graphicsLayer {
                                translationX = -gridOffsetPx()
                            }
                            .drawBehind {
                                val dh = size.height / 24f
                                val dw = size.width / renderDays
                                // Cull drawing strictly to the visible day window
                                val startX = (windowStart * dw).coerceAtLeast(0f)
                                val endX = (windowEnd * dw).coerceAtMost(size.width)

                                if (todayIdx in windowStart until windowEnd) {
                                    drawRect(
                                        color = BrandLight.copy(alpha = 0.22f),
                                        topLeft = Offset(todayIdx * dw, 0f),
                                        size = Size(dw, size.height)
                                    )
                                }

                                drawLine(GridLineColor, Offset(0f, 0f), Offset(0f, size.height), 1.5f)

                                val halfGridColor = GridLineColor.copy(alpha = 0.65f)
                                for (i in 0..23) {
                                    if (i > 0) {
                                        drawLine(GridLineColor, Offset(startX, i * dh), Offset(endX, i * dh), 1.2f)
                                    }
                                    val y = (i + 0.5f) * dh
                                    drawLine(
                                        halfGridColor,
                                        Offset(startX, y),
                                        Offset(endX, y),
                                        1f,
                                        pathEffect = GridDashEffect
                                    )
                                }
                                val firstCol = windowStart.coerceAtLeast(1)
                                val lastCol = windowEnd.coerceAtMost(renderDays - 1)
                                for (i in firstCol..lastCol) {
                                    drawLine(GridLineColor, Offset(i * dw, 0f), Offset(i * dw, size.height), 1.2f)
                                }
                            }
                            .pointerInput(Unit) {
                                detectTapGestures(onTap = { onEmptyTap() })
                            }
                    ) {

                        // ── Group Scheduled Events into Time-Block Clusters ─
                        // All overlapping tasks (2, 3, 4, ... N) are stacked visually side-by-side!
                        // Their left-to-right column order is anchored by originalIndex (not duration/endMin),
                        // so resizing any task NEVER causes left/right tasks to swap places!
                        val positionedList = remember(
                            weekTasks,
                            renderStart,
                            renderDays,
                            windowStart,
                            windowEnd,
                            dragState?.task?.id,
                            dragState?.mode,
                            dragState?.snappedDate,
                            dragState?.snappedTime,
                            dragState?.snappedDuration
                        ) {
                            buildList {
                                weekTasks.forEachIndexed { index, task ->
                                    val isThisDragging = dragState?.task?.id == task.id &&
                                        dragState?.task?.date == task.date
                                    val isMovingThis = isThisDragging && dragState?.mode == DragMode.MOVE
                                    val isResizingThis = isThisDragging && (dragState?.mode == DragMode.RESIZE_TOP || dragState?.mode == DragMode.RESIZE_BOTTOM)

                                    val displayDate = if (isResizingThis) {
                                        dragState?.snappedDate ?: task.date
                                    } else {
                                        task.date
                                    } ?: return@forEachIndexed

                                    val displayTime = if (isThisDragging && dragState?.mode == DragMode.RESIZE_TOP) {
                                        dragState.snappedTime ?: task.time
                                    } else {
                                        task.time
                                    } ?: return@forEachIndexed

                                    val displayDur = if (isResizingThis) {
                                        dragState?.snappedDuration ?: task.durationMinutes
                                    } else {
                                        task.durationMinutes
                                    }
                                    val duration = displayDur.coerceAtLeast(15)
                                    val startDayOff = ChronoUnit.DAYS.between(renderStart, displayDate).toInt()
                                    val startMinOfDay = displayTime.hour * 60 + displayTime.minute
                                    val absEndMin = startMinOfDay + duration

                                    // Use the task's saved interval during active resize so it doesn't jump out of its cluster mid-resize
                                    val savedStartMin = (task.time?.hour ?: displayTime.hour) * 60 + (task.time?.minute ?: displayTime.minute)
                                    val savedAbsEndMin = savedStartMin + task.durationMinutes.coerceAtLeast(15)

                                    // Emit one chip per calendar day the task spans so it visually continues past midnight!
                                    val lastDayOffset = (absEndMin - 1) / (24 * 60)
                                    var dayOffset = 0
                                    while (dayOffset * 24 * 60 < absEndMin) {
                                        val dayBase = dayOffset * 24 * 60
                                        val segStartMin = (startMinOfDay - dayBase).coerceAtLeast(0)
                                        val segEndMin = (absEndMin - dayBase).coerceAtMost(24 * 60)
                                        val segDur = segEndMin - segStartMin
                                        val segDayOff = startDayOff + dayOffset
                                        if (segDur > 0 && ((segDayOff in windowStart until windowEnd) || isThisDragging)) {
                                            val savedSegStart = (savedStartMin - dayBase).coerceIn(0, 24 * 60)
                                            val savedSegEnd = (savedAbsEndMin - dayBase).coerceIn(0, 24 * 60)
                                            val useSaved = isResizingThis && savedSegEnd > savedSegStart
                                            add(
                                                PositionedTask(
                                                    key = "${task.id}#$displayDate#$dayOffset",
                                                    task = task,
                                                    originalIndex = index,
                                                    displayDate = displayDate.plusDays(dayOffset.toLong()),
                                                    occurrenceDate = displayDate,
                                                    displayTime = if (dayOffset == 0) displayTime else LocalTime.MIDNIGHT,
                                                    displayDur = segDur,
                                                    dayOff = segDayOff,
                                                    startMin = segStartMin,
                                                    endMin = segEndMin,
                                                    clusterStartMin = if (useSaved) savedSegStart else segStartMin,
                                                    clusterEndMin = if (useSaved) savedSegEnd else segEndMin,
                                                    isMovingThis = isMovingThis,
                                                    isThisDragging = isThisDragging,
                                                    isContinuation = dayOffset > 0,
                                                    isFirstSegment = dayOffset == 0,
                                                    isFinalSegment = dayOffset == lastDayOffset,
                                                    moveShiftMinutes = dayOffset * 24 * 60 + segStartMin - (displayTime.hour * 60 + displayTime.minute)
                                                )
                                            )
                                        }
                                        dayOffset++
                                    }
                                }
                            }
                        }

                        // Build overlapping clusters ONLY for the visible day window, then order each cluster's columns strictly by originalIndex!
                        val clusterMetaMap = remember(positionedList, windowStart, windowEnd) {
                            val map = HashMap<String, ChipClusterMeta>(positionedList.size)
                            for (day in windowStart until windowEnd) {
                                val dayItems = positionedList
                                    .filter { it.dayOff == day && !it.isMovingThis }
                                    .sortedBy { it.clusterStartMin }

                                var currentGroup = mutableListOf<PositionedTask>()
                                var groupMaxEnd = -1

                                fun commitGroup(group: List<PositionedTask>) {
                                    if (group.isEmpty()) return
                                    // Sort columns strictly by originalIndex so resizing duration or start time NEVER swaps left & right columns!
                                    val stableOrdered = group.sortedBy { it.originalIndex }
                                    val size = stableOrdered.size
                                    stableOrdered.forEachIndexed { colIdx, pt ->
                                        map[pt.key] = ChipClusterMeta(
                                            clusterSize = size,
                                            indexInCluster = colIdx
                                        )
                                    }
                                }

                                for (item in dayItems) {
                                    if (currentGroup.isEmpty()) {
                                        currentGroup.add(item)
                                        groupMaxEnd = item.clusterEndMin
                                    } else if (item.clusterStartMin < groupMaxEnd) {
                                        currentGroup.add(item)
                                        if (item.clusterEndMin > groupMaxEnd) groupMaxEnd = item.clusterEndMin
                                    } else {
                                        commitGroup(currentGroup)
                                        currentGroup = mutableListOf(item)
                                        groupMaxEnd = item.clusterEndMin
                                    }
                                }
                                commitGroup(currentGroup)
                            }
                            map
                        }

                        // SINGLE FLAT LOOP for ALL CalendarEventChips (visual side-by-side stacking for 1, 2, 3, ... N tasks!)
                        val availDayW = (dayWidth - 3.dp).coerceAtLeast(10.dp)
                        positionedList.forEach { pt ->
                            key(pt.key) {
                                val meta = clusterMetaMap[pt.key]
                                val clusterSize = meta?.clusterSize ?: 1
                                val idxInCluster = meta?.indexInCluster ?: 0

                                val showHandles = !pt.isMovingThis &&
                                    ((selectedTaskId == pt.task.id &&
                                        selectedOccurrenceDate == pt.occurrenceDate &&
                                        !pt.isThisDragging) ||
                                        (pt.isThisDragging && (dragState?.mode == DragMode.RESIZE_TOP || dragState?.mode == DragMode.RESIZE_BOTTOM)))
                                val showTopHandle = showHandles && pt.isFirstSegment
                                val showBottomHandle = showHandles && pt.isFinalSegment

                                val yDp = HOUR_HEIGHT * (pt.startMin / 60f)
                                val hDp = (HOUR_HEIGHT * pt.displayDur / 60f).coerceAtLeast(20.dp)

                                val gap = if (clusterSize <= 2) 1.dp else 0.5.dp
                                val colW = if (pt.isMovingThis || clusterSize <= 1) {
                                    availDayW
                                } else {
                                    ((availDayW - gap * (clusterSize - 1)) / clusterSize).coerceAtLeast(6.dp)
                                }
                                val xOffset = if (pt.isMovingThis || clusterSize <= 1) {
                                    dayWidth * pt.dayOff + 1.5.dp
                                } else {
                                    dayWidth * pt.dayOff + 1.5.dp + (colW + gap) * idxInCluster
                                }
                                val chipZ = when {
                                    pt.isThisDragging -> 30f
                                    showHandles -> 18f
                                    else -> 1f + idxInCluster * 0.1f
                                }

                                CalendarEventChip(
                                    task           = pt.task.copy(date = pt.displayDate, time = pt.displayTime, durationMinutes = pt.displayDur),
                                    widthDp        = colW,
                                    heightDp       = hDp,
                                    showHandles    = showHandles,
                                    showTopHandle  = showTopHandle,
                                    showBottomHandle = showBottomHandle,
                                    allowMove      = true,
                                    isBeingMoved   = pt.isMovingThis,
                                    isBeingResized = pt.isThisDragging && (dragState?.mode == DragMode.RESIZE_TOP || dragState?.mode == DragMode.RESIZE_BOTTOM),
                                    isContinuation = pt.isContinuation,
                                    modifier       = Modifier
                                        .then(if (pt.isMovingThis) Modifier.alpha(0f) else Modifier)
                                        .zIndex(chipZ)
                                        .absoluteOffset(x = xOffset, y = yDp),
                                    onTap          = { onTaskTap(pt.task, pt.occurrenceDate) },
                                    onHold         = { onTaskHold(pt.task, pt.occurrenceDate) },
                                    onMoveStart    = { winPos, grabY -> onMoveStart(pt.task, winPos, grabY, pt.moveShiftMinutes) },
                                    onResizeStart  = { winPos, mode -> onResizeStart(pt.task, winPos, mode) },
                                    onDragDelta    = onDragDelta,
                                    onDragEnd      = onDragEnd
                                )

                                // ── Duplicate / Delete actions above the top handle ──
                                if (showTopHandle && !pt.isThisDragging) {
                                    val actionsW = 156.dp
                                    val rawActionsX = xOffset + (colW - actionsW) / 2
                                    val maxActionsX = (dayWidth * renderDays - actionsW).coerceAtLeast(0.dp)
                                    val actionsY = if (yDp >= 48.dp) yDp - 44.dp else yDp + hDp + 6.dp
                                    Row(
                                        Modifier
                                            .zIndex(44f)
                                            .absoluteOffset(
                                                x = rawActionsX.coerceIn(0.dp, maxActionsX),
                                                y = actionsY
                                            )
                                            .size(actionsW, 28.dp)
                                            .shadow(6.dp, RoundedCornerShape(8.dp))
                                            .background(CardWhite, RoundedCornerShape(8.dp))
                                            .border(1.dp, BorderSubtle, RoundedCornerShape(8.dp))
                                            .padding(horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        TaskActionButton(
                                            label = "Duplicate",
                                            color = BrandPrimary,
                                            modifier = Modifier.weight(1f)
                                        ) { onDuplicateTask(pt.task, pt.occurrenceDate) }

                                        Box(
                                            Modifier
                                                .width(1.dp)
                                                .height(15.dp)
                                                .background(BorderSubtle)
                                        )

                                        TaskActionButton(
                                            label = "Delete",
                                            color = DangerRed,
                                            modifier = Modifier.weight(1f)
                                        ) { onDeleteTask(pt.task, pt.occurrenceDate) }
                                    }
                                }
                            }
                        }

                        // ── Semi-transparent afterimage of the task's original slot ──
                        dragState?.let { d ->
                            val originDate = d.task.date
                            val originTime = d.task.time
                            if (d.mode == DragMode.MOVE && !d.fromDrawer && originDate != null && originTime != null) {
                                val originDayOff = ChronoUnit.DAYS.between(renderStart, originDate).toInt()
                                if (originDayOff in 0 until renderDays) {
                                    val startMin = originTime.hour * 60 + originTime.minute
                                    val dur = d.task.durationMinutes.coerceAtLeast(15)
                                    val yDp = HOUR_HEIGHT * (startMin / 60f)
                                    val hDp = (HOUR_HEIGHT * dur / 60f).coerceAtLeast(20.dp)
                                    val ghostColor = Color(d.task.color)

                                    Box(
                                        Modifier
                                            .zIndex(24f)
                                            .absoluteOffset(x = dayWidth * originDayOff + 1.5.dp, y = yDp)
                                            .size((dayWidth - 3.dp).coerceAtLeast(6.dp), hDp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(ghostColor.copy(alpha = 0.14f))
                                            .border(
                                                BorderStroke(1.5.dp, ghostColor.copy(alpha = 0.6f)),
                                                RoundedCornerShape(6.dp)
                                            )
                                            .padding(start = 6.dp, top = 2.dp, end = 3.dp)
                                    ) {
                                        Text(
                                            text = d.task.title,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = TextSecondary.copy(alpha = 0.8f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Clip
                                        )
                                    }
                                }
                            }
                        }

                        // ── Active Moving Task Chip on Target Day/Time ──────
                        dragState?.let { d ->
                            if (d.mode == DragMode.MOVE && !d.isOverDrawer && d.snappedDate != null && d.snappedTime != null) {
                                val startDayOff = ChronoUnit.DAYS.between(renderStart, d.snappedDate).toInt()
                                val startMin = d.snappedTime.hour * 60 + d.snappedTime.minute
                                val absEndMin = startMin + d.snappedDuration.coerceAtLeast(15)
                                val lastDayOffset = (absEndMin - 1) / (24 * 60)
                                val evtColor = Color(d.task.color)

                                for (dayOffset in 0..lastDayOffset) {
                                    val dayOff = startDayOff + dayOffset
                                    if (dayOff !in 0 until renderDays) continue
                                    val dayBase = dayOffset * 24 * 60
                                    val segStartMin = (startMin - dayBase).coerceAtLeast(0)
                                    val segEndMin = (absEndMin - dayBase).coerceAtMost(24 * 60)
                                    val segDur = segEndMin - segStartMin
                                    if (segDur <= 0) continue

                                    val yDp = HOUR_HEIGHT * (segStartMin / 60f)
                                    val hDp = (HOUR_HEIGHT * segDur / 60f).coerceAtLeast(20.dp)
                                    val segTime = LocalTime.of(segStartMin / 60, segStartMin % 60)
                                    val endTime = segTime.plusMinutes(segDur.toLong())

                                    Box(
                                        Modifier
                                            .zIndex(40f)
                                            .absoluteOffset(x = dayWidth * dayOff + 1.5.dp, y = yDp)
                                            .size(dayWidth - 3.dp, hDp)
                                            .shadow(8.dp, RoundedCornerShape(6.dp))
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(CardWhite)
                                            .background(evtColor.copy(alpha = 0.25f))
                                            .border(2.dp, evtColor, RoundedCornerShape(6.dp))
                                    ) {
                                        Box(
                                            Modifier
                                                .fillMaxHeight()
                                                .width(3.dp)
                                                .background(evtColor)
                                        )
                                        Column(
                                            Modifier
                                                .fillMaxSize()
                                                .padding(start = 5.dp, top = 2.dp, end = 2.dp, bottom = 2.dp)
                                        ) {
                                            Text(
                                                text = d.task.title,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = TextPrimary,
                                                maxLines = if (hDp > 40.dp) 2 else 1,
                                                overflow = TextOverflow.Clip,
                                                lineHeight = 11.5.sp
                                            )
                                            if (hDp > 28.dp) {
                                                Text(
                                                    text = if (dayOffset == 0) {
                                                        "${segTime.format(FMT_TIME_SHORT)}–${endTime.format(FMT_TIME_SHORT)}"
                                                    } else {
                                                        "– ${endTime.format(FMT_TIME_AMPM)}"
                                                    },
                                                    fontSize = 8.5.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = evtColor,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Clip
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // ── Red Current Time Indicator (drawn above task boxes) ──────
                        if (todayIdx in windowStart until windowEnd) {
                            Canvas(
                                Modifier
                                    .fillMaxSize()
                                    .zIndex(35f)
                            ) {
                                val dh = size.height / 24f
                                val dw = size.width / renderDays
                                val nowY = (nowTime.hour + nowTime.minute / 60f) * dh
                                val todayX = todayIdx * dw
                                drawLine(
                                    color = DangerRed,
                                    start = Offset(todayX, nowY),
                                    end = Offset(todayX + dw, nowY),
                                    strokeWidth = 2.dp.toPx()
                                )
                                drawCircle(
                                    color = Color.White,
                                    radius = 4.5.dp.toPx(),
                                    center = Offset(todayX, nowY)
                                )
                                drawCircle(
                                    color = DangerRed,
                                    radius = 3.5.dp.toPx(),
                                    center = Offset(todayX, nowY)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
// Calendar Event Chip
// Unified 300ms Gesture Detector:
// - Single tap (< 300ms): opens Task Properties Sheet
// - Hold for 300ms (even with 0 movement!): immediately shows Top & Bottom Resize Handles!
// - Dragging after 300ms hold: smoothly moves the task across days & weeks
// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
@Composable
private fun CalendarEventChip(
    task: Task,
    widthDp: Dp,
    heightDp: Dp,
    showHandles: Boolean,
    showTopHandle: Boolean = showHandles,
    showBottomHandle: Boolean = showHandles,
    allowMove: Boolean = true,
    isBeingMoved: Boolean,
    isBeingResized: Boolean,
    isContinuation: Boolean = false,
    modifier: Modifier,
    onTap: () -> Unit,
    onHold: () -> Unit,
    onMoveStart: (Offset, Float) -> Unit,
    onResizeStart: (Offset, DragMode) -> Unit,
    onDragDelta: (Offset) -> Unit,
    onDragEnd: () -> Unit
) {
    val evtColor = Color(task.color)
    var chipCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    // True only while the finger is held down after the hold delay and the task is
    // armed for dragging. Resizable-only (selected) state must NOT stay highlighted.
    var isMoveArmed by remember(task.id) { mutableStateOf(false) }

    val updatedOnTap by rememberUpdatedState(onTap)
    val updatedOnHold by rememberUpdatedState(onHold)
    val updatedOnMoveStart by rememberUpdatedState(onMoveStart)
    val updatedOnResizeStart by rememberUpdatedState(onResizeStart)
    val updatedOnDragDelta by rememberUpdatedState(onDragDelta)
    val updatedOnDragEnd by rememberUpdatedState(onDragEnd)

    Box(
        modifier
            .size(widthDp, heightDp)
            .then(
                if (isMoveArmed) Modifier.graphicsLayer {
                    scaleX = 1.06f
                    scaleY = 1.06f
                } else Modifier
            )
            .onGloballyPositioned { chipCoords = it }
            .pointerInput(task.id) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isMoveArmed = false
                    val downPos = down.position
                    val holdSlop = viewConfiguration.touchSlop * 1.4f
                    var latestPos = downPos
                    var exceededSlopBeforeHold = false

                    val releasedOrMovedEarly = withTimeoutOrNull(HOLD_DURATION_MS) {
                        while (true) {
                            val event = awaitPointerEvent()
                            // If a 2nd finger touches down (pinch-to-zoom), abort 1-finger tap/hold immediately
                            if (event.changes.count { it.pressed } > 1) {
                                exceededSlopBeforeHold = true
                                return@withTimeoutOrNull false
                            }
                            val change = event.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull true
                            if (!change.pressed) {
                                change.consume()
                                return@withTimeoutOrNull true
                            }
                            latestPos = change.position
                            if ((change.position - downPos).getDistance() > holdSlop) {
                                exceededSlopBeforeHold = true
                                return@withTimeoutOrNull false
                            }
                        }
                        @Suppress("UNREACHABLE_CODE")
                        false
                    }

                    if (releasedOrMovedEarly == true) {
                        updatedOnTap()
                    } else if (releasedOrMovedEarly == null && !exceededSlopBeforeHold) {
                        // Held for 300ms: immediately activate resize handles and movable highlight!
                        updatedOnHold()
                        isMoveArmed = true
                        try {
                            val coords = chipCoords?.takeIf { it.isAttached }
                            var lastWindowPos = coords?.localToWindow(latestPos) ?: latestPos
                            var moveStarted = false

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    break
                                }
                                // Consume every move event after 300ms hold so parent verticalScroll never steals the drag!
                                change.consume()

                                val currentCoords = chipCoords?.takeIf { it.isAttached }
                                val currentWinPos = currentCoords?.localToWindow(change.position)
                                    ?: (lastWindowPos + change.positionChange())
                                val winDelta = currentWinPos - lastWindowPos

                                if (!moveStarted) {
                                    if (allowMove && ((change.position - latestPos).getDistance() > 2f || winDelta.getDistance() > 2f)) {
                                        moveStarted = true
                                        isMoveArmed = false
                                        updatedOnMoveStart(lastWindowPos, downPos.y)
                                        lastWindowPos = currentWinPos
                                        if (winDelta != Offset.Zero) {
                                            updatedOnDragDelta(winDelta)
                                        }
                                    }
                                } else {
                                    lastWindowPos = currentWinPos
                                    if (winDelta != Offset.Zero) {
                                        updatedOnDragDelta(winDelta)
                                    }
                                }
                            }

                            if (moveStarted) {
                                updatedOnDragEnd()
                            }
                        } finally {
                            isMoveArmed = false
                        }
                    }
                }
            }
    ) {
        val isHighlighted = showHandles || isBeingMoved || isBeingResized
        // Lighter tint only while the task is held and armed for moving. Once the
        // finger is released the task is merely resizable again and returns to normal.
        val draggableTint = if (isMoveArmed) lerp(evtColor, Color.White, 0.30f) else evtColor
        val fillAlpha = when {
            isMoveArmed -> 0.55f
            isHighlighted -> 0.24f
            else -> 0.15f
        }
        val fillSolidColor = lerp(CardWhite, draggableTint, fillAlpha)
        val borderColor = if (isHighlighted) draggableTint else draggableTint.copy(alpha = 0.4f)
        val borderWidth = when {
            isMoveArmed -> 2.2.dp
            isHighlighted -> 1.8.dp
            else -> 1.dp
        }
        val elev = when {
            isBeingMoved -> 8.dp
            isMoveArmed -> 6.dp
            isHighlighted -> 4.dp
            else -> 0.dp
        }

        Column(
            Modifier
                .fillMaxSize()
                .then(if (elev > 0.dp) Modifier.shadow(elev, Shape6) else Modifier)
                .clip(Shape6)
                .drawBehind {
                    drawRect(fillSolidColor)
                    drawRect(draggableTint, size = Size(3.dp.toPx(), size.height))
                }
                .border(BorderStroke(borderWidth, borderColor), Shape6)
                .padding(start = 5.dp, top = 2.dp, end = 2.dp, bottom = 2.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = task.title,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = if (heightDp > 40.dp) 2 else 1,
                    overflow = TextOverflow.Clip,
                    lineHeight = 11.5.sp,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (task.repeat.isRepeating && !isContinuation) {
                    Spacer(Modifier.width(2.dp))
                    RepeatIcon(tint = draggableTint, modifier = Modifier.size(9.dp))
                }
            }
            if (heightDp > 28.dp && task.time != null) {
                val endTime = task.time.plusMinutes(task.durationMinutes.toLong())
                Text(
                    text = when {
                        isBeingMoved || isBeingResized ->
                            "${task.time.format(FMT_TIME_SHORT)}–${endTime.format(FMT_TIME_SHORT)}"
                        isContinuation -> "– ${endTime.format(FMT_TIME_AMPM)}"
                        else -> task.time.format(FMT_TIME_AMPM)
                    },
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = draggableTint,
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
            }
        }

        // ── Top & Bottom Resize Handles (Shown after 300ms hold!) ───────────
        if (showTopHandle) {
            var lastTopWinPos by remember { mutableStateOf(Offset.Zero) }
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-8).dp)
                    .fillMaxWidth()
                    .height(RESIZE_HANDLE_ZONE)
                    .zIndex(25f)
                    .pointerInput(task.id, "top_handle") {
                        detectDragGestures(
                            onDragStart = { local ->
                                val coords = chipCoords?.takeIf { it.isAttached }
                                val winPos = coords?.localToWindow(local) ?: local
                                lastTopWinPos = winPos
                                updatedOnResizeStart(winPos, DragMode.RESIZE_TOP)
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val coords = chipCoords?.takeIf { it.isAttached }
                                if (coords != null) {
                                    val curWin = coords.localToWindow(change.position)
                                    val delta = curWin - lastTopWinPos
                                    lastTopWinPos = curWin
                                    updatedOnDragDelta(delta)
                                }
                            },
                            onDragEnd = { updatedOnDragEnd() },
                            onDragCancel = { updatedOnDragEnd() }
                        )
                    },
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    Modifier
                        .size(22.dp, 10.dp)
                        .shadow(2.dp, CircleShape)
                        .background(evtColor, CircleShape)
                        .border(1.5.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(Modifier.size(8.dp, 1.5.dp).background(Color.White, RoundedCornerShape(1.dp)))
                }
            }
        }

        if (showBottomHandle) {
            var lastBotWinPos by remember { mutableStateOf(Offset.Zero) }
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = 8.dp)
                    .fillMaxWidth()
                    .height(RESIZE_HANDLE_ZONE)
                    .zIndex(25f)
                    .pointerInput(task.id, "bottom_handle") {
                        detectDragGestures(
                            onDragStart = { local ->
                                val coords = chipCoords?.takeIf { it.isAttached }
                                val winPos = coords?.localToWindow(Offset(local.x, coords.size.height.toFloat() + local.y)) ?: local
                                lastBotWinPos = winPos
                                updatedOnResizeStart(winPos, DragMode.RESIZE_BOTTOM)
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val coords = chipCoords?.takeIf { it.isAttached }
                                if (coords != null) {
                                    val curWin = coords.localToWindow(Offset(change.position.x, coords.size.height.toFloat() + change.position.y))
                                    val delta = curWin - lastBotWinPos
                                    lastBotWinPos = curWin
                                    updatedOnDragDelta(delta)
                                }
                            },
                            onDragEnd = { updatedOnDragEnd() },
                            onDragCancel = { updatedOnDragEnd() }
                        )
                    },
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    Modifier
                        .size(22.dp, 10.dp)
                        .shadow(2.dp, CircleShape)
                        .background(evtColor, CircleShape)
                        .border(1.5.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(Modifier.size(8.dp, 1.5.dp).background(Color.White, RoundedCornerShape(1.dp)))
                }
            }
        }
    }
}

// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
// Right-Side Taskbar Drawer (Zero Subcomposition: Column + verticalScroll)
// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
@Composable
internal fun TaskDrawerPanel(
    tasks: List<Task>,
    goals: List<Goal>,
    dragState: DragState?,
    draggedGoal: Goal? = null,
    goalDragWinPos: Offset? = null,
    onGoalDragStateChange: (Goal?, Offset?) -> Unit = { _, _ -> },
    onCloseDrawer: () -> Unit,
    onAddTaskModal: () -> Unit,
    onQuickAddTask: (String) -> Unit,
    onAddGoal: (String, Long) -> Unit,
    onAddTaskToGoal: (Goal, String) -> Unit,
    onDeleteTask: (String) -> Unit,
    onTaskTap: (Task) -> Unit,
    onGoalTap: (Goal) -> Unit,
    onReorderGoal: (String, Int) -> Unit,
    onToggle: (String) -> Unit,
    onItemBounds: (String, Rect) -> Unit,
    onSectionBounds: (String, Rect) -> Unit,
    onMoveStart: (Task, Offset) -> Unit,
    onDragDelta: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isAddingGoal        by remember { mutableStateOf(false) }
    var newGoalTitle        by remember { mutableStateOf("") }
    var newGoalColor        by remember { mutableLongStateOf(PALETTE.first()) }
    var addingToGoalId      by remember { mutableStateOf<String?>(null) }
    var goalTaskText        by remember { mutableStateOf("") }
    var isAddingUnorgTask   by remember { mutableStateOf(false) }
    var unorgTaskText       by remember { mutableStateOf("") }

    val goalCardCoords      = remember { mutableStateMapOf<String, LayoutCoordinates>() }

    val localItemBoundsMap    = remember { mutableStateMapOf<String, Rect>() }
    val localSectionBoundsMap = remember { mutableStateMapOf<String, Rect>() }

    val goalFocusRequester      = remember { FocusRequester() }
    val goalTaskFocusRequester  = remember { FocusRequester() }
    val unorgTaskFocusRequester = remember { FocusRequester() }
    val haptic                  = LocalHapticFeedback.current

    val drawerScroll = rememberScrollState()

    LaunchedEffect(isAddingGoal) {
        if (isAddingGoal) {
            runCatching { goalFocusRequester.requestFocus() }
            delay(60)
            drawerScroll.animateScrollTo(drawerScroll.maxValue)
        }
    }

    LaunchedEffect(addingToGoalId) {
        if (addingToGoalId != null) {
            runCatching { goalTaskFocusRequester.requestFocus() }
            drawerScroll.animateScrollTo((drawerScroll.value + 350).coerceAtMost(drawerScroll.maxValue))
        }
    }

    LaunchedEffect(isAddingUnorgTask) {
        if (isAddingUnorgTask) {
            runCatching { unorgTaskFocusRequester.requestFocus() }
            drawerScroll.animateScrollTo((drawerScroll.value + 200).coerceAtMost(drawerScroll.maxValue))
        }
    }

    val goalIdSet = remember(goals) { goals.map { it.id }.toHashSet() }
    val unscheduled = remember(tasks) { tasks.filter { it.date == null } }
    val unorganisedTasks = remember(unscheduled, goalIdSet) {
        unscheduled.filter { it.goalId == null || it.goalId !in goalIdSet }
    }
    val density = LocalDensity.current
    var drawerListBounds by remember { mutableStateOf<Rect?>(null) }

    // ── Live drag preview plumbing ─────────────────────────────────────────
    // While a task is held we keep its real card mounted (as a zero-size ghost)
    // so its pointer-input gesture is never cancelled, and render the rest of
    // the list in its would-be order with a translucent placeholder under the
    // finger. This gives a real-time preview of the drop result.
    var draggedCardHeightPx by remember { mutableIntStateOf(0) }
    val isMoveDrag        = dragState?.mode == DragMode.MOVE
    val showGhost         = isMoveDrag && dragState?.fromDrawer == true
    val showPlaceholder   = isMoveDrag && dragState?.isOverDrawer == true
    val draggedTask       = if (showGhost || showPlaceholder) dragState?.task else null
    val draggingTaskId    = draggedTask?.id
    val previewSectionId  = if (showPlaceholder) dragState?.targetSectionId else null
    val previewInsertIdx  = dragState?.targetIndex
    val ghostOriginSection = if (showGhost) (draggedTask?.goalId ?: SECTION_UNORGANISED) else null
    val previewPlaceholderHeight = if (draggedCardHeightPx > 0) {
        with(density) { draggedCardHeightPx.toDp() }
    } else {
        54.dp
    }

    fun previewEntries(sectionId: String, sectionTasks: List<Task>): List<DrawerPreviewEntry> {
        val wantsPlaceholder = showPlaceholder && previewSectionId == sectionId
        val hasGhost = showGhost && ghostOriginSection == sectionId && draggedTask != null
        if (!wantsPlaceholder && !hasGhost) {
            return sectionTasks.map { DrawerPreviewEntry(task = it) }
        }
        val result = ArrayList<DrawerPreviewEntry>(sectionTasks.size + 1)
        var seen = 0
        var inserted = false
        for (t in sectionTasks) {
            if (wantsPlaceholder && !inserted && seen == (previewInsertIdx ?: Int.MAX_VALUE)) {
                result.add(DrawerPreviewEntry(isPlaceholder = true))
                inserted = true
            }
            if (hasGhost && t.id == draggingTaskId) {
                result.add(DrawerPreviewEntry(task = t, isGhost = true))
            } else {
                result.add(DrawerPreviewEntry(task = t))
                seen++
            }
        }
        if (wantsPlaceholder && !inserted) {
            result.add(DrawerPreviewEntry(isPlaceholder = true))
        }
        return result
    }

    // ── Stable container-level gesture ─────────────────────────────────────
    // The long-press + drag gesture lives on this stable panel node (NOT on the
    // individual cards). The cards are freely re-ordered/recomposed for the live
    // preview without ever disposing the pointer-input coroutine that drives the
    // gesture. We identify the grabbed card from its last measured bounds.
    var panelCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val tasksState by rememberUpdatedState(tasks)
    val onMoveStartState by rememberUpdatedState(onMoveStart)
    val onDragDeltaState by rememberUpdatedState(onDragDelta)
    val onDragEndState by rememberUpdatedState(onDragEnd)
    val onTaskTapState by rememberUpdatedState(onTaskTap)

    val isDraggingInDrawer = dragState?.mode == DragMode.MOVE && dragState.isOverDrawer
    LaunchedEffect(isDraggingInDrawer) {
        if (isDraggingInDrawer) {
            val edgeZonePx = with(density) { 44.dp.toPx() }
            val maxSpeedPx = with(density) { 9.dp.toPx() }
            while (true) {
                delay(24)
                val current = dragState ?: break
                if (!current.isOverDrawer) break
                val bounds = drawerListBounds ?: continue
                val wy = current.windowPos.y
                if (wy in bounds.top..(bounds.top + edgeZonePx) && drawerScroll.value > 0) {
                    val ratio = 1f - ((wy - bounds.top) / edgeZonePx).coerceIn(0f, 1f)
                    drawerScroll.scrollBy(-maxSpeedPx * ratio)
                } else if (wy in (bounds.bottom - edgeZonePx)..bounds.bottom && drawerScroll.value < drawerScroll.maxValue) {
                    val ratio = 1f - ((bounds.bottom - wy) / edgeZonePx).coerceIn(0f, 1f)
                    drawerScroll.scrollBy(maxSpeedPx * ratio)
                }
            }
        }
    }

    val quickAddTextStyle = TextStyle(
        fontSize = 14.sp,
        lineHeight = 18.sp,
        color = TextPrimary,
        platformStyle = PlatformTextStyle(includeFontPadding = false)
    )

    Surface(
        modifier = modifier
            .width(DRAWER_WIDTH)
            .fillMaxHeight()
            .imePadding(),
        color = CardWhite,
        shadowElevation = 16.dp,
        shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .onGloballyPositioned { panelCoords = it }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        // Child controls (checkbox/delete/plus/text fields) consume the
                        // down themselves; never start a card gesture from them.
                        if (down.isConsumed) return@awaitEachGesture
                        val coords = panelCoords?.takeIf { it.isAttached } ?: return@awaitEachGesture
                        val winDown = coords.localToWindow(down.position)
                        val hitTask = tasksState.firstOrNull { t ->
                            t.date == null && localItemBoundsMap[t.id]?.contains(winDown) == true
                        } ?: return@awaitEachGesture

                        val downPos = down.position
                        val holdSlop = viewConfiguration.touchSlop * 1.4f
                        var latestPos = downPos

                        // null -> hold completed (grab). true -> tap. false -> moved early.
                        val early: Boolean? = withTimeoutOrNull(HOLD_DURATION_MS) {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                    ?: return@withTimeoutOrNull false
                                if (!change.pressed) {
                                    change.consume()
                                    return@withTimeoutOrNull true
                                }
                                latestPos = change.position
                                if ((change.position - downPos).getDistance() > holdSlop) {
                                    return@withTimeoutOrNull false
                                }
                            }
                            @Suppress("UNREACHABLE_CODE")
                            false
                        }

                        when (early) {
                            true -> onTaskTapState(hitTask)
                            null -> {
                                draggedCardHeightPx =
                                    localItemBoundsMap[hitTask.id]?.height?.toInt() ?: 0
                                var lastWin = coords.localToWindow(latestPos)
                                onMoveStartState(hitTask, lastWin)
                                try {
                                    while (true) {
                                        // Initial pass: consume before the inner list scroll
                                        // sees the move, so the drawer never scrolls mid-drag.
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!change.pressed) {
                                            change.consume()
                                            break
                                        }
                                        change.consume()
                                        val cur = (panelCoords?.takeIf { it.isAttached } ?: coords)
                                            .localToWindow(change.position)
                                        val delta = cur - lastWin
                                        lastWin = cur
                                        if (delta != Offset.Zero) {
                                            onDragDeltaState(delta)
                                        }
                                    }
                                } finally {
                                    onDragEndState()
                                }
                            }
                            else -> Unit
                        }
                    }
                }
        ) {
            Column(Modifier.fillMaxSize()) {
                // ── Minimal Header (Top Right + Button Removed) ─────────────────────────
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 12.dp, top = 16.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Tasks",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(
                        onClick = onCloseDrawer,
                        modifier = Modifier.size(32.dp)
                    ) {
                        CloseIcon(tint = TextSecondary, modifier = Modifier.size(16.dp))
                    }
                }

                // ── Scrollable Body: Goal Adder + Sections (Everything Scrolls Smoothly) ──
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .onGloballyPositioned { drawerListBounds = it.boundsInWindow() }
                        .verticalScroll(drawerScroll, enabled = dragState == null)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    // 1. Unorganised Section (Always at the top)
                    val isOverUnorganised = isDraggingInDrawer && dragState?.targetSectionId == SECTION_UNORGANISED
                    var lastUnorgBounds by remember { mutableStateOf<Rect?>(null) }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned {
                                val b = it.boundsInWindow()
                                if (b != lastUnorgBounds) {
                                    lastUnorgBounds = b
                                    localSectionBoundsMap[SECTION_UNORGANISED] = b
                                    onSectionBounds(SECTION_UNORGANISED, b)
                                }
                            }
                    ) {
                        // Unorganised box label with plus button to add task directly to Unorganised
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isOverUnorganised) BrandPrimary.copy(alpha = 0.28f) else Color(0xFFF1F5F9),
                                    RoundedCornerShape(10.dp)
                                )
                                .border(
                                    width = if (isOverUnorganised) 2.2.dp else 1.dp,
                                    color = if (isOverUnorganised) BrandPrimary else BorderSubtle,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .padding(start = 10.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier
                                    .size(8.dp)
                                    .background(TextSecondary, CircleShape)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Unorganised",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (unorganisedTasks.isNotEmpty()) {
                                Text(
                                    text = unorganisedTasks.size.toString(),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(end = 6.dp)
                                )
                            }
                            Box(
                                Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(Color.Black.copy(alpha = 0.08f), RoundedCornerShape(7.dp))
                                    .clickable {
                                        if (isAddingUnorgTask) {
                                            if (unorgTaskText.isNotBlank()) {
                                                onQuickAddTask(unorgTaskText.trim())
                                                unorgTaskText = ""
                                            } else {
                                                isAddingUnorgTask = false
                                            }
                                        } else {
                                            unorgTaskText = ""
                                            isAddingUnorgTask = true
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                PlusIcon(tint = TextSecondary, modifier = Modifier.size(14.dp))
                            }
                        }

                        // Inline quick-add task directly to Unorganised when + is tapped
                        if (isAddingUnorgTask) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(38.dp)
                                    .background(BgSurface, RoundedCornerShape(10.dp))
                                    .border(1.2.dp, BrandPrimary.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BasicTextField(
                                    value = unorgTaskText,
                                    onValueChange = { unorgTaskText = it },
                                    singleLine = true,
                                    textStyle = quickAddTextStyle.copy(fontSize = 13.sp),
                                    cursorBrush = SolidColor(BrandPrimary),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            if (unorgTaskText.isNotBlank()) {
                                                onQuickAddTask(unorgTaskText.trim())
                                                unorgTaskText = ""
                                                isAddingUnorgTask = false
                                            }
                                        }
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .focusRequester(unorgTaskFocusRequester),
                                    decorationBox = { inner ->
                                        Box(
                                            contentAlignment = Alignment.CenterStart,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            if (unorgTaskText.isEmpty()) {
                                                Text(
                                                    text = "Add task to Unorganised…",
                                                    style = quickAddTextStyle.copy(fontSize = 13.sp, color = TextMuted),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            inner()
                                        }
                                    }
                                )
                                if (unorgTaskText.isNotBlank()) {
                                    Spacer(Modifier.width(6.dp))
                                    Box(
                                        Modifier
                                            .size(22.dp)
                                            .background(BrandPrimary, CircleShape)
                                            .clickable {
                                                onQuickAddTask(unorgTaskText.trim())
                                                unorgTaskText = ""
                                                isAddingUnorgTask = false
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        PlusIcon(tint = Color.White, modifier = Modifier.size(12.dp))
                                    }
                                }
                                Spacer(Modifier.width(4.dp))
                                Box(
                                    Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            unorgTaskText = ""
                                            isAddingUnorgTask = false
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    CloseIcon(tint = TextSecondary, modifier = Modifier.size(11.dp))
                                }
                            }
                        }

                        val unorgEntries = previewEntries(SECTION_UNORGANISED, unorganisedTasks)

                        if (unorgEntries.isNotEmpty()) {
                            unorgEntries.forEach { entry ->
                                val task = entry.task
                                if (entry.isPlaceholder) {
                                    if (draggedTask != null) {
                                        DragPlaceholderCard(
                                            task   = draggedTask,
                                            height = previewPlaceholderHeight
                                        )
                                    }
                                } else if (task != null) {
                                    // Ghost and normal states share the same keyed call site so
                                    // the active pointer-input gesture is never recreated.
                                    key(task.id) {
                                        DrawerCardSlot(isGhost = entry.isGhost) {
                                            DrawerTaskCard(
                                                task        = task,
                                                isDragging  = (draggingTaskId == task.id),
                                                onDelete    = { onDeleteTask(task.id) },
                                                onToggle    = { onToggle(task.id) },
                                                onBounds    = { rect ->
                                                    localItemBoundsMap[task.id] = rect
                                                    onItemBounds(task.id, rect)
                                                },
                                                modifier    = Modifier.alpha(if (entry.isGhost) 0f else 1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = BorderSubtle)

                    // 2. Goal Sections (Rearrangeable by hold & drag with live preview)
                    val otherGoalsList = remember(goals, draggedGoal?.id) {
                        goals.filter { it.id != draggedGoal?.id }
                    }
                    val hoverGoalIdx = remember(goalDragWinPos, otherGoalsList, localSectionBoundsMap) {
                        if (draggedGoal == null || goalDragWinPos == null) -1
                        else {
                            var found = otherGoalsList.size
                            for ((idx, g) in otherGoalsList.withIndex()) {
                                val b = localSectionBoundsMap[g.id] ?: continue
                                val midY = (b.top + b.bottom) * 0.5f
                                if (goalDragWinPos!!.y < midY) {
                                    found = idx
                                    break
                                }
                            }
                            found
                        }
                    }

                    val displayGoals = remember(goals, draggedGoal, hoverGoalIdx) {
                        if (draggedGoal == null || hoverGoalIdx == -1) {
                            goals
                        } else {
                            val list = goals.filter { it.id != draggedGoal!!.id }.toMutableList()
                            val insertPos = hoverGoalIdx.coerceIn(0, list.size)
                            list.add(insertPos, draggedGoal!!)
                            list
                        }
                    }

                    displayGoals.forEach { goal ->
                        val isBeingDragged = goal.id == draggedGoal?.id
                        key(goal.id) {
                            val goalColor = Color(goal.color)
                            val goalTasks = remember(unscheduled, goal.id) {
                                unscheduled.filter { it.goalId == goal.id }
                            }
                            val isOverGoal = isDraggingInDrawer && dragState?.targetSectionId == goal.id
                            var lastGoalBounds by remember { mutableStateOf<Rect?>(null) }

                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        alpha = if (isBeingDragged) 0.35f else 1f
                                    }
                                    .onGloballyPositioned {
                                        val b = it.boundsInWindow()
                                        if (b != lastGoalBounds) {
                                            lastGoalBounds = b
                                            localSectionBoundsMap[goal.id] = b
                                            onSectionBounds(goal.id, b)
                                        }
                                    }
                            ) {
                                // Goal box label with hold-and-drag gesture to reorder goals
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onGloballyPositioned { coords ->
                                            goalCardCoords[goal.id] = coords
                                        }
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            goalColor.copy(alpha = if (isOverGoal) 0.35f else 0.11f),
                                            RoundedCornerShape(10.dp)
                                        )
                                        .border(
                                            width = if (isOverGoal) 2.2.dp else 1.dp,
                                            color = goalColor.copy(alpha = if (isOverGoal) 1f else 0.42f),
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .pointerInput(goal.id) {
                                            awaitEachGesture {
                                                val down = awaitFirstDown(requireUnconsumed = true)
                                                val downPos = down.position
                                                val holdSlop = viewConfiguration.touchSlop * 1.4f
                                                var latestPos = downPos
                                                var exceededSlopBeforeHold = false

                                                val releasedOrMovedEarly = withTimeoutOrNull(300L) {
                                                    while (true) {
                                                        val event = awaitPointerEvent()
                                                        val change = event.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull false
                                                        if (change.isConsumed) {
                                                            exceededSlopBeforeHold = true
                                                            return@withTimeoutOrNull false
                                                        }
                                                        if (!change.pressed) {
                                                            change.consume()
                                                            return@withTimeoutOrNull true
                                                        }
                                                        latestPos = change.position
                                                        if ((change.position - downPos).getDistance() > holdSlop) {
                                                            exceededSlopBeforeHold = true
                                                            return@withTimeoutOrNull false
                                                        }
                                                    }
                                                    @Suppress("UNREACHABLE_CODE")
                                                    false
                                                }

                                                if (releasedOrMovedEarly == true) {
                                                    onGoalTap(goal)
                                                } else if (releasedOrMovedEarly == null && !exceededSlopBeforeHold) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    val coords = goalCardCoords[goal.id]?.takeIf { it.isAttached }
                                                    var lastWinPos = coords?.localToWindow(latestPos) ?: latestPos
                                                    onGoalDragStateChange(goal, lastWinPos)

                                                    try {
                                                        while (true) {
                                                            val event = awaitPointerEvent()
                                                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                                            if (!change.pressed) {
                                                                change.consume()
                                                                break
                                                            }
                                                            change.consume()
                                                            val curCoords = goalCardCoords[goal.id]?.takeIf { it.isAttached }
                                                            val curWin = curCoords?.localToWindow(change.position) ?: (lastWinPos + change.positionChange())
                                                            lastWinPos = curWin
                                                            onGoalDragStateChange(goal, curWin)
                                                        }
                                                    } finally {
                                                        val currentOther = goals.filter { it.id != goal.id }
                                                        var targetIdx = currentOther.size
                                                        for ((idx, g) in currentOther.withIndex()) {
                                                            val b = localSectionBoundsMap[g.id] ?: continue
                                                            val midY = (b.top + b.bottom) * 0.5f
                                                            if (lastWinPos.y < midY) {
                                                                targetIdx = idx
                                                                break
                                                            }
                                                        }
                                                        onReorderGoal(goal.id, targetIdx)
                                                        onGoalDragStateChange(null, null)
                                                    }
                                                }
                                            }
                                        }
                                        .padding(start = 10.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        Modifier
                                            .size(9.dp)
                                            .background(goalColor, CircleShape)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = goal.title,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (goalTasks.isNotEmpty()) {
                                        Text(
                                            text = goalTasks.size.toString(),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = goalColor,
                                            modifier = Modifier.padding(end = 6.dp)
                                        )
                                    }
                                    // Plus button on the right of each goal box label to add task directly to that goal
                                    Box(
                                        Modifier
                                            .size(26.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(goalColor.copy(alpha = 0.16f), RoundedCornerShape(7.dp))
                                            .clickable {
                                                if (addingToGoalId == goal.id) {
                                                    if (goalTaskText.isNotBlank()) {
                                                        onAddTaskToGoal(goal, goalTaskText.trim())
                                                        goalTaskText = ""
                                                    } else {
                                                        addingToGoalId = null
                                                    }
                                                } else {
                                                    goalTaskText = ""
                                                    addingToGoalId = goal.id
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        PlusIcon(tint = goalColor, modifier = Modifier.size(14.dp))
                                    }
                                }

                                // Inline quick-add task directly to this goal when + is tapped
                                if (addingToGoalId == goal.id) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(38.dp)
                                            .background(BgSurface, RoundedCornerShape(10.dp))
                                            .border(1.2.dp, goalColor.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                                            .padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        BasicTextField(
                                            value = goalTaskText,
                                            onValueChange = { goalTaskText = it },
                                            singleLine = true,
                                            textStyle = quickAddTextStyle.copy(fontSize = 13.sp),
                                            cursorBrush = SolidColor(goalColor),
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                            keyboardActions = KeyboardActions(
                                                onDone = {
                                                    if (goalTaskText.isNotBlank()) {
                                                        onAddTaskToGoal(goal, goalTaskText.trim())
                                                        goalTaskText = ""
                                                        addingToGoalId = null
                                                    }
                                                }
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .focusRequester(goalTaskFocusRequester),
                                            decorationBox = { inner ->
                                                Box(
                                                    contentAlignment = Alignment.CenterStart,
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    if (goalTaskText.isEmpty()) {
                                                        Text(
                                                            text = "Add task to ${goal.title}…",
                                                            style = quickAddTextStyle.copy(fontSize = 13.sp, color = TextMuted),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    inner()
                                                }
                                            }
                                        )
                                        if (goalTaskText.isNotBlank()) {
                                            Spacer(Modifier.width(6.dp))
                                            Box(
                                                Modifier
                                                    .size(22.dp)
                                                    .background(goalColor, CircleShape)
                                                    .clickable {
                                                        onAddTaskToGoal(goal, goalTaskText.trim())
                                                        goalTaskText = ""
                                                        addingToGoalId = null
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                PlusIcon(tint = Color.White, modifier = Modifier.size(12.dp))
                                            }
                                        }
                                        Spacer(Modifier.width(4.dp))
                                        Box(
                                            Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .clickable {
                                                    goalTaskText = ""
                                                    addingToGoalId = null
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CloseIcon(tint = TextSecondary, modifier = Modifier.size(11.dp))
                                        }
                                    }
                                }

                                val goalEntries = previewEntries(goal.id, goalTasks)

                                goalEntries.forEach { entry ->
                                    val task = entry.task
                                    if (entry.isPlaceholder) {
                                        if (draggedTask != null) {
                                            DragPlaceholderCard(
                                                task   = draggedTask,
                                                height = previewPlaceholderHeight
                                            )
                                        }
                                    } else if (task != null) {
                                        // Ghost and normal states share the same keyed call site so
                                        // the active pointer-input gesture is never recreated.
                                        key(task.id) {
                                            DrawerCardSlot(isGhost = entry.isGhost) {
                                                DrawerTaskCard(
                                                    task        = task,
                                                    isDragging  = (draggingTaskId == task.id),
                                                    onDelete    = { onDeleteTask(task.id) },
                                                    onToggle    = { onToggle(task.id) },
                                                    onBounds    = { rect ->
                                                        localItemBoundsMap[task.id] = rect
                                                        onItemBounds(task.id, rect)
                                                    },
                                                    modifier    = Modifier.alpha(if (entry.isGhost) 0f else 1f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ── Goal Adder Below Lowest Goal (Left-Aligned Plus Button) ──
                    if (!isAddingGoal) {
                        Box(
                            Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(BgSurface, RoundedCornerShape(9.dp))
                                .border(1.dp, BorderSubtle, RoundedCornerShape(9.dp))
                                .clickable {
                                    newGoalTitle = ""
                                    newGoalColor = PALETTE.first()
                                    isAddingGoal = true
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            PlusIcon(tint = TextSecondary, modifier = Modifier.size(15.dp))
                        }
                    } else {
                        val selectedGoalColor = Color(newGoalColor)
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .background(BgSurface, RoundedCornerShape(12.dp))
                                .border(
                                    1.dp,
                                    selectedGoalColor.copy(alpha = 0.6f),
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    Modifier
                                        .size(10.dp)
                                        .background(selectedGoalColor, CircleShape)
                                )
                                Spacer(Modifier.width(8.dp))
                                BasicTextField(
                                    value = newGoalTitle,
                                    onValueChange = { newGoalTitle = it },
                                    singleLine = true,
                                    textStyle = quickAddTextStyle,
                                    cursorBrush = SolidColor(selectedGoalColor),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            if (newGoalTitle.isNotBlank()) {
                                                onAddGoal(newGoalTitle.trim(), newGoalColor)
                                                newGoalTitle = ""
                                                newGoalColor = PALETTE.first()
                                                isAddingGoal = false
                                            }
                                        }
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .focusRequester(goalFocusRequester),
                                    decorationBox = { innerTextField ->
                                        Box(
                                            contentAlignment = Alignment.CenterStart,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            if (newGoalTitle.isEmpty()) {
                                                Text(
                                                    text = "Add a goal…",
                                                    style = quickAddTextStyle.copy(color = TextMuted)
                                                )
                                            }
                                            innerTextField()
                                        }
                                    }
                                )
                                Spacer(Modifier.width(8.dp))
                                Box(
                                    Modifier
                                        .size(24.dp)
                                        .background(
                                            if (newGoalTitle.isNotBlank()) selectedGoalColor else selectedGoalColor.copy(alpha = 0.18f),
                                            CircleShape
                                        )
                                        .clickable {
                                            if (newGoalTitle.isNotBlank()) {
                                                onAddGoal(newGoalTitle.trim(), newGoalColor)
                                                newGoalTitle = ""
                                                newGoalColor = PALETTE.first()
                                                isAddingGoal = false
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    PlusIcon(
                                        tint = if (newGoalTitle.isNotBlank()) Color.White else selectedGoalColor,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }

                            Spacer(Modifier.height(8.dp))
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PALETTE.forEach { c ->
                                        val isSelected = c == newGoalColor
                                        Box(
                                            Modifier
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(Color(c), CircleShape)
                                                .then(
                                                    if (isSelected) Modifier.border(2.dp, TextPrimary, CircleShape)
                                                    else Modifier
                                                )
                                                .clickable { newGoalColor = c }
                                        )
                                    }
                                }
                                Box(
                                    Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            isAddingGoal = false
                                            newGoalTitle = ""
                                            newGoalColor = PALETTE.first()
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    CloseIcon(tint = TextSecondary, modifier = Modifier.size(11.dp))
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(180.dp))
                }
            }
        }
    }
}

@Composable
private fun DrawerCardSlot(
    isGhost: Boolean,
    content: @Composable () -> Unit
) {
    Layout(content = content) { measurables, constraints ->
        // Measure the card normally (keeping its real size for pointer input and
        // bounds) but report zero height while it is a ghost so the list closes
        // the gap. The card node itself is never shrunk or reparented.
        val placeable = measurables.first().measure(constraints.copy(minHeight = 0))
        val reportedHeight = if (isGhost) 0 else placeable.height
        layout(placeable.width, reportedHeight) {
            placeable.place(0, 0)
        }
    }
}

@Composable
private fun DragPlaceholderCard(
    task: Task,
    height: Dp,
    modifier: Modifier = Modifier
) {
    val c = Color(task.color)
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .alpha(0.6f)
            .clip(RoundedCornerShape(12.dp))
            .background(c.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
            .border(1.5.dp, c.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .padding(horizontal = 13.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).background(c, CircleShape))
            Spacer(Modifier.width(9.dp))
            Text(
                text = task.title,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary.copy(alpha = 0.75f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DrawerTaskCard(
    task: Task,
    isDragging: Boolean,
    onDelete: () -> Unit,
    onToggle: () -> Unit,
    onBounds: (Rect) -> Unit,
    modifier: Modifier = Modifier
) {
    val taskColor = Color(task.color)
    var lastCardBounds by remember { mutableStateOf<Rect?>(null) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (isDragging) 0.3f else 1f)
            .clip(RoundedCornerShape(12.dp))
            .background(BgSurface, RoundedCornerShape(12.dp))
            .border(
                width = 1.dp,
                color = if (isDragging) taskColor else BorderSubtle,
                shape = RoundedCornerShape(12.dp)
            )
            .onGloballyPositioned {
                val b = it.boundsInWindow()
                if (b != lastCardBounds) {
                    lastCardBounds = b
                    onBounds(b)
                }
            }
            .padding(start = 10.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Complete checkbox
        Box(
            Modifier
                .size(20.dp)
                .clip(CircleShape)
                .border(1.8.dp, taskColor, CircleShape)
                .background(if (task.isCompleted) taskColor else Color.Transparent, CircleShape)
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) { onToggle() },
            contentAlignment = Alignment.Center
        ) {
            if (task.isCompleted) {
                CheckIcon(tint = Color.White, modifier = Modifier.size(12.dp))
            }
        }

        Spacer(Modifier.width(10.dp))

        // Task Title & subtle duration
        Column(Modifier.weight(1f)) {
            Text(
                text = task.title,
                fontSize = 13.5.sp,
                color = if (task.isCompleted) TextMuted else TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
                fontWeight = FontWeight.Medium
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${task.durationMinutes}m",
                    fontSize = 10.5.sp,
                    color = TextSecondary
                )
                if (task.repeat.isRepeating) {
                    Spacer(Modifier.width(5.dp))
                    RepeatIcon(tint = TextSecondary, modifier = Modifier.size(9.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = task.repeat.shortLabel(),
                        fontSize = 10.5.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Delete button
        IconButton(
            onClick = onDelete,
            modifier = Modifier.size(26.dp)
        ) {
            CloseIcon(tint = TextMuted, modifier = Modifier.size(12.dp))
        }
    }
}

// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
// Minimal, Unified Task Properties & Edit Bottom Sheet
// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MinimalTaskSheet(
    task: Task,
    goals: List<Goal> = emptyList(),
    occurrenceDate: LocalDate?,
    initialCompleted: Boolean,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (title: String, desc: String, color: Long, duration: Int, isCompleted: Boolean, repeat: RepeatRule) -> Unit,
    onUnschedule: () -> Unit,
    onDelete: () -> Unit
) {
    val sheetState  = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title       by remember(task.id) { mutableStateOf(task.title) }
    var desc        by remember(task.id) { mutableStateOf(task.description) }
    var color       by remember(task.id, task.color) { mutableLongStateOf(task.color) }
    var duration    by remember(task.id) { mutableIntStateOf(task.durationMinutes) }
    var isCompleted by remember(task.id) { mutableStateOf(initialCompleted) }
    var repeat      by remember(task.id) { mutableStateOf(task.repeat) }

    val activeColor = Color(color)
    val sheetSelectionColors = remember(color) {
        TextSelectionColors(
            handleColor = activeColor,
            backgroundColor = activeColor.copy(alpha = 0.32f)
        )
    }

    ModalBottomSheet(
        onDismissRequest = {
            if (!isNew && title.isNotBlank()) {
                onSave(title.trim(), desc.trim(), color, duration, isCompleted, repeat)
            } else {
                onDismiss()
            }
        },
        sheetState = sheetState,
        containerColor = CardWhite,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        dragHandle = {
            Box(Modifier.padding(top = 10.dp, bottom = 4.dp)) {
                Box(Modifier.size(36.dp, 4.dp).background(BorderSubtle, RoundedCornerShape(2.dp)))
            }
        }
    ) {
        CompositionLocalProvider(LocalTextSelectionColors provides sheetSelectionColors) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                val titleTextStyle = TextStyle(
                    fontSize = 19.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    textDecoration = if (isCompleted) TextDecoration.LineThrough else null,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                )
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isNew) {
                        Box(
                            Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .border(2.dp, activeColor, CircleShape)
                                .background(if (isCompleted) activeColor else Color.Transparent, CircleShape)
                                .clickable { isCompleted = !isCompleted },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isCompleted) {
                                CheckIcon(tint = Color.White, modifier = Modifier.size(13.dp))
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                    }

                    BasicTextField(
                        value = title,
                        onValueChange = { title = it },
                        singleLine = true,
                        textStyle = titleTextStyle,
                        cursorBrush = SolidColor(activeColor),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            Box(
                                contentAlignment = Alignment.CenterStart,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (title.isEmpty()) {
                                    Text(
                                        text = "Task title",
                                        style = titleTextStyle.copy(color = TextMuted)
                                    )
                                }
                                inner()
                            }
                        }
                    )

                    if (!isNew) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.size(34.dp)
                        ) {
                            TrashIcon(tint = TextSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // ── Schedule Pill (if scheduled on calendar) ────────────────
                val shownDate = occurrenceDate ?: task.date
                if (shownDate != null && task.time != null) {
                    Spacer(Modifier.height(10.dp))
                    val endTime = task.time.plusMinutes(duration.toLong())
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(BgSurface, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            "${shownDate.format(FMT_DAY_DATE)} · ${task.time.format(FMT_TIME_AMPM)} – ${endTime.format(FMT_TIME_AMPM)}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "Unschedule",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = activeColor,
                            modifier = Modifier.clickable { onUnschedule() }
                        )
                    }
                }

                // ── Goal Badge (shows Goal the task belongs to) ─────────────
                val currentGoal = goals.find { it.id == task.goalId }
                if (currentGoal != null) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(Color(currentGoal.color).copy(alpha = 0.12f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Box(
                            Modifier
                                .size(8.dp)
                                .background(Color(currentGoal.color), CircleShape)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = currentGoal.title,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(currentGoal.color)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // ── Minimal Notes Input ─────────────────────────────────────
                val notesStyle = TextStyle(
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                    color = TextPrimary,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                )
                BasicTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    maxLines = 3,
                    textStyle = notesStyle,
                    cursorBrush = SolidColor(activeColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BgSurface, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    decorationBox = { inner ->
                        Box(
                            contentAlignment = Alignment.TopStart,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (desc.isEmpty()) {
                                Text("Add notes…", style = notesStyle.copy(color = TextMuted))
                            }
                            inner()
                        }
                    }
                )

                Spacer(Modifier.height(16.dp))

                // ── Compact Duration Pills ──────────────────────────────────
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(15, 30, 45, 60, 90, 120).forEach { mins ->
                        val selected = duration == mins
                        Box(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) activeColor else BgSurface)
                                .clickable { duration = mins }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (mins >= 60 && mins % 60 == 0) "${mins / 60}h" else "${mins}m",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) Color.White else TextSecondary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // ── Repeat Rules ────────────────────────────────────────────
                Text(
                    "Repeat",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextMuted
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RepeatChip(
                        label = "Never",
                        selected = repeat.frequency == RepeatFrequency.NONE,
                        accent = activeColor
                    ) { repeat = RepeatRule.Never }

                    RepeatChip(
                        label = "Daily",
                        selected = repeat.frequency == RepeatFrequency.DAILY,
                        accent = activeColor
                    ) { repeat = RepeatRule(RepeatFrequency.DAILY) }

                    RepeatChip(
                        label = "Weekly",
                        selected = repeat.frequency == RepeatFrequency.WEEKLY && repeat.daysOfWeek.isEmpty(),
                        accent = activeColor
                    ) { repeat = RepeatRule(RepeatFrequency.WEEKLY) }

                    RepeatChip(
                        label = "Monthly",
                        selected = repeat.frequency == RepeatFrequency.MONTHLY,
                        accent = activeColor
                    ) { repeat = RepeatRule(RepeatFrequency.MONTHLY) }

                    RepeatChip(
                        label = "Yearly",
                        selected = repeat.frequency == RepeatFrequency.YEARLY,
                        accent = activeColor
                    ) { repeat = RepeatRule(RepeatFrequency.YEARLY) }

                    RepeatChip(
                        label = "Custom",
                        selected = repeat.isCustomWeekly,
                        accent = activeColor
                    ) {
                        val seedDay = (occurrenceDate ?: task.date)?.dayOfWeek ?: LocalDate.now().dayOfWeek
                        val days = repeat.daysOfWeek.ifEmpty { setOf(seedDay) }
                        repeat = RepeatRule(RepeatFrequency.WEEKLY, 1, days)
                    }
                }

                if (repeat.isCustomWeekly) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Repeat every week on",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        DayOfWeek.entries.forEach { day ->
                            val selected = day in repeat.daysOfWeek
                            RepeatChip(
                                label = day.name.lowercase().take(3).replaceFirstChar { it.uppercase() },
                                selected = selected,
                                accent = activeColor
                            ) {
                                if (selected && repeat.daysOfWeek.size == 1) return@RepeatChip
                                val next = if (selected) repeat.daysOfWeek - day else repeat.daysOfWeek + day
                                repeat = repeat.copy(frequency = RepeatFrequency.WEEKLY, daysOfWeek = next)
                            }
                        }
                    }
                }

                if (repeat.isRepeating) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RepeatIcon(tint = activeColor, modifier = Modifier.size(11.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            repeat.label(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                // ── Color Dots + Save Button Row ────────────────────────────
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        PALETTE.forEach { c ->
                            val selected = c == color
                            Box(
                                Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color(c), CircleShape)
                                    .then(
                                        if (selected) Modifier.border(2.dp, TextPrimary, CircleShape)
                                        else Modifier
                                    )
                                    .clickable { color = c }
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val finalTitle = title.trim().ifEmpty { "New Task" }
                            val finalRepeat = when {
                                repeat.frequency == RepeatFrequency.NONE -> RepeatRule.Never
                                repeat.frequency != RepeatFrequency.WEEKLY ->
                                    repeat.copy(interval = 1, daysOfWeek = emptySet())
                                else -> repeat.copy(interval = 1)
                            }
                            onSave(finalTitle, desc.trim(), color, duration, isCompleted, finalRepeat)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = activeColor,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text(
                            if (isNew) "Add" else "Save",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
// Repeat Controls
// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
@Composable
private fun RepeatChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Box(
        Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) accent else BgSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Color.White else TextSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun TaskActionButton(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = color,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MinimalGoalSheet(
    goal: Goal,
    taskCount: Int,
    onDismiss: () -> Unit,
    onSave: (goalId: String, title: String, color: Long) -> Unit,
    onDelete: () -> Unit
) {
    val sheetState  = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title       by remember(goal.id) { mutableStateOf(goal.title) }
    var color       by remember(goal.id, goal.color) { mutableLongStateOf(goal.color) }

    val activeColor = Color(color)
    val sheetSelectionColors = remember(color) {
        TextSelectionColors(
            handleColor = activeColor,
            backgroundColor = activeColor.copy(alpha = 0.32f)
        )
    }

    ModalBottomSheet(
        onDismissRequest = {
            if (title.isNotBlank()) {
                onSave(goal.id, title.trim(), color)
            } else {
                onDismiss()
            }
        },
        sheetState = sheetState,
        containerColor = CardWhite,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        dragHandle = {
            Box(Modifier.padding(top = 10.dp, bottom = 4.dp)) {
                Box(Modifier.size(36.dp, 4.dp).background(BorderSubtle, RoundedCornerShape(2.dp)))
            }
        }
    ) {
        CompositionLocalProvider(LocalTextSelectionColors provides sheetSelectionColors) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                val titleTextStyle = TextStyle(
                    fontSize = 19.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                )
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(16.dp)
                            .background(activeColor, CircleShape)
                    )
                    Spacer(Modifier.width(12.dp))

                    BasicTextField(
                        value = title,
                        onValueChange = { title = it },
                        singleLine = true,
                        textStyle = titleTextStyle,
                        cursorBrush = SolidColor(activeColor),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            Box(
                                contentAlignment = Alignment.CenterStart,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (title.isEmpty()) {
                                    Text(
                                        text = "Goal title",
                                        style = titleTextStyle.copy(color = TextMuted)
                                    )
                                }
                                inner()
                            }
                        }
                    )
                }

                Spacer(Modifier.height(14.dp))

                // ── Info pill showing task count ────────────────────────────
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(BgSurface, RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Box(
                        Modifier
                            .size(6.dp)
                            .background(activeColor, CircleShape)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "$taskCount ${if (taskCount == 1) "task" else "tasks"} associated with this goal",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextSecondary
                    )
                }

                Spacer(Modifier.height(18.dp))

                // ── Color Palette Selector ─────────────────────────────────
                Text(
                    "Goal Color",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextMuted
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PALETTE.forEach { c ->
                        val isSelected = c == color
                        Box(
                            Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(c), CircleShape)
                                .then(
                                    if (isSelected) Modifier.border(2.5.dp, TextPrimary, CircleShape)
                                    else Modifier
                                )
                                .clickable { color = c }
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))

                // ── Action Buttons (Save & Delete) ─────────────────────────
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Delete Goal Button
                    Box(
                        Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(DangerRed.copy(alpha = 0.1f))
                            .border(1.dp, DangerRed.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                            .clickable { onDelete() },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TrashIcon(tint = DangerRed, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "Delete Goal",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = DangerRed
                            )
                        }
                    }

                    // Save / Done Button
                    Box(
                        Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (title.isNotBlank()) activeColor else activeColor.copy(alpha = 0.4f))
                            .clickable(enabled = title.isNotBlank()) {
                                onSave(goal.id, title.trim(), color)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Save Goal",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeleteRepeatDialog(
    onDeleteThis: () -> Unit,
    onDeleteFollowing: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = CardWhite,
            tonalElevation = 0.dp
        ) {
            Column(
                Modifier
                    .widthIn(max = 340.dp)
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Text(
                    "Delete repeating task",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "This task repeats. Do you want to delete only this occurrence, or this and all following occurrences?",
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = TextSecondary
                )
                Spacer(Modifier.height(14.dp))
                DeleteDialogOption("This task only", TextPrimary, onDeleteThis)
                DeleteDialogOption("This and following tasks", DangerRed, onDeleteFollowing)
                Spacer(Modifier.height(2.dp))
                DeleteDialogOption("Cancel", TextMuted, onDismiss)
            }
        }
    }
}

@Composable
private fun RepeatMoveDialog(
    onOnlyThis: () -> Unit,
    onThisAndFollowing: () -> Unit,
    onCancel: () -> Unit
) {
    Dialog(onDismissRequest = onCancel) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = CardWhite,
            tonalElevation = 0.dp
        ) {
            Column(
                Modifier
                    .widthIn(max = 340.dp)
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Text(
                    "Move repeating task",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Do you want to change the time only for this occurrence, or for this and all following occurrences?",
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = TextSecondary
                )
                Spacer(Modifier.height(14.dp))
                DeleteDialogOption("This task only", TextPrimary, onOnlyThis)
                DeleteDialogOption("This and following tasks", BrandPrimary, onThisAndFollowing)
                Spacer(Modifier.height(2.dp))
                DeleteDialogOption("Cancel", TextMuted, onCancel)
            }
        }
    }
}

@Composable
private fun DeleteDialogOption(label: String, color: Color, onClick: () -> Unit) {
    Text(
        text = label,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        color = color,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 11.dp)
    )
}

// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
// Lightweight Canvas Icons (Replaces 30MB material-icons-extended library!)
// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
@Composable
private fun RepeatIcon(tint: Color, modifier: Modifier = Modifier.size(12.dp)) {
    Canvas(modifier) {
        val stroke = 1.5.dp.toPx()
        val inset = 1.4.dp.toPx()
        val d = (size.minDimension - inset * 2).coerceAtLeast(1f)
        val topLeft = Offset((size.width - d) / 2f, (size.height - d) / 2f)
        drawArc(
            color = tint,
            startAngle = 30f,
            sweepAngle = 300f,
            useCenter = false,
            topLeft = topLeft,
            size = Size(d, d),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = d / 2f
        val endRad = Math.toRadians(330.0)
        val px = cx + (r * cos(endRad)).toFloat()
        val py = cy + (r * sin(endRad)).toFloat()
        val tx = (-sin(endRad)).toFloat()
        val ty = cos(endRad).toFloat()
        val nx = -ty
        val ny = tx
        val h = 2.7.dp.toPx()
        val w = 1.5.dp.toPx()
        val head = Path().apply {
            moveTo(px + tx * h, py + ty * h)
            lineTo(px + nx * w, py + ny * w)
            lineTo(px - nx * w, py - ny * w)
            close()
        }
        drawPath(head, tint)
    }
}

@Composable
private fun ChevronIcon(isLeft: Boolean, tint: Color, modifier: Modifier = Modifier.size(18.dp)) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = androidx.compose.ui.graphics.Path().apply {
            if (isLeft) {
                moveTo(w * 0.62f, h * 0.22f)
                lineTo(w * 0.34f, h * 0.5f)
                lineTo(w * 0.62f, h * 0.78f)
            } else {
                moveTo(w * 0.38f, h * 0.22f)
                lineTo(w * 0.66f, h * 0.5f)
                lineTo(w * 0.38f, h * 0.78f)
            }
        }
        drawPath(path, color = tint, style = stroke)
    }
}

@Composable
private fun ChecklistIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        // Top checkmark
        val checkPath = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.15f, h * 0.32f)
            lineTo(w * 0.25f, h * 0.42f)
            lineTo(w * 0.42f, h * 0.22f)
        }
        drawPath(checkPath, color = tint, style = stroke)
        // Lines
        drawLine(tint, Offset(w * 0.54f, h * 0.32f), Offset(w * 0.86f, h * 0.32f), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(tint, radius = 1.3.dp.toPx(), center = Offset(w * 0.26f, h * 0.68f))
        drawLine(tint, Offset(w * 0.54f, h * 0.68f), Offset(w * 0.86f, h * 0.68f), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
    }
}

@Composable
private fun PlusIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val sw = 2.dp.toPx()
        drawLine(tint, Offset(w * 0.5f, h * 0.18f), Offset(w * 0.5f, h * 0.82f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.18f, h * 0.5f), Offset(w * 0.82f, h * 0.5f), strokeWidth = sw, cap = StrokeCap.Round)
    }
}

@Composable
private fun CloseIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val sw = 1.8.dp.toPx()
        drawLine(tint, Offset(w * 0.22f, h * 0.22f), Offset(w * 0.78f, h * 0.78f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.78f, h * 0.22f), Offset(w * 0.22f, h * 0.78f), strokeWidth = sw, cap = StrokeCap.Round)
    }
}

@Composable
private fun CheckIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.20f, h * 0.52f)
            lineTo(w * 0.42f, h * 0.74f)
            lineTo(w * 0.80f, h * 0.28f)
        }
        drawPath(path, color = tint, style = stroke)
    }
}

@Composable
private fun TrashIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val sw = 1.6.dp.toPx()
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        // Lid
        drawLine(tint, Offset(w * 0.20f, h * 0.26f), Offset(w * 0.80f, h * 0.26f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.38f, h * 0.16f), Offset(w * 0.62f, h * 0.16f), strokeWidth = sw, cap = StrokeCap.Round)
        // Body
        val body = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.26f, h * 0.26f)
            lineTo(w * 0.30f, h * 0.84f)
            lineTo(w * 0.70f, h * 0.84f)
            lineTo(w * 0.74f, h * 0.26f)
        }
        drawPath(body, color = tint, style = stroke)
    }
}
