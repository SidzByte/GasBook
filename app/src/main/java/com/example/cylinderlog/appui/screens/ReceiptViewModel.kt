package com.example.cylinderlog.appui.screens

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cylinderlog.data.Receipt
import com.example.cylinderlog.data.ReceiptSource
import com.example.cylinderlog.data.ReceiptStatus
import com.example.cylinderlog.data.ReceiptType
import com.example.cylinderlog.utils.AnalyticsHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Date

class ReceiptViewModel : ViewModel() {

    private val db = Firebase.firestore
    private val RECEIPTS_COLLECTION = "receipts"

    private val _receiptList = MutableStateFlow<List<Receipt>>(emptyList())
    val receiptList = _receiptList.asStateFlow()

    private var snapshotListener: ListenerRegistration? = null
    private val authStateListener = FirebaseAuth.AuthStateListener { auth ->
        val user = auth.currentUser
        if (user != null) {
            listenForUserReceipts(user.uid)
        } else {
            cleanup()
        }
    }

    init {
        FirebaseAuth.getInstance().addAuthStateListener(authStateListener)
    }

    private fun listenForUserReceipts(userId: String) {
        snapshotListener?.remove()

        snapshotListener = db.collection(RECEIPTS_COLLECTION)
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w("Firestore", "Listen failed.", error)
                    AnalyticsHelper.logFirestoreError("listen", error)
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    val receipts = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(Receipt::class.java)?.apply {
                            documentId = doc.id
                        }
                    }
                    _receiptList.value = receipts
                    deleteOldReceipts(receipts)
                }
            }
    }

    private fun deleteOldReceipts(receipts: List<Receipt>) {
        val now = System.currentTimeMillis()
        val oneWeekMillis = 7L * 24 * 60 * 60 * 1000 
        
        val oldReceipts = receipts.filter { receipt ->
            receipt.isCompleted && receipt.completedAt != null && (now - receipt.completedAt.time > oneWeekMillis)
        }
        
        if (oldReceipts.isNotEmpty()) {
            val batch = db.batch()
            oldReceipts.forEach { receipt ->
                val docRef = db.collection(RECEIPTS_COLLECTION).document(receipt.documentId)
                batch.delete(docRef)
            }
            batch.commit()
                .addOnSuccessListener {
                    AnalyticsHelper.logReceiptsAutoDeleted(oldReceipts.size)
                }
                .addOnFailureListener { e ->
                    Log.e("Firestore", "Auto-delete failed", e)
                    AnalyticsHelper.logFirestoreError("auto_delete", e)
                }
        }
    }

    private fun cleanup() {
        snapshotListener?.remove()
        snapshotListener = null
        _receiptList.value = emptyList()
    }

    override fun onCleared() {
        super.onCleared()
        FirebaseAuth.getInstance().removeAuthStateListener(authStateListener)
        cleanup()
    }

    fun addReceipts(rawText: String, status: ReceiptStatus, source: ReceiptSource, type: ReceiptType, remark: String, manualDate: Date?) {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        
        viewModelScope.launch {
            val trimmedRemark = remark.trim()
            val newReceipts = rawText.trim().lines().mapNotNull { line ->
                val trimmedLine = line.trim()
                if (trimmedLine.isBlank()) return@mapNotNull null
                
                if (type == ReceiptType.ConsumerId) {
                    val firstLetterIdx = trimmedLine.indexOfFirst { it.isLetter() }
                    if (firstLetterIdx != -1 && firstLetterIdx != 0) {
                        val id = trimmedLine.substring(0, firstLetterIdx).trim()
                        val name = trimmedLine.substring(firstLetterIdx).trim()
                        Receipt(
                            userId = userId,
                            id = id, 
                            name = name, 
                            status = status, 
                            source = source, 
                            type = type, 
                            remark = trimmedRemark,
                            createdAt = manualDate ?: Date() // Use manual date or Now
                        )
                    } else null
                } else {
                    val phoneRegex = Regex("\\b\\d{10}\\b")
                    val match = phoneRegex.find(trimmedLine)
                    if (match != null) {
                        val phone = match.value
                        val name = trimmedLine.replace(phone, "").trim()
                        Receipt(
                            userId = userId,
                            phoneNumber = phone, 
                            name = name, 
                            status = status, 
                            source = source, 
                            type = type, 
                            remark = trimmedRemark,
                            createdAt = manualDate ?: Date() // Use manual date or Now
                        )
                    } else null
                }
            }

            // --- OPTIMIZATION: USE BATCH WRITES ---
            if (newReceipts.isNotEmpty()) {
                val batch = db.batch()
                newReceipts.forEach { receipt ->
                    val docRef = db.collection(RECEIPTS_COLLECTION).document()
                    batch.set(docRef, receipt)
                }
                batch.commit()
                    .addOnSuccessListener {
                        Log.d("Firestore", "Batch added successfully")
                        AnalyticsHelper.logReceiptsAdded(
                            count = newReceipts.size,
                            type = type,
                            status = status,
                            source = source,
                        )
                    }
                    .addOnFailureListener { e ->
                        Log.e("Firestore", "Batch add failed", e)
                        AnalyticsHelper.logFirestoreError("batch_add", e)
                    }
            }
        }
    }

    fun updateReceipt(receipt: Receipt) {
        if (receipt.documentId.isBlank()) return
        val updates = mutableMapOf<String, Any>(
            "name" to receipt.name.trim(),
            "id" to receipt.id.trim(),
            "phoneNumber" to receipt.phoneNumber.trim(),
            "status" to receipt.status,
            "source" to receipt.source,
            "remark" to receipt.remark.trim(),
            "createdAt" to (receipt.createdAt ?: Date())
        )

        viewModelScope.launch {
            db.collection(RECEIPTS_COLLECTION).document(receipt.documentId)
                .update(updates)
                .addOnSuccessListener {
                    AnalyticsHelper.logReceiptUpdated(receipt.type)
                }
                .addOnFailureListener { e ->
                    Log.e("Firestore", "Update failed", e)
                    AnalyticsHelper.logFirestoreError("update", e)
                }
        }
    }

    fun toggleReceiptCompleted(receipt: Receipt) {
        if (receipt.documentId.isBlank()) return
        val isNowCompleted = !receipt.isCompleted
        val updates = if (isNowCompleted) {
            mapOf("isCompleted" to true, "completedAt" to java.util.Date())
        } else {
            mapOf("isCompleted" to false, "completedAt" to null)
        }
        viewModelScope.launch {
            db.collection(RECEIPTS_COLLECTION).document(receipt.documentId)
                .update(updates)
                .addOnSuccessListener {
                    AnalyticsHelper.logReceiptCompleted(
                        type = receipt.type,
                        restored = !isNowCompleted,
                    )
                }
                .addOnFailureListener { e ->
                    Log.e("Firestore", "Toggle failed", e)
                    AnalyticsHelper.logFirestoreError("toggle", e)
                }
        }
    }
}
