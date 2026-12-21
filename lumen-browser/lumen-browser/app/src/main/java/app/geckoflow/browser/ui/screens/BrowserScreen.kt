package app.geckoflow.browser.ui.screens

import android.annotation.SuppressLint
import android.view.MotionEvent
import android.view.ViewGroup
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import app.geckoflow.browser.data.db.ShortcutEntity
import app.geckoflow.browser.engine.BrowserTab
import app.geckoflow.browser.engine.FindInPageState
import app.geckoflow.browser.ui.components.FindInPageBar
import app.geckoflow.browser.ui.components.FloatingAddressBar
import org.mozilla.geckoview.GeckoView

@SuppressLint("ClickableViewAccessibility")
@Composable
fun BrowserScreen(
    activeTab: BrowserTab?,
    tabCount: Int,
    shortcuts: List<ShortcutEntity>,
    showShortcuts: Boolean,
    swipeToSwitchEnabled: Boolean,
    findState: FindInPageState,
    onSubmitUrl: (String) -> Unit,
    onToggleShield: () -> Unit,
    onReload: () -> Unit,
    onOpenExtensions: () -> Unit,
    onOpenTabs: () -> Unit,
    onOpenMenu: () -> Unit,
    onSwipeTab: (Int) -> Unit,
    onAddShortcut: (title: String, url: String) -> Unit,
    onDeleteShortcut: (ShortcutEntity) -> Unit,
    onFindQueryChange: (String) -> Unit,
    onFindNext: () -> Unit,
    onFindPrev: () -> Unit,
    onCloseFind: () -> Unit,
    modifier: Modifier = Modifier
) {
    var addressBarVisible by remember { mutableStateOf(true) }
    var lastTouchY by remember { mutableFloatStateOf(0f) }

    Box(modifier = modifier.fillMaxSize()) {
        if (activeTab == null || activeTab.isNewTab) {
            addressBarVisible = true
            NewTabPage(
                shortcuts = shortcuts,
                showShortcuts = showShortcuts,
                isPrivate = activeTab?.isPrivate == true,
                onOpenUrl = onSubmitUrl,
                onAddShortcut = onAddShortcut,
                onDeleteShortcut = onDeleteShortcut
            )
        } else {
            // Edge-to-edge GeckoView with scroll-aware floating bottom bar
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
                factory = { context ->
                    GeckoView(context).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        setOnTouchListener { _, event ->
                            when (event.actionMasked) {
                                MotionEvent.ACTION_DOWN -> {
                                    lastTouchY = event.rawY
                                }
                                MotionEvent.ACTION_MOVE -> {
                                    val deltaY = event.rawY - lastTouchY
                                    if (deltaY < -36f) {
                                        addressBarVisible = false
                                        lastTouchY = event.rawY
                                    } else if (deltaY > 36f) {
                                        addressBarVisible = true
                                        lastTouchY = event.rawY
                                    }
                                }
                            }
                            false
                        }
                    }
                },
                update = { view ->
                    if (view.session !== activeTab.session) {
                        view.releaseSession()
                        view.setSession(activeTab.session)
                    }
                },
                onRelease = { view ->
                    view.releaseSession()
                }
            )
        }

        // Bottom floating controls (Find bar + Address bar)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 12.dp)
        ) {
            AnimatedVisibility(
                visible = findState.isActive,
                enter = slideInVertically { it },
                exit = slideOutVertically { it }
            ) {
                Column {
                    FindInPageBar(
                        state = findState,
                        onQueryChange = onFindQueryChange,
                        onFindNext = onFindNext,
                        onFindPrev = onFindPrev,
                        onClose = onCloseFind
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            AnimatedVisibility(
                visible = addressBarVisible || findState.isActive || activeTab?.isNewTab != false,
                enter = slideInVertically { it },
                exit = slideOutVertically { it }
            ) {
                FloatingAddressBar(
                    activeTab = activeTab,
                    tabCount = tabCount,
                    swipeToSwitchEnabled = swipeToSwitchEnabled,
                    onSubmitUrl = onSubmitUrl,
                    onToggleShield = onToggleShield,
                    onReload = onReload,
                    onOpenExtensions = onOpenExtensions,
                    onOpenTabs = onOpenTabs,
                    onOpenMenu = onOpenMenu,
                    onSwipeTab = onSwipeTab
                )
            }
        }
    }
}
