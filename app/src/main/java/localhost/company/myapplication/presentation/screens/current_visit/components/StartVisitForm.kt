package localhost.company.myapplication.presentation.screens.current_visit.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import localhost.company.myapplication.R
import localhost.company.myapplication.domain.customer.models.Customer
import localhost.company.myapplication.presentation.components.LargeButton
import localhost.company.myapplication.presentation.components.bottomBarInsets
import localhost.company.myapplication.presentation.screens.current_visit.CurrentVisitUiState
import localhost.company.myapplication.presentation.screens.current_visit.MAX_JOB_NAME_LENGTH

private val CustomerShape = RoundedCornerShape(8.dp)

@Composable
fun StartVisitForm(
    state: CurrentVisitUiState.NotStarted,
    topBar: @Composable () -> Unit,
    snackbarHost: @Composable () -> Unit,
    onCustomerSelect: (Customer) -> Unit,
    onJobNameChange: (String) -> Unit,
    onStartClick: () -> Unit,
) {
    val focusManager = LocalFocusManager.current

    Scaffold(
        topBar = topBar,
        snackbarHost = snackbarHost,
        bottomBar = {
            LargeButton(
                text = stringResource(R.string.start_visit),
                onClick = onStartClick,
                enabled = state.canStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .bottomBarInsets()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(32.dp),
        ) {
            CustomerPicker(state.customers, state.selectedCustomer, onCustomerSelect)

            OutlinedTextField(
                value = state.jobName,
                onValueChange = onJobNameChange,
                label = { Text(stringResource(R.string.job_name_label)) },
                supportingText = {
                    Text(
                        if (state.isJobNameLimitHit) {
                            stringResource(R.string.job_name_limit_reached, MAX_JOB_NAME_LENGTH)
                        } else {
                            stringResource(R.string.job_name_example)
                        },
                    )
                },
                isError = state.isJobNameLimitHit,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun CustomerPicker(
    customers: List<Customer>,
    selectedCustomer: Customer?,
    onCustomerSelect: (Customer) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.customer_label),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(
            modifier = Modifier.selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            customers.forEach { customer ->
                CustomerOption(
                    name = customer.name,
                    isSelected = customer == selectedCustomer,
                    onClick = { onCustomerSelect(customer) },
                )
            }
        }
    }
}

@Composable
private fun CustomerOption(name: String, isSelected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme

    Surface(
        shape = CustomerShape,
        color = if (isSelected) colors.secondaryContainer else colors.surfaceContainerLow,
        contentColor = if (isSelected) colors.onSecondaryContainer else colors.onSurface,
        border = if (isSelected) null else BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(CustomerShape)
            .selectable(selected = isSelected, onClick = onClick, role = Role.RadioButton),
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 64.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(
                selected = isSelected,
                onClick = null,
                colors = RadioButtonDefaults.colors(selectedColor = colors.onSecondaryContainer),
            )
            Text(name, style = MaterialTheme.typography.titleMedium)
        }
    }
}
