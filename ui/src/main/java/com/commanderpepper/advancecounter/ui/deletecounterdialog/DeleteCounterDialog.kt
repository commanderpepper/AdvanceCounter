package com.commanderpepper.advancecounter.ui.deletecounterdialog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

@Composable
fun DeleteCounterDialog(
    modifier: Modifier = Modifier,
    onConfirmClick: () -> Unit,
    onDismissRequest: () -> Unit
){
    AlertDialog(
        modifier = modifier,
        title = {
            Text("Delete Counter", style = MaterialTheme.typography.titleMedium)
        },
        text = {
               Text(text = "Do you want to delete the counter?", style = MaterialTheme.typography.bodyMedium)
        },
        // Material 3 puts the confirm button on top when the buttons stack.
        // Laying them out here keeps "Do Not Delete" first.
        confirmButton = {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(onClick = { onDismissRequest() }) {
                    Text(text = "Do Not Delete")
                }
                Button(onClick = { onConfirmClick() }) {
                    Text(text = "Delete Counter")
                }
            }
        },
        onDismissRequest = onDismissRequest
    )
}

@Preview
@Composable
fun DeleteCounterDialogPreview(){
    DeleteCounterDialog(onConfirmClick = { }) {
        
    }
}