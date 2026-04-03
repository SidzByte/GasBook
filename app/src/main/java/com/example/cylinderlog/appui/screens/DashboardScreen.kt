package com.example.cylinderlog.appui.screens


import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.cylinderlog.data.ReceiptType

@Composable
fun DashboardScreen(
    onNavigateToList: (ReceiptType) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "GasBook Dashboard",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(top = 100.dp)
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Button 1: Consumer IDs
        Button(
            onClick = { onNavigateToList(ReceiptType.ConsumerId) },
            modifier = Modifier.fillMaxWidth().height(80.dp),
            shape = MaterialTheme.shapes.large
        ) {
            Icon(Icons.Default.Person, contentDescription = null)
            Spacer(modifier = Modifier.width(16.dp))
            Text("Consumer ID List", style = MaterialTheme.typography.titleLarge)
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Button 2: Phone Numbers
        Button(
            onClick = { onNavigateToList(ReceiptType.PhoneNumber) },
            modifier = Modifier.fillMaxWidth().height(80.dp),
            shape = MaterialTheme.shapes.large
        ) {
            Icon(Icons.Default.Phone, contentDescription = null)
            Spacer(modifier = Modifier.width(16.dp))
            Text("Phone Number List", style = MaterialTheme.typography.titleLarge)
        }
    }
}
@Preview(showBackground = true, showSystemUi = true)
@Composable
fun DashboardScreenPreview() {
    MaterialTheme {
        DashboardScreen(
            onNavigateToList = {} // Empty action
        )
    }
}