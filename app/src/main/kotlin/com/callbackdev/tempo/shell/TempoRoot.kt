package com.callbackdev.tempo.shell

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.callbackdev.tempo.core.designsystem.theme.TempoMotion
import com.callbackdev.tempo.core.designsystem.theme.reducedMotion
import com.callbackdev.tempo.core.model.UserSettings
import com.callbackdev.tempo.feature.guide.GuideRoute
import com.callbackdev.tempo.feature.month.MonthRoute
import com.callbackdev.tempo.feature.onboarding.OnboardingRoute
import com.callbackdev.tempo.feature.settings.SettingsRoute
import com.callbackdev.tempo.feature.today.TodayRoute
import com.callbackdev.tempo.widget.config.HomeWidgetPreview
import kotlinx.serialization.Serializable
import java.time.LocalDate

/*
 * The shell's destinations as Navigation 3 keys: on one back stack, so
 * back is previewed under the finger (predictive back) and the stack survives a rotation and
 * process death. The onboarding stands before them (it is not a page to go back to).
 */

@Serializable
data object TodayKey : NavKey

/**
 * The month, from the button beside Today's gear (Phase 9), from a day ahead's name and, on a large
 * screen, from the month under Today's clock (step 10.5).
 *
 * @property day the date the page opens on, as its day's count, which is what a key can save;
 *   null for today, whatever day the page is drawn on.
 */
@Serializable
data class MonthKey(val day: Long? = null) : NavKey

/** Settings, from Today's gear, and from the month where every calendar is hidden. */
@Serializable
data object SettingsKey : NavKey

/**
 * The guide, from the card at the top of Settings (Phase 5) and from Today's first tip (step 8.6).
 *
 * @property onToday from the tip, which is about Today: that chapter is open, the others closed.
 */
@Serializable
data class GuideKey(val onToday: Boolean = false) : NavKey

/**
 * The shell (PLANNING.md §11 Phases 2, 3 and 9): the first run until it is done, then the pages.
 * Today is the app's one main page; the month, Settings and the guide are opened over it, and
 * back returns to it. No bar of destinations: with two it would take a row and a half of events
 * from Today's first screen for a page opened now and then (owner, §15, 23 Nov 2026).
 * The transitions: a short slide with a fade, the 300 ms that predictive back seeks,
 * and a plain fade under reduced motion.
 */
@Composable
fun TempoRoot(settings: UserSettings) {
    if (!settings.onboardingCompleted) {
        OnboardingRoute(widgetPreview = { widget -> HomeWidgetPreview(widget) })
        return
    }
    MainPages()
}

@Composable
private fun MainPages() {
    val backStack = rememberNavBackStack(TodayKey)
    val reduced = reducedMotion()
    val context = LocalContext.current
    // The field's sheet, from the new-event button: in this task, over the page
    // (PLANNING.md §11 step 12.3); the month gives it its chosen day.
    val writeEvent: (LocalDate?) -> Unit = { day -> context.startActivity(Door.writing(context, day)) }
    val goBack: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }
    Surface(Modifier.fillMaxSize()) {
        NavDisplay(
            backStack = backStack,
            onBack = goBack,
            entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator()),
            transitionSpec = { forward(reduced) },
            popTransitionSpec = { backward(reduced) },
            predictivePopTransitionSpec = { backward(reduced) },
            entryProvider = entryProvider<NavKey> {
                entry<TodayKey> {
                    TodayRoute(
                        onOpenSettings = { backStack.add(SettingsKey) },
                        onOpenGuide = { backStack.add(GuideKey(onToday = true)) },
                        onOpenMonth = { date -> backStack.add(MonthKey(date?.toEpochDay())) },
                        onWriteEvent = { writeEvent(null) },
                    )
                }
                entry<MonthKey> { key ->
                    MonthRoute(
                        onBack = goBack,
                        onOpenSettings = { backStack.add(SettingsKey) },
                        openOn = key.day?.let(LocalDate::ofEpochDay),
                        onWriteEvent = writeEvent,
                    )
                }
                entry<SettingsKey> { SettingsRoute(onBack = goBack, onOpenGuide = { backStack.add(GuideKey()) }) }
                entry<GuideKey> { key -> GuideRoute(onBack = goBack, onToday = key.onToday) }
            },
        )
    }
}

private const val NAV_MILLIS = 300
private const val SLIDE_DIVISOR = 6

private fun forward(reduced: Boolean): ContentTransform {
    if (reduced) return fadeIn(TempoMotion.fade()) togetherWith fadeOut(TempoMotion.fade())
    val curve = tween<Float>(NAV_MILLIS, easing = FastOutSlowInEasing)
    return (
        fadeIn(curve) + slideInHorizontally(tween(NAV_MILLIS, easing = FastOutSlowInEasing)) { it / SLIDE_DIVISOR }
        ) togetherWith
        (fadeOut(curve) + slideOutHorizontally(tween(NAV_MILLIS, easing = FastOutSlowInEasing)) { -it / SLIDE_DIVISOR })
}

private fun backward(reduced: Boolean): ContentTransform {
    if (reduced) return fadeIn(TempoMotion.fade()) togetherWith fadeOut(TempoMotion.fade())
    val curve = tween<Float>(NAV_MILLIS, easing = FastOutSlowInEasing)
    return (
        fadeIn(curve) + slideInHorizontally(tween(NAV_MILLIS, easing = FastOutSlowInEasing)) { -it / SLIDE_DIVISOR }
        ) togetherWith
        (fadeOut(curve) + slideOutHorizontally(tween(NAV_MILLIS, easing = FastOutSlowInEasing)) { it / SLIDE_DIVISOR })
}
