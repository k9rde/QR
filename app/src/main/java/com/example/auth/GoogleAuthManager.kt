package com.example.auth

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

object GoogleAuthManager {
    private const val TAG = "GoogleAuthManager"

    suspend fun attemptAutoSignIn(context: Context): Result<FirebaseUser> {
        val webClientId = context.getString(R.string.default_web_client_id)
        if (webClientId.isBlank()) {
            return Result.failure(IllegalStateException("Missing default_web_client_id"))
        }
        return try {
            val credentialManager = CredentialManager.create(context)
            val option = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build()
            val result = credentialManager.getCredential(context = context, request = request)
            handleGoogleCredential(result.credential)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d(TAG, "Silent auto sign-in not available: ${e.javaClass.simpleName}")
            Result.failure(e)
        }
    }

    suspend fun signInWithGoogle(activityContext: Context): Result<FirebaseUser> {
        val webClientId = activityContext.getString(R.string.default_web_client_id)
        if (webClientId.isBlank()) {
            return Result.failure(IllegalStateException("إعدادات Google Sign-In غير مكتملة."))
        }
        return try {
            val credentialManager = CredentialManager.create(activityContext)
            val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInWithGoogleOption)
                .build()
            val result = credentialManager.getCredential(
                context = activityContext,
                request = request
            )
            handleGoogleCredential(result.credential)
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            Log.w(
                TAG,
                "Google Sign-In cancelled (check Credential Manager / SHA-1 config if unexpected)",
                e
            )
            Result.failure(
                IllegalStateException("تم إلغاء تسجيل الدخول. يرجى اختيار حساب Google للمتابعة.")
            )
        } catch (e: NoCredentialException) {
            Log.w(TAG, "No Google credential found on device", e)
            Result.failure(
                IllegalStateException("لا يوجد حساب Google مسجل على الجهاز. أضف حساباً من إعدادات الجهاز.")
            )
        } catch (e: GetCredentialException) {
            Log.e(TAG, "Credential Manager error: ${e.type} - ${e.message}", e)
            Result.failure(
                IllegalStateException("تعذر إتمام تسجيل الدخول بحساب Google. حاول مرة أخرى.")
            )
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected sign-in error", e)
            Result.failure(
                IllegalStateException(e.localizedMessage ?: "حدث خطأ أثناء تسجيل الدخول.")
            )
        }
    }

    private suspend fun handleGoogleCredential(
        credential: androidx.credentials.Credential
    ): Result<FirebaseUser> {
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
            val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
            val authResult = Firebase.auth.signInWithCredential(firebaseCred).await()
            val user = authResult.user
                ?: return Result.failure(IllegalStateException("فشل استلام بيانات المستخدم من Google."))
            return Result.success(user)
        }
        return Result.failure(IllegalStateException("نوع بيانات الاعتماد غير مدعوم."))
    }

    suspend fun signOut(context: Context) {
        withContext(NonCancellable) {
            try {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear credential state", e)
            }
            Firebase.auth.signOut()
        }
    }
}
