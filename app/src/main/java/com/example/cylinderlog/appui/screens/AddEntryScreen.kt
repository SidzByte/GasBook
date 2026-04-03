package com.example.cylinderlog.appui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.cylinderlog.data.ReceiptSource
import com.example.cylinderlog.data.ReceiptStatus
import com.example.cylinderlog.data.ReceiptType
import com.example.cylinderlog.utils.DateUtils
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class) // Needed for SegmentedButton and DatePicker
@Composable
fun AddEntryScreen (
    onSave: (String, ReceiptStatus, ReceiptSource, String, Date?) -> Unit,
    hintText : String,
    receiptType: ReceiptType
){
    var text by remember { mutableStateOf("") }
    var selectedStatus by remember { mutableStateOf(ReceiptStatus.Offline) }
    var selectedSource by remember { mutableStateOf(ReceiptSource.MyBooked) }
    var remark by remember { mutableStateOf("") }
    
    var selectedDate by remember { mutableStateOf<Date?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    // --- PREVIEW STATE ---
    var showPreviewDialog by remember { mutableStateOf(false) }
    var parsedReceiptsForPreview by remember { mutableStateOf<List<ParsedPreviewItem>>(emptyList()) }

    // --- DATE PICKER DIALOG ---
    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedDate?.time ?: System.currentTimeMillis(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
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
                        selectedDate = Date(millis)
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

    // --- PREVIEW DIALOG ---
    if (showPreviewDialog) {
        AlertDialog(
            onDismissRequest = { showPreviewDialog = false },
            title = {
                Text(
                    text = "Confirm Entries (${parsedReceiptsForPreview.size})",
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "The following ${parsedReceiptsForPreview.size} receipts will be created:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 400.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(parsedReceiptsForPreview) { item ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (receiptType == ReceiptType.ConsumerId) "ID: ${item.secondary}" else "Phone: ${item.secondary}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                    
                    if (parsedReceiptsForPreview.isEmpty()) {
                        Text(
                            text = "No valid entries found! Please check your input format.",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSave(text, selectedStatus, selectedSource, remark, selectedDate)
                        text = ""
                        remark = ""
                        selectedDate = null
                        showPreviewDialog = false
                    },
                    enabled = parsedReceiptsForPreview.isNotEmpty()
                ) {
                    Text("CONFIRM & SAVE")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPreviewDialog = false }) {
                    Text("CANCEL")
                }
            }
        )
    }

    Column (
        modifier = Modifier
            .fillMaxSize()
            .padding(end = 16.dp, start = 16.dp),
        verticalArrangement = Arrangement. spacedBy(8.dp)
    ){

        Text("Select Status", style = MaterialTheme.typography.titleMedium)

        SingleChoiceSegmentedButtonRow (modifier = Modifier.fillMaxWidth()){
            SegmentedButton(
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                onClick = {selectedStatus = ReceiptStatus.Offline},
                selected = selectedStatus == ReceiptStatus.Offline
            ) {
                Text("Offline")
            }
            SegmentedButton(
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                onClick = {selectedStatus = ReceiptStatus.Online},
                selected = selectedStatus == ReceiptStatus.Online
            ) {
                Text("Online")
            }
        }
        
        Text("Select Source", style = MaterialTheme.typography.titleMedium)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                onClick = { selectedSource = ReceiptSource.OtherBooks },
                selected = selectedSource == ReceiptSource.OtherBooks
            ) {
                Text("Other Books")
            }
            SegmentedButton(
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                onClick = { selectedSource = ReceiptSource.MyBooked },
                selected = selectedSource == ReceiptSource.MyBooked
            ) {
                Text("My Booked")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Receipt Date:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = selectedDate?.let { DateUtils.formatDate(it) } ?: "Please Select Date",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (selectedDate == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                )
            }
            IconButton(onClick = { showDatePicker = true }) {
                Icon(
                    imageVector = Icons.Default.DateRange, 
                    contentDescription = "Pick Date",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
            }
        }

        OutlinedTextField(
            value = remark,
            onValueChange = {
                if (it.length <= 10) remark = it
            },
            label = { Text("Remark (Optional, Max 10)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        OutlinedTextField(
            value = text,
            onValueChange = {text = it},
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            label = { Text(hintText)}
        )
        
        Button(
            onClick = {
                // Parse text to show preview first
                parsedReceiptsForPreview = parseTextForPreview(text, receiptType)
                showPreviewDialog = true
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = text.isNotBlank() && selectedDate != null
        ) {
            Text("SAVE ENTRIES")
        }
    }
}

// --- HELPER FOR PREVIEW DATA ---
data class ParsedPreviewItem(val secondary: String, val name: String)

private fun parseTextForPreview(rawText: String, type: ReceiptType): List<ParsedPreviewItem> {
    return rawText.trim().lines().mapNotNull { line ->
        val trimmedLine = line.trim()
        if (trimmedLine.isBlank()) return@mapNotNull null
        
        if (type == ReceiptType.ConsumerId) {
            val firstLetterIdx = trimmedLine.indexOfFirst { it.isLetter() }
            if (firstLetterIdx != -1 && firstLetterIdx != 0) {
                val id = trimmedLine.substring(0, firstLetterIdx).trim()
                val name = trimmedLine.substring(firstLetterIdx).trim()
                ParsedPreviewItem(id, name)
            } else null
        } else {
            val phoneRegex = Regex("\\b\\d{10}\\b")
            val match = phoneRegex.find(trimmedLine)
            if (match != null) {
                val phone = match.value
                val name = trimmedLine.replace(phone, "").trim()
                ParsedPreviewItem(phone, name)
            } else null
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun AddEntryScreenPreview(){
    MaterialTheme{
        AddEntryScreen(
            onSave = {_,_,_,_,_ ->},
            hintText = "Paste: ConsumerID Name (e.g. '1234 Rahul')",
            receiptType = ReceiptType.ConsumerId
        )
    }
}
