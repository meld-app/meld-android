package app.meld.android.ui.screens

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.meld.android.R

/** Fades and slides an item in; a larger [index] starts slightly later. */
fun Modifier.meldEnter(index: Int): Modifier = composed {
    var shown by rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (shown) 1f else 0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(durationMillis = 350, delayMillis = index.coerceAtMost(6) * 60))
        shown = true
    }
    graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 24.dp.toPx()
    }
}

/** The name is null until the user has answered or skipped. It never leaves the phone. */
fun loadUserName(context: Context): String? =
    context.getSharedPreferences("meld_welcome", Context.MODE_PRIVATE).getString("name", null)

fun saveUserName(context: Context, name: String) {
    context.getSharedPreferences("meld_welcome", Context.MODE_PRIVATE)
        .edit().putString("name", name).apply()
}

@Composable
fun NameDialog(current: String, onDone: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = { onDone(current) },
        title = { Text(stringResource(R.string.welcome_title)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(20) },
                label = { Text(stringResource(R.string.welcome_label)) },
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(onClick = { onDone(name.trim()) }) { Text(stringResource(R.string.welcome_save)) }
        },
        dismissButton = {
            TextButton(onClick = { onDone(current) }) { Text(stringResource(R.string.welcome_skip)) }
        }
    )
}
