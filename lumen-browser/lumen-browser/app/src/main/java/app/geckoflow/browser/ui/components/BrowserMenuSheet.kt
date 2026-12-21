package app.geckoflow.browser.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserMenuSheet(
    isBookmarked: Boolean,
    isDesktopMode: Boolean,
    canInteractWithPage: Boolean,
    onToggleBookmark: () -> Unit,
    onShare: () -> Unit,
    onFindInPage: () -> Unit,
    onToggleDesktopMode: () -> Unit,
    onCycleDarkMode: () -> Unit,
    onNewPrivateTab: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenExtensions: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top quick action row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MenuTile(
                    icon = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    label = if (isBookmarked) "Saved" else "Bookmark",
                    active = isBookmarked,
                    enabled = canInteractWithPage,
                    onClick = {
                        onToggleBookmark()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                )
                MenuTile(
                    icon = Icons.Rounded.DesktopWindows,
                    label = "Desktop",
                    active = isDesktopMode,
                    enabled = true,
                    onClick = {
                        onToggleDesktopMode()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                )
                MenuTile(
                    icon = Icons.Rounded.DarkMode,
                    label = "Theme",
                    active = false,
                    enabled = true,
                    onClick = {
                        onCycleDarkMode()
                    },
                    modifier = Modifier.weight(1f)
                )
                MenuTile(
                    icon = Icons.Rounded.Share,
                    label = "Share",
                    active = false,
                    enabled = canInteractWithPage,
                    onClick = {
                        onShare()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Primary destinations
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MenuTile(
                    icon = Icons.Rounded.Bookmarks,
                    label = "Bookmarks",
                    active = false,
                    enabled = true,
                    onClick = onOpenBookmarks,
                    modifier = Modifier.weight(1f)
                )
                MenuTile(
                    icon = Icons.Rounded.History,
                    label = "History",
                    active = false,
                    enabled = true,
                    onClick = onOpenHistory,
                    modifier = Modifier.weight(1f)
                )
                MenuTile(
                    icon = Icons.Rounded.Download,
                    label = "Downloads",
                    active = false,
                    enabled = true,
                    onClick = onOpenDownloads,
                    modifier = Modifier.weight(1f)
                )
                MenuTile(
                    icon = Icons.Rounded.Extension,
                    label = "Extensions",
                    active = false,
                    enabled = true,
                    onClick = onOpenExtensions,
                    modifier = Modifier.weight(1f)
                )
            }

            // Secondary row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MenuTile(
                    icon = Icons.Rounded.VisibilityOff,
                    label = "Private Tab",
                    active = false,
                    enabled = true,
                    onClick = onNewPrivateTab,
                    modifier = Modifier.weight(1f)
                )
                MenuTile(
                    icon = Icons.Rounded.Search,
                    label = "Find",
                    active = false,
                    enabled = canInteractWithPage,
                    onClick = {
                        onFindInPage()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                )
                MenuTile(
                    icon = Icons.Rounded.Settings,
                    label = "Settings",
                    active = false,
                    enabled = true,
                    onClick = onOpenSettings,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MenuTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = when {
        active -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    }
    val contentTint = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
        active -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = containerColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentTint,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentTint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}
