package com.example.cylinderlog.appui.screens

import android.nfc.Tag
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.Dimension
import com.example.cylinderlog.data.Receipt
import com.example.cylinderlog.data.ReceiptStatus
import com.example.cylinderlog.data.ReceiptType
import com.example.cylinderlog.utils.DateUtils
import kotlinx.coroutines.delay
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen (
    // We pass the list of receipts to this screen
    receipts: List<Receipt>,
    onUpdateReceipt: (Receipt) -> Unit,
    onToggleCompleted: (Receipt) -> Unit,
    currentType: ReceiptType, // We use this to know what type to Add
    onAddClick: () -> Unit // New callback for the FAB
) {

    var editingReceipt by remember { mutableStateOf<Receipt?>(null) }
    var showUndoDialog by remember { mutableStateOf<Receipt?>(null) }
    var receiptToDelete by remember { mutableStateOf<Receipt?>(null) }

    // --- NEW: CALENDAR STATE ---
    var showDatePicker by remember { mutableStateOf(false) }
    var selectedDateMillis by remember { mutableStateOf<Long?>(null) }
    val datePickerState = rememberDatePickerState()


    var showHistoryView by remember { mutableStateOf(false) }

    // --- NEW: SEARCH STATE ---
    var searchQuery by remember { mutableStateOf("") }
    var isSearchActive by remember { mutableStateOf(false) }

    // This variable will update every 1 second
    var timeTrigger by remember { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000) // Wait 1 second (For testing)
            // For production (24h rule), changing this to 1 minute (60000) is better for battery.

            timeTrigger = System.currentTimeMillis() // Update the trigger
        }
    }

    // --- 24 HOUR LOGIC & SORTING ---
    val processedList = remember(receipts, showHistoryView, selectedDateMillis, searchQuery, timeTrigger) {

        val now = timeTrigger
        //val oneDayMillis = 24 * 60 * 60 * 1000 // 24 hours in milliseconds
        val oneDayMillis = 10 * 1000 // 10 sec

        // 1. Filter based on View (Active vs History)
        val viewFiltered = receipts.filter { receipt ->
            if (showHistoryView) {
                // HISTORY VIEW: Show items deleted MORE than 24 hours ago
                receipt.isCompleted &&
                        (receipt.completedAt != null && (now - receipt.completedAt.time > oneDayMillis))
            } else {
                // ACTIVE VIEW: Show Active Items OR Items deleted LESS than 24 hours ago
                !receipt.isCompleted ||
                        (receipt.isCompleted && receipt.completedAt != null && (now - receipt.completedAt.time <= oneDayMillis))
            }
        }

        // 2. Filter based on Calendar Date (if selected)
        val dateFiltered = if (selectedDateMillis != null) {
            viewFiltered.filter {receipt -> DateUtils.isSameDay(receipt.createdAt, selectedDateMillis) }
        } else {
            viewFiltered
        }

        // 3. Filter based on Search Query
        val searchFiltered = if (searchQuery.isNotBlank()) {
            dateFiltered.filter { receipt ->
                receipt.name.contains(searchQuery, ignoreCase = true) ||
                        receipt.id.contains(searchQuery, ignoreCase = true) ||
                        receipt.phoneNumber.contains(searchQuery, ignoreCase = true)
            }
        } else {
            dateFiltered
        }

        // 4. SORTING (The visual trick)
        // We sort so that 'isCompleted = false' comes FIRST, and 'true' sinks to BOTTOM.
        searchFiltered.sortedWith(compareBy<Receipt> { it.isCompleted }.thenByDescending { it.createdAt })
    }


    // --- DIALOGS ---

    // 1. Date Picker Dialog
    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    selectedDateMillis = datePickerState.selectedDateMillis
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

    // 2. Edit Dialog
    editingReceipt?.let { receiptToEdit ->
        EditReceiptDialog(
            receipt = receiptToEdit,
            onDismiss = { editingReceipt = null },
            onSave = { updatedReceipt ->
                onUpdateReceipt(updatedReceipt)
                editingReceipt = null
            }
        )
    }

    // 3. Undo Dialog
    showUndoDialog?.let { receiptToUndo ->
        AlertDialog(
            onDismissRequest = { showUndoDialog = null },
            title = { Text("Restore Receipt?") },
            text = { Text("Do you want to mark this receipt as active again?") },
            confirmButton = {
                TextButton(onClick = {
                    onToggleCompleted(receiptToUndo)
                    showUndoDialog = null
                }) { Text("Restore") }
            },
            dismissButton = {
                TextButton(onClick = { showUndoDialog = null }) { Text("Cancel") }
            }
        )
    }

    // 4. Delete Confirmation Dialog
    receiptToDelete?.let { receipt ->
        AlertDialog(
            onDismissRequest = { receiptToDelete = null },
            title = { Text("Complete Receipt?") },
            text = { Text("Are you sure you want to mark '${receipt.name}' as completed?") },
            confirmButton = {
                TextButton(onClick = {
                    onToggleCompleted(receipt)
                    receiptToDelete = null
                }) {
                    Text("Yes, Complete")
                }
            },
            dismissButton = {
                TextButton(onClick = { receiptToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            if (isSearchActive) {
                // --- SEARCH BAR TOP APP BAR ---
                TopAppBar(
                    title = {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search by name, ID or phone...") },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).padding(end = 10.dp),
                            singleLine = true,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                disabledContainerColor = Color.Transparent,
                            ),
                            trailingIcon = {
                                IconButton(onClick = {
                                    searchQuery = ""
                                    isSearchActive = false
                                }) {
                                    Icon(Icons.Default.Close, contentDescription = "Close Search")
                                }
                            }
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                )
            } else {
                // --- ORIGINAL TOP BAR ---
                TopAppBar(
                    modifier = Modifier.height(48.dp),
                    windowInsets = WindowInsets(0),
                    title = {
                        Column(
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                        ) {
                            Text(
                                text = if (showHistoryView) "Deleted Items" else "Active Receipts"
                            )
                        }
                    },
                    actions = {
                        // Search Button
                        IconButton(onClick = { isSearchActive = true }) {
                            Icon(Icons.Default.Search, contentDescription = "Search",
                                modifier = Modifier.size(44.dp))
                        }

                        // Toggle Button
                        IconButton(onClick = { showHistoryView = !showHistoryView },
                            modifier = Modifier.padding(end = 28.dp)) {
                            Icon(
                                imageVector = if (showHistoryView) Icons.Default.List else Icons.Default.Delete,
                                contentDescription = "Toggle History",
                                tint = if (showHistoryView) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(54.dp)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                )
            }
        },
        floatingActionButton = {
            if (!showHistoryView){
                FloatingActionButton(onClick = onAddClick) {
                    Icon(Icons.Default.Add, contentDescription = "Add Entry")
                }
            }
        }
    ) { paddingValues ->

        Column(modifier = Modifier.padding(top = paddingValues.calculateTopPadding())) {

            // --- NEW: HISTORY / FILTER BAR ---
            if (!isSearchActive) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(10.dp).padding(start = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "History Filter",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            text = if (selectedDateMillis != null)
                                DateUtils.formatDate(selectedDateMillis)
                            else
                                "All Time",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (selectedDateMillis != null) {
                        // Show "Clear" button if filter is active
                        IconButton(onClick = { selectedDateMillis = null },
                            modifier = Modifier.padding(end = 20.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Clear Filter",
                                modifier = Modifier.size(60.dp))
                        }
                    } else {
                        // Show "Calendar" button if no filter
                        IconButton(onClick = { showDatePicker = true },
                            modifier = Modifier.padding(end = 20.dp)) {
                            Icon(Icons.Default.DateRange, contentDescription = "Pick Date",
                                modifier = Modifier.size(56.dp))
                        }
                    }
                }

                Divider()
            }
            // ---------------------------------

            //LIST
            Box(modifier = Modifier.weight(1f)) {
                if (processedList.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                        Text(
                            text = if (searchQuery.isNotEmpty())
                                "No matches found for \"$searchQuery\""
                            else if (selectedDateMillis != null)
                                "No entries found for this date."
                            else
                                "No receipts found.",
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(processedList) { receipt ->
                            ReceiptItem(
                                receipt = receipt,
                                onEditClick = { editingReceipt = receipt },
                                onDeleteClick = { 
                                    if (receipt.isCompleted) {
                                        // If in History, restore immediately
                                        onToggleCompleted(receipt)
                                    } else {
                                        // If Active, ask for confirmation
                                        receiptToDelete = receipt
                                    }
                                },
                                onLongPress = { if (receipt.isCompleted) showUndoDialog = receipt }
                            )
                        }
                    }
                }
            }
        }
    }
}

        // This is the @Composable for a single list item
        @OptIn(ExperimentalFoundationApi::class)
        @Composable
        fun ReceiptItem(
            receipt: Receipt,
            onEditClick: () -> Unit,
            onDeleteClick: () -> Unit,
            onLongPress: () -> Unit
        ){
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = {},
                        onLongClick = onLongPress
                    ),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (receipt.isCompleted)
                        Color.LightGray.copy(alpha = 0.5f)
                    else
                        MaterialTheme.colorScheme.surface
                )
            ) {
                ConstraintLayout(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .alpha(if (receipt.isCompleted) 0.5f else 1f)
                ) {
                    val (mainContent, editIcon, deleteIcon) = createRefs()

                    Column(
                        modifier = Modifier.constrainAs(mainContent) {
                            start.linkTo(parent.start)
                            top.linkTo(parent.top)

                            if (!receipt.isCompleted) {
                                // If active, stop at the Edit Pencil
                                end.linkTo(editIcon.start, margin = 8.dp)
                            } else {
                                // If deleted (pencil is hidden), stop at the Refresh/Trash Icon
                                end.linkTo(deleteIcon.start, margin = 8.dp)
                            }

                            width = Dimension.fillToConstraints
                        },
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Show Date on the card (New little UX touch)
                        Text(
                            text = DateUtils.formatDate(receipt.createdAt),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Text(
                            text = receipt.name,
                            style = MaterialTheme.typography.titleLarge,
                            textDecoration = if (receipt.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                        )

                        // --- NEW: Show correct ID or Phone based on Type ---
                        val subText = if(receipt.type == ReceiptType.ConsumerId)
                            "ID: ${receipt.id}"
                        else
                            "Phone: ${receipt.phoneNumber}"

                        Text(
                            text = subText,
                            style = MaterialTheme.typography.bodyMedium,
                            textDecoration = if (receipt.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // --- UPDATED: Horizontal Scroll for Tags ---
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Tag(text = receipt.source.name)
                            Tag(
                                text = receipt.status.name,
                                color = if (receipt.status == ReceiptStatus.Online) Color(0xFF006400) else Color(0xFF8B0000)
                            )
                            if (receipt.remark.isNotEmpty()) {
                                Tag(
                                    text = receipt.remark,
                                    color = Color(0xFF6200EE) // A nice Purple color
                                )
                            }
                        }
                    }

                    // --- ICON LOGIC (UPDATED) ---

                    // 1. Only show Edit pencil if it's NOT completed (Active)
                    if (!receipt.isCompleted) {
                        IconButton(
                            onClick = onEditClick,
                            modifier = Modifier.constrainAs(editIcon) {
                                top.linkTo(parent.top)
                                end.linkTo(deleteIcon.start)
                            }
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit")
                        }
                    }

                    // 2. The Action Button (Trash OR Restore)
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier.constrainAs(deleteIcon) {
                            top.linkTo(parent.top)
                            end.linkTo(parent.end)
                        }
                    ) {
                        if (receipt.isCompleted) {
                            // Show RESTORE icon if in History
                            Icon(
                                Icons.Default.Refresh,
                                contentDescription = "Restore",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            // Show TRASH icon if in Active
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Delete",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        // --- NEW HELPER COMPOSABLE ---
        @Composable
        fun Tag(text: String, color: Color = MaterialTheme.colorScheme.primary) {
            Surface(
                color = color.copy(alpha = 0.2f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = text,
                    color = color,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1, // Prevent text inside tag from wrapping
                    overflow = TextOverflow.Ellipsis, // Show ... if text is too long
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun HomeScreenPreview() {
    // 1. Create some Fake Data to see how it looks
    val sampleReceipts = listOf(
        // Item 1: Active, Consumer ID type, Offline
        Receipt(
            documentId = "1",
            id = "12345",
            name = "Rahul Singh",
            status = ReceiptStatus.Offline,
            type = ReceiptType.ConsumerId,
            createdAt = Date() // Today
        ),
        // Item 2: Active, Phone type, Online
        Receipt(
            documentId = "2",
            phoneNumber = "9876543210",
            name = "Amit Kumar",
            status = ReceiptStatus.Online,
            type = ReceiptType.PhoneNumber,
            createdAt = Date()
        ),
        // Item 3: Completed/Deleted (To test the gray/strike-through look)
        Receipt(
            documentId = "3",
            id = "55555",
            name = "Deleted Entry",
            status = ReceiptStatus.Offline,
            type = ReceiptType.ConsumerId,
            isCompleted = true,
            createdAt = Date(),
            completedAt = Date()
        )
    )

    // 2. Wrap it in your Theme (optional, but good for colors)
    MaterialTheme {
        HomeScreen(
            receipts = sampleReceipts,
            onUpdateReceipt = {}, // Empty function
            onToggleCompleted = {}, // Empty function
            currentType = ReceiptType.ConsumerId,
            onAddClick = {} // Empty function
        )
    }
}
