package id.pribadi.scansaku.ui.edit

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.pribadi.scansaku.R
import id.pribadi.scansaku.ui.theme.DarkScreen

/**
 * The frame of every editing tool: close on the left, apply on the right. Leaving with changes
 * not applied asks first.
 */
@Composable
fun ToolFrame(
    title: String,
    hint: String?,
    changed: Boolean,
    onClose: () -> Unit,
    applyLabel: String? = null,
    /** Null leaves the button out. */
    onApply: (() -> Unit)? = null,
    applyEnabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    var asking by rememberSaveable { mutableStateOf(false) }
    fun close() {
        if (changed) asking = true else onClose()
    }
    BackHandler(onBack = ::close)

    Column(
        Modifier
            .fillMaxSize()
            .background(DarkScreen.background)
            .safeDrawingPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 12.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = ::close) {
                Icon(painterResource(R.drawable.ic_close), stringResource(R.string.close), tint = Color.White)
            }
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = 4.dp),
            ) {
                Text(
                    title,
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                if (hint != null) {
                    Text(hint, color = DarkScreen.hint, style = MaterialTheme.typography.bodySmall)
                }
            }
            if (onApply != null) {
                Button(
                    onClick = onApply,
                    enabled = applyEnabled,
                    colors = ButtonDefaults.buttonColors(containerColor = DarkScreen.blue, contentColor = Color.White),
                ) {
                    Text(applyLabel ?: stringResource(R.string.use), fontWeight = FontWeight.Bold)
                }
            }
        }
        content()
    }

    if (asking) {
        DiscardChangesDialog(
            onDiscard = {
                asking = false
                onClose()
            },
            onKeep = { asking = false },
        )
    }
}
