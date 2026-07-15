package com.example.cylinderlog.utils

import android.os.Bundle
import com.example.cylinderlog.data.ReceiptSource
import com.example.cylinderlog.data.ReceiptStatus
import com.example.cylinderlog.data.ReceiptType
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.ktx.analytics
import com.google.firebase.crashlytics.ktx.crashlytics
import com.google.firebase.ktx.Firebase

object AnalyticsHelper {

    private val analytics: FirebaseAnalytics
        get() = Firebase.analytics

    fun logLogin(success: Boolean, errorMessage: String? = null) {
        analytics.logEvent(
            EVENT_LOGIN,
            Bundle().apply {
                putBoolean(PARAM_SUCCESS, success)
                errorMessage?.let { putString(PARAM_ERROR, it.take(100)) }
            }
        )
    }

    fun logLogout() {
        analytics.logEvent(EVENT_LOGOUT, null)
    }

    fun logScreenView(screenName: String) {
        analytics.logEvent(
            FirebaseAnalytics.Event.SCREEN_VIEW,
            Bundle().apply {
                putString(FirebaseAnalytics.Param.SCREEN_NAME, screenName)
                putString(FirebaseAnalytics.Param.SCREEN_CLASS, screenName)
            }
        )
    }

    fun logReceiptsAdded(
        count: Int,
        type: ReceiptType,
        status: ReceiptStatus,
        source: ReceiptSource,
    ) {
        analytics.logEvent(
            EVENT_RECEIPTS_ADDED,
            Bundle().apply {
                putInt(PARAM_COUNT, count)
                putString(PARAM_TYPE, type.name)
                putString(PARAM_STATUS, status.name)
                putString(PARAM_SOURCE, source.name)
            }
        )
    }

    fun logReceiptUpdated(type: ReceiptType) {
        analytics.logEvent(
            EVENT_RECEIPT_UPDATED,
            Bundle().apply {
                putString(PARAM_TYPE, type.name)
            }
        )
    }

    fun logReceiptCompleted(type: ReceiptType, restored: Boolean) {
        analytics.logEvent(
            EVENT_RECEIPT_COMPLETED,
            Bundle().apply {
                putString(PARAM_TYPE, type.name)
                putBoolean(PARAM_RESTORED, restored)
            }
        )
    }

    fun logReceiptsAutoDeleted(count: Int) {
        analytics.logEvent(
            EVENT_RECEIPTS_AUTO_DELETED,
            Bundle().apply {
                putInt(PARAM_COUNT, count)
            }
        )
    }

    fun logFirestoreError(operation: String, error: Throwable) {
        analytics.logEvent(
            EVENT_FIRESTORE_ERROR,
            Bundle().apply {
                putString(PARAM_OPERATION, operation)
                putString(PARAM_ERROR, error.message?.take(100) ?: "unknown")
            }
        )
        Firebase.crashlytics.recordException(error)
    }

    fun setUserId(userId: String?) {
        analytics.setUserId(userId)
        Firebase.crashlytics.setUserId(userId ?: "")
    }

    private const val EVENT_LOGIN = "login"
    private const val EVENT_LOGOUT = "logout"
    private const val EVENT_RECEIPTS_ADDED = "receipts_added"
    private const val EVENT_RECEIPT_UPDATED = "receipt_updated"
    private const val EVENT_RECEIPT_COMPLETED = "receipt_completed"
    private const val EVENT_RECEIPTS_AUTO_DELETED = "receipts_auto_deleted"
    private const val EVENT_FIRESTORE_ERROR = "firestore_error"

    private const val PARAM_SUCCESS = "success"
    private const val PARAM_ERROR = "error"
    private const val PARAM_COUNT = "count"
    private const val PARAM_TYPE = "type"
    private const val PARAM_STATUS = "status"
    private const val PARAM_SOURCE = "source"
    private const val PARAM_RESTORED = "restored"
    private const val PARAM_OPERATION = "operation"
}
