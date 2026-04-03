package com.example.cylinderlog.appui.screens

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.cylinderlog.data.Receipt
import com.example.cylinderlog.data.ReceiptSource
import com.example.cylinderlog.data.ReceiptStatus
import com.example.cylinderlog.data.ReceiptType
import com.example.cylinderlog.utils.DateUtils
import java.util.Date


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditReceiptDialog(
    receipt: Receipt,
    onDismiss: () -> Unit,
    onSave: (Receipt) -> Unit
) {
    // 1. STATE
    var name by remember(receipt) { mutableStateOf(receipt.name) }
    var selectedStatus by remember(receipt) { mutableStateOf(receipt.status) }
    var selectedSource by remember(receipt) { mutableStateOf(receipt.source) }

    // Date State (Defaults to existing date)
    var selectedDate by remember(receipt) { mutableStateOf(receipt.createdAt) }
    var showDatePicker by remember { mutableStateOf(false) }

    // Helper for inputs
    var secondaryInput by remember(receipt) {
        mutableStateOf(if (receipt.type == ReceiptType.ConsumerId) receipt.id else receipt.phoneNumber)
    }
    val secondaryLabel = if (receipt.type == ReceiptType.ConsumerId) "Consumer ID" else "Phone Number"
    var remark by remember(receipt) { mutableStateOf(receipt.remark) }

    // 2. DATE PICKER DIALOG (Shows up when requested)
    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedDate?.time ?: System.currentTimeMillis(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    // Allow dates only up to 1 day after the present day
                    val oneDayAfter = System.currentTimeMillis() + (24 * 60 * 60 * 1000)
                    return utcTimeMillis <= oneDayAfter
                }
            }
        )

        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        selectedDate = Date(millis) // Convert back to Java Date
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // 3. MAIN DIALOG
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Receipt") },
        text = {
            ReceiptFormContent(
                name = name,
                onNameChange = { name = it },
                secondaryInput = secondaryInput,
                onSecondaryInputChange = { input ->
                    if (receipt.type == ReceiptType.PhoneNumber) {
                        if (input.all { it.isDigit() } && input.length <= 10) secondaryInput = input
                    } else {
                        secondaryInput = input
                    }
                },
                secondaryLabel = secondaryLabel,
                isPhoneType = receipt.type == ReceiptType.PhoneNumber,
                selectedStatus = selectedStatus,
                onStatusChange = { selectedStatus = it },
                selectedSource = selectedSource,
                onSourceChange = { selectedSource = it },
                // --- Pass Date Info ---
                selectedDate = selectedDate,
                onDateClick = { showDatePicker = true },
                remark = remark,
                onRemarkChange = { if (it.length <= 10) remark = it }
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val updatedReceipt = receipt.copy(
                        name = name,
                        status = selectedStatus,
                        source = selectedSource,
                        id = if (receipt.type == ReceiptType.ConsumerId) secondaryInput else receipt.id,
                        phoneNumber = if (receipt.type == ReceiptType.PhoneNumber) secondaryInput else receipt.phoneNumber,
                        // Update the date!
                        createdAt = selectedDate,
                        remark = remark
                    )
                    onSave(updatedReceipt)
                },
                enabled = name.isNotBlank() && secondaryInput.isNotBlank() &&
                        (receipt.type != ReceiptType.PhoneNumber || secondaryInput.length == 10) &&
                        selectedDate != null // Requirement: must have a date
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

// --- NEW COMPOSABLE: JUST THE UI (Easy to Preview!) ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptFormContent(
    name: String,
    onNameChange: (String) -> Unit,
    secondaryInput: String,
    onSecondaryInputChange: (String) -> Unit,
    secondaryLabel: String,
    isPhoneType: Boolean,
    selectedStatus: ReceiptStatus,
    onStatusChange: (ReceiptStatus) -> Unit,
    selectedSource: ReceiptSource,
    onSourceChange: (ReceiptSource) -> Unit,
    selectedDate: Date?,
    onDateClick: () -> Unit,
    remark: String,
    onRemarkChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Name Field
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            label = { Text("Consumer Name") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true

        )

        // ID or Phone Field
        OutlinedTextField(
            value = secondaryInput,
            onValueChange = onSecondaryInputChange,
            label = { Text(secondaryLabel) },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(
                keyboardType = if (isPhoneType) KeyboardType.Number else KeyboardType.Text
            )
        )
        OutlinedTextField(
            value = remark,
            onValueChange = onRemarkChange,
            label = {Text ("Remark (Max 10)")},
            modifier = Modifier.fillMaxWidth(),
            singleLine = true

        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Date:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = selectedDate?.let { DateUtils.formatDate(it) }
                        ?: "Please Select Date",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selectedDate == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            TextButton(onClick = onDateClick) {
                Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(28.dp))
                Text(" Change")
            }
        }
        Divider()

        // Status Toggles
        Text("Select Status", style = MaterialTheme.typography.titleMedium)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                onClick = { onStatusChange(ReceiptStatus.Offline) },
                selected = selectedStatus == ReceiptStatus.Offline
            ) { Text("Offline") }
            SegmentedButton(
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                onClick = { onStatusChange(ReceiptStatus.Online) },
                selected = selectedStatus == ReceiptStatus.Online
            ) { Text("Online") }
        }

        // Source Toggles
        Text("Select Source", style = MaterialTheme.typography.titleMedium)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                onClick = { onSourceChange(ReceiptSource.OtherBooks) },
                selected = selectedSource == ReceiptSource.OtherBooks) { Text("Other Books") }
            SegmentedButton(
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                onClick = { onSourceChange(ReceiptSource.MyBooked) },
                selected = selectedSource == ReceiptSource.MyBooked
            ) { Text("My Booked") }
        }
    }
}

@Preview(name = "Full Mock Dialog", showBackground = true)
@Composable
fun FullDialogPreview() {
    MaterialTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.6f)),
            contentAlignment = androidx.compose.ui.Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .padding(16.dp),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = AlertDialogDefaults.containerColor)
            ) {
                Column(modifier = Modifier.padding(24.dp)) {

                    Text(
                        text = "Edit Receipt",
                        style = MaterialTheme.typography.headlineSmall,
                        color = AlertDialogDefaults.titleContentColor
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    val sampleDate = Date()

                    ReceiptFormContent(
                        name = "Rahul Singh",
                        onNameChange = {},
                        secondaryInput = "9876543210",
                        onSecondaryInputChange = {},
                        secondaryLabel = "Phone Number",
                        isPhoneType = true,
                        selectedStatus = ReceiptStatus.Offline,
                        onStatusChange = {},
                        selectedSource = ReceiptSource.OtherBooks,
                        onSourceChange = {},
                        selectedDate = sampleDate,
                        onDateClick = {},
                        remark = "Sample Remark",
                        onRemarkChange = {}
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = {}) { Text("Cancel") }
                        TextButton(onClick = {}) { Text("Save") }
                    }
                }
            }
        }
    }
}
