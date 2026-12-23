package localhost.company.myapplication.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private val Shape = RoundedCornerShape(14.dp)

/** Tall enough to hit with a work glove on. */
@Composable
fun LargeButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = Shape,
        modifier = modifier.heightIn(min = 72.dp),
    ) {
        Text(text)
    }
}

@Composable
fun LargeOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick = onClick,
        shape = Shape,
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
        modifier = modifier.heightIn(min = 72.dp),
    ) {
        Text(text)
    }
}
