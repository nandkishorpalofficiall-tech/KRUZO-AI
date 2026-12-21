package com.example.firebase

import android.util.Log
import com.example.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write")
}

/**
 * Logs structured, PII-free Firestore error diagnostics (no emails, display names,
 * photo URLs, tokens, or UIDs), then rethrows the original exception.
 */
fun handleFirestoreError(
    error: Throwable,
    operationType: OperationType,
    path: String?
): Nothing {
    if (error is CancellationException) throw error

    val user = Firebase.auth.currentUser
    val safePath = path
        ?.replace(Regex("/users/[^/]+"), "/users/{uid}")
        ?.replace(Regex("^users/[^/]+"), "users/{uid}")

    val errJson = JSONObject().apply {
        put("errorType", error.javaClass.simpleName)
        put("operationType", operationType.value)
        put("path", safePath ?: JSONObject.NULL)
        put("signedIn", user != null)
        put("emailVerified", user?.isEmailVerified == true)
        if (BuildConfig.DEBUG) {
            put("debugMessage", error.message ?: "")
        }
    }
    if (BuildConfig.DEBUG) {
        Log.e("FirestoreError", errJson.toString(), error)
    } else {
        Log.e("FirestoreError", errJson.toString())
    }
    throw error
}
