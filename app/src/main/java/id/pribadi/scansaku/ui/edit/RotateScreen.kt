package id.pribadi.scansaku.ui.edit

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.pribadi.scansaku.R
import id.pribadi.scansaku.data.Page
import id.pribadi.scansaku.render.EditGeometry
import id.pribadi.scansaku.ui.theme.DarkScreen
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun RotateScreen(page: Page, fileOf: (String) -> File, onApply: (Page) -> Unit, onClose: () -> Unit) {
    var edited by remember { mutableStateOf(page) }
    // How far the picture still has to move to reach its new position.
    var turn by remember { mutableFloatStateOf(0f) }
    var squeezeX by remember { mutableFloatStateOf(1f) }
    var squeezeY by remember { mutableFloatStateOf(1f) }
    var moving by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()

    // The new position is set at once, drawn as the old one, then eased into place.
    fun move(next: Page, fromTurn: Float = 0f, fromX: Float = 1f, fromY: Float = 1f) {
        moving?.cancel()
        edited = next
        turn = fromTurn
        squeezeX = fromX
        squeezeY = fromY
        moving = scope.launch {
            animate(0f, 1f, animationSpec = tween(280, easing = FastOutSlowInEasing)) { done, _ ->
                turn = fromTurn * (1 - done)
                squeezeX = fromX + (1 - fromX) * done
                squeezeY = fromY + (1 - fromY) * done
            }
        }
    }

    ToolFrame(
        title = stringResource(R.string.rotate_title),
        hint = null,
        changed = edited != page,
        onClose = onClose,
        onApply = { onApply(edited) },
    ) {
        TurningPage(
            edited,
            fileOf,
            turn = { turn },
            squeezeX = { squeezeX },
            squeezeY = { squeezeY },
            modifier = Modifier.weight(1f),
        )
        Row(
            Modifier
                .fillMaxWidth()
                .padding(8.dp),
        ) {
            val share = Modifier.weight(1f)
            // The left turn reuses the right turn's icon, mirrored.
            Action(R.drawable.ic_rotate, R.string.rotate_left, share, mirrorIcon = true) {
                move(EditGeometry.rotateLeft(edited), fromTurn = 90f)
            }
            Action(R.drawable.ic_rotate, R.string.rotate_right, share) {
                move(EditGeometry.rotateRight(edited), fromTurn = -90f)
            }
            Action(R.drawable.ic_flip_horizontal, R.string.flip_horizontal, share) {
                move(EditGeometry.flipHorizontal(edited), fromX = -1f)
            }
            Action(R.drawable.ic_flip_vertical, R.string.flip_vertical, share) {
                move(EditGeometry.flipVertical(edited), fromY = -1f)
            }
        }
    }
}

/**
 * The page, turned and flipped while drawing. It is rendered only once, so every press
 * answers immediately.
 */
@Composable
private fun TurningPage(
    page: Page,
    fileOf: (String) -> File,
    turn: () -> Float,
    squeezeX: () -> Float,
    squeezeY: () -> Float,
    modifier: Modifier = Modifier,
) {
    val upright = rememberRendered(page.copy(rotation = 0, mirrored = false), fileOf)
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .padding(16.dp),
    ) {
        val image = upright?.image
        if (image == null) {
            CircularProgressIndicator(Modifier.align(Alignment.Center), color = Color.White)
            return@BoxWithConstraints
        }
        val sideways = page.rotation % 180 != 0
        val fit by animateFloatAsState(
            minOf(
                constraints.maxWidth.toFloat() / if (sideways) image.height else image.width,
                constraints.maxHeight.toFloat() / if (sideways) image.width else image.height,
            ),
            tween(280, easing = FastOutSlowInEasing),
            label = "fit",
        )
        Canvas(Modifier.fillMaxSize()) {
            withTransform({
                translate(center.x, center.y)
                rotate(turn(), Offset.Zero)
                scale(squeezeX() * fit, squeezeY() * fit, Offset.Zero)
                // The same order as on export: mirrored first, then turned.
                rotate(page.rotation.toFloat(), Offset.Zero)
                scale(if (page.mirrored) -1f else 1f, 1f, Offset.Zero)
                translate(-image.width / 2f, -image.height / 2f)
            }) {
                drawImage(image)
            }
        }
    }
}

@Composable
private fun Action(
    @DrawableRes icon: Int,
    @StringRes label: Int,
    modifier: Modifier,
    mirrorIcon: Boolean = false,
    onClick: () -> Unit,
) {
    Column(
        modifier
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            painterResource(icon),
            null,
            tint = DarkScreen.tool,
            modifier = Modifier.scale(if (mirrorIcon) -1f else 1f, 1f),
        )
        Text(
            stringResource(label),
            color = DarkScreen.tool,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
        )
    }
}
