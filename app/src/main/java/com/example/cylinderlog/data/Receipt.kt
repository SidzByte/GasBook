package com.example.cylinderlog.data
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

enum class ReceiptStatus{
    Online,
    Offline
}

enum class ReceiptSource{
    MyBooked,
    OtherBooks
}

enum class ReceiptType {
    ConsumerId,
    PhoneNumber
}

data class Receipt(
    @get:Exclude
    var documentId: String = "",
    
    // --- NEW: Identify the owner ---
    val userId: String = "",

    @ServerTimestamp
    val createdAt: Date? = null,
    val completedAt: Date? = null,
    val id: String = "", 
    @get:PropertyName("isCompleted")
    val isCompleted: Boolean = false,
    val name: String = "",
    val phoneNumber: String = "", 
    val source: ReceiptSource = ReceiptSource.OtherBooks,
    val status: ReceiptStatus = ReceiptStatus.Offline,
    val type: ReceiptType = ReceiptType.ConsumerId, 
    val remark: String = "",
)
