package localhost.company.myapplication.presentation.screens.visit_details.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import localhost.company.myapplication.R
import localhost.company.myapplication.presentation.screens.visit_details.MAX_NOTE_LENGTH

@Composable
fun NoteEditor(
    note: String,
    isLimitHit: Boolean,
    onNoteChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = note,
        onValueChange = onNoteChange,
        label = { Text(stringResource(R.string.note_label)) },
        supportingText = {
            Text(
                if (isLimitHit) {
                    stringResource(R.string.note_limit_reached, MAX_NOTE_LENGTH)
                } else {
                    stringResource(R.string.note_hint)
                },
            )
        },
        isError = isLimitHit,
        minLines = 3,
        // A long note scrolls inside the field, which keeps the text below it in view.
        maxLines = 8,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = modifier.fillMaxWidth(),
    )
}
