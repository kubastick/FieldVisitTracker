package localhost.company.myapplication.presentation.screens.visit_details.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import localhost.company.myapplication.R
import localhost.company.myapplication.presentation.components.LargeButton
import localhost.company.myapplication.presentation.screens.visit_details.MAX_NOTE_LENGTH

@Composable
fun NoteEditor(
    note: String,
    isLimitHit: Boolean,
    canSave: Boolean,
    onNoteChange: (String) -> Unit,
    onSaveClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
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
            modifier = Modifier.fillMaxWidth(),
        )
        LargeButton(
            text = stringResource(R.string.save_note),
            onClick = onSaveClick,
            enabled = canSave,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
