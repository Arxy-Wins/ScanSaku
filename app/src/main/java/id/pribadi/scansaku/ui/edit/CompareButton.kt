package id.pribadi.scansaku.ui.edit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import id.pribadi.scansaku.R
import id.pribadi.scansaku.ui.theme.DarkScreen

/** Hold to see the page as it was when this tool was opened. */
@Composable
fun CompareButton(showingBefore: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val current by rememberUpdatedState(showingBefore)
    val change by rememberUpdatedState(onChange)
    Text(
        stringResource(if (showingBefore) R.string.release_back else R.string.hold_before),
        color = Color.White,
        style = MaterialTheme.typography.labelLarge,
        modifier = modifier
            .background(if (showingBefore) DarkScreen.blue else Color.Transparent, CircleShape)
            .border(1.dp, Color(0xFF5B6578), CircleShape)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        change(true)
                        tryAwaitRelease()
                        change(false)
                    },
                )
            }
            // TalkBack cannot hold, so a tap switches instead.
            .semantics {
                role = Role.Button
                onClick {
                    change(!current)
                    true
                }
            }
            .padding(horizontal = 16.dp, vertical = 10.dp),
    )
}
