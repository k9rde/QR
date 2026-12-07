package com.example.data.remote

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import org.json.JSONObject

enum class OperationType {
    CREATE, UPDATE, DELETE, GET, LIST, WRITE
}

fun handleFirestoreError(
    error: Exception,
    operationType: OperationType,
    path: String?
) {
    val auth = Firebase.auth
    val user = auth.currentUser
    val code = (error as? FirebaseFirestoreException)?.code?.name ?: error.javaClass.simpleName
    val errInfo = JSONObject().apply {
        put("error", error.message ?: "Unknown Firestore error")
        put("code", code)
        put("operationType", operationType.name.lowercase())
        put("path", path ?: JSONObject.NULL)
        put(
            "authInfo",
            JSONObject().apply {
                put("userId", user?.uid ?: JSONObject.NULL)
                put("email", user?.email ?: JSONObject.NULL)
                put(
                    "providerInfo",
                    user?.providerData?.map {
                        JSONObject().apply {
                            put("providerId", it.providerId)
                            put("displayName", it.displayName ?: JSONObject.NULL)
                            put("email", it.email ?: JSONObject.NULL)
                        }
                    } ?: emptyList<JSONObject>()
                )
            }
        )
    }.toString()
    Log.e("FirestoreError", errInfo, error)
}
