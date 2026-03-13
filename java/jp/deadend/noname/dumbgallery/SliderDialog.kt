package jp.deadend.noname.dumbgallery

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource

@Composable
fun SliderDialog(
    valueRange: ClosedFloatingPointRange<Float>,
    defaultValue: Float,
    currentValue: Float,
    onDismiss: () -> Unit,
    onConfirm: (Float) -> Unit
) {
    var sliderPosition by remember { mutableFloatStateOf(currentValue) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.appbar_brightness)) },
        text = {
            Column {
                TextButton(
                    onClick =  { sliderPosition = 0f },
                ) {
                    Text(stringResource(R.string.message_reset))
                }
                Slider(
                    value = sliderPosition,
                    onValueChange = { sliderPosition = it },
                    valueRange = valueRange
                )
                Text(text = "%.2f".format(sliderPosition))
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(sliderPosition)
                }
            ) {
                Text(stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        }
    )
}