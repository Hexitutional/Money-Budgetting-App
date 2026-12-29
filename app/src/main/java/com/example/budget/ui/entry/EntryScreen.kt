package com.example.budget.ui.entry

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.budget.R
import com.example.budget.ui.theme.BudgetTheme

/** Placeholder Entry screen; the category grid and keypad arrive in a later milestone. */
@Composable
fun EntryScreen(
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        TextButton(
            onClick = onCancel,
            modifier = Modifier.align(Alignment.TopStart),
        ) {
            Text(text = stringResource(R.string.action_cancel))
        }
        Text(
            text = stringResource(R.string.entry_title_add),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.align(Alignment.TopCenter),
        )
        Text(
            text = stringResource(R.string.entry_placeholder),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.align(Alignment.Center),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun EntryScreenPreview() {
    BudgetTheme {
        EntryScreen(onCancel = {})
    }
}
