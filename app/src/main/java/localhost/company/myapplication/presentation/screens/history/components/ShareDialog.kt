package localhost.company.myapplication.presentation.screens.history.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import localhost.company.myapplication.R
import localhost.company.myapplication.domain.customer.models.Customer
import localhost.company.myapplication.ui.theme.FieldVisitTimeTrackerTheme

/** Asks whose visits to share. */
@Composable
fun ShareDialog(
    customers: List<Customer>,
    onCustomerClick: (Customer) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.share_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = stringResource(R.string.share_message),
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                customers.forEach { customer ->
                    HorizontalDivider()
                    CustomerRow(customer.name, onClick = { onCustomerClick(customer) })
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun CustomerRow(name: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick, role = Role.Button)
            .heightIn(min = 64.dp)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Preview
@Composable
private fun ShareDialogPreview() {
    FieldVisitTimeTrackerTheme {
        ShareDialog(
            customers = listOf(
                Customer(id = 1, name = "Larkfield Bakery"),
                Customer(id = 2, name = "Osprey Court Apartments"),
            ),
            onCustomerClick = {},
            onDismiss = {},
        )
    }
}
