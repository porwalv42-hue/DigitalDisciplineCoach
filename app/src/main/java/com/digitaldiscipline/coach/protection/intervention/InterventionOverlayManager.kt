package com.digitaldiscipline.coach.protection.intervention

import android.content.Context
import android.graphics.PixelFormat
import android.provider.Settings
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.digitaldiscipline.coach.R
import com.digitaldiscipline.coach.core.common.MainDispatcher
import com.digitaldiscipline.coach.domain.intervention.InterventionContent
import com.digitaldiscipline.coach.presentation.feature.intervention.InterventionScreen
import com.digitaldiscipline.coach.presentation.theme.DigitalDisciplineCoachTheme
import com.digitaldiscipline.coach.presentation.theme.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Displays a true full-screen `TYPE_APPLICATION_OVERLAY` Jetpack Compose window over
 * active browsers when `SYSTEM_ALERT_WINDOW` permission is granted.
 *
 * Compatible with Android 12–16 (API 31–36), including Android 15/16 background activity
 * launch restrictions, because a visible system overlay renders immediately without
 * needing a background activity transition.
 */
@Singleton
class InterventionOverlayManager @Inject constructor(
    @ApplicationContext private val context: Context,
    @MainDispatcher private val mainDispatcher: CoroutineDispatcher,
) {
    private val _isOverlayVisible = MutableStateFlow(false)
    val isOverlayVisible: StateFlow<Boolean> = _isOverlayVisible.asStateFlow()

    private val overlayContentState = MutableStateFlow(InterventionContent(quote = null))
    private val isRefreshingQuoteState = MutableStateFlow(false)

    private var activeRootView: FrameLayout? = null
    private var activeLifecycleOwner: OverlayLifecycleOwner? = null

    fun canDrawOverlay(): Boolean = runCatching {
        Settings.canDrawOverlays(context)
    }.getOrDefault(false)

    suspend fun showOverlay(
        initialContent: InterventionContent,
        themeMode: ThemeMode,
        onAnotherReflection: () -> Unit,
        onReturnToHome: () -> Unit,
        onOpenCoachHome: () -> Unit,
    ): Boolean = withContext(mainDispatcher) {
        if (!canDrawOverlay()) return@withContext false

        overlayContentState.value = initialContent
        isRefreshingQuoteState.value = false

        // If already visible, updating content flow refreshes smoothly without re-adding window
        if (activeRootView != null) {
            return@withContext true
        }

        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            ?: return@withContext false

        val themedContext = ContextThemeWrapper(context, R.style.Theme_DigitalDisciplineCoach)
        val lifecycleOwner = OverlayLifecycleOwner()

        val composeView = ComposeView(themedContext).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val content by overlayContentState.collectAsStateWithLifecycle()
                val refreshing by isRefreshingQuoteState.collectAsStateWithLifecycle()
                DigitalDisciplineCoachTheme(themeMode = themeMode) {
                    InterventionScreen(
                        content = content,
                        isRefreshingQuote = refreshing,
                        onAnotherReflection = onAnotherReflection,
                        onReturnToHome = onReturnToHome,
                        onOpenCoachHome = onOpenCoachHome,
                    )
                }
            }
        }

        val container = object : FrameLayout(themedContext) {
            override fun dispatchKeyEvent(event: KeyEvent?): Boolean {
                if (event?.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                    onReturnToHome()
                    return true
                }
                return super.dispatchKeyEvent(event)
            }
        }.apply {
            isFocusable = true
            isFocusableInTouchMode = true
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(lifecycleOwner)
            addView(
                composeView,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT,
                ),
            )
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }

        val added = runCatching {
            lifecycleOwner.onAttach()
            windowManager.addView(container, params)
            container.requestFocus()
            true
        }.getOrElse {
            runCatching { lifecycleOwner.onDetach() }
            false
        }

        if (added) {
            activeRootView = container
            activeLifecycleOwner = lifecycleOwner
            _isOverlayVisible.value = true
        }
        added
    }

    fun updateContent(content: InterventionContent, isRefreshing: Boolean = false) {
        overlayContentState.value = content
        isRefreshingQuoteState.value = isRefreshing
    }

    fun setRefreshingQuote(refreshing: Boolean) {
        isRefreshingQuoteState.value = refreshing
    }

    suspend fun dismissOverlay() = withContext(mainDispatcher) {
        val view = activeRootView ?: return@withContext
        val owner = activeLifecycleOwner
        activeRootView = null
        activeLifecycleOwner = null
        _isOverlayVisible.value = false

        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        runCatching { owner?.onDetach() }
        runCatching { windowManager?.removeViewImmediate(view) }
    }
}
