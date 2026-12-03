package com.syxhen.addroidhome.ui.connection

import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.syxhen.addroidhome.ui.components.AppLogoBadge
import com.syxhen.addroidhome.ui.theme.AdDroidHomeTheme
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun SessionRestoreScreen(
    serverLabel: String,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showCancelAction by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(CANCEL_ACTION_DELAY)
        showCancelAction = true
    }

    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp, vertical = 32.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 360.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                AppLogoBadge(
                    size = 84.dp,
                    shape = CircleShape,
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "AdDroid Home",
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center,
                    )
                    val subtitle = serverLabel.trim().takeIf { it.isNotEmpty() }
                        ?.let { "Connecting to $it..." }
                        ?: "Connecting to your AdGuard Home server..."
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                CircularWavyProgressIndicator()

                Box(
                    modifier = Modifier.height(48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showCancelAction,
                        enter = fadeIn(),
                    ) {
                        TextButton(onClick = onCancel) {
                            Text("Change server")
                        }
                    }
                }
            }
        }
    }
}

private val CANCEL_ACTION_DELAY = 1_500.milliseconds

@Preview(name = "Session Restore Light", showBackground = true)
@Composable
private fun SessionRestoreScreenLightPreview() {
    AdDroidHomeTheme(darkTheme = false, dynamicColor = false) {
        SessionRestoreScreen(
            serverLabel = "Home Router",
            onCancel = {},
        )
    }
}

@Preview(name = "Session Restore Dark", showBackground = true)
@Composable
private fun SessionRestoreScreenDarkPreview() {
    AdDroidHomeTheme(darkTheme = true, dynamicColor = false) {
        SessionRestoreScreen(
            serverLabel = "adguard.home.example",
            onCancel = {},
        )
    }
}
