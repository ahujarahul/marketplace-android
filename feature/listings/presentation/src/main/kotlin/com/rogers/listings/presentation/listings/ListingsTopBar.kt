package com.rogers.listings.presentation.listings

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SyncProblem
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rogers.core.domain.model.SyncStatus
import com.rogers.listings.presentation.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListingsTopBar(
    syncStatus: SyncStatus,
    pendingCount: Int,
    isSyncing: Boolean,
    onRefresh: () -> Unit
) {
    TopAppBar(
        title = { Text(stringResource(R.string.marketplace), style = MaterialTheme.typography.titleLarge) },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primary,
            titleContentColor = MaterialTheme.colorScheme.onPrimary,
            actionIconContentColor = MaterialTheme.colorScheme.onPrimary
        ),
        actions = {
            // Sync status icon
            BadgedBox(
                badge = {
                    if (pendingCount > 0) Badge { Text("$pendingCount") }
                }
            ) {
                IconButton(onClick = onRefresh) {
                    when {
                        isSyncing -> CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )

                        syncStatus == SyncStatus.FAILED -> Icon(
                            Icons.Default.SyncProblem,
                            contentDescription = stringResource(R.string.sync_failed)
                        )

                        syncStatus == SyncStatus.PENDING -> Icon(
                            Icons.Default.CloudOff,
                            contentDescription = stringResource(R.string.pending_uploads)
                        )

                        else -> Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.refresh))
                    }
                }
            }
        }
    )
}