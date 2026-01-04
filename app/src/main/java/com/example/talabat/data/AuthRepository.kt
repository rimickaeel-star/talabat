package com.example.talabat.data

import android.app.Activity
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import java.util.concurrent.TimeUnit

class AuthRepository {
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private var verificationId: String? = null
    private var resendToken: PhoneAuthProvider.ForceResendingToken? = null

    fun getCurrentUser() = auth.currentUser

    fun signOut() {
        auth.signOut()
    }

    fun sendOtp(
        phoneNumber: String,
        activity: Activity,
        onCodeSent: () -> Unit,
        onVerificationFailed: (Exception) -> Unit
    ) {
        // BYPASS: Simulate SMS sent
        verificationId = "DUMMY_VERIFICATION_ID"
        onCodeSent()
    }

    fun verifyOtp(
        code: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        // BYPASS: Any code with dummy ID succeeds
        if (verificationId == "DUMMY_VERIFICATION_ID") {
            auth.signInAnonymously()
                .addOnSuccessListener { onSuccess() }
                .addOnFailureListener { onFailure(it) }
            return
        }

        val vId = verificationId
        if (vId != null) {
            val credential = PhoneAuthProvider.getCredential(vId, code)
            signInWithPhoneAuthCredential(credential, onSuccess, onFailure)
        } else {
            onFailure(Exception("Verification ID is null"))
        }
    }

    private fun signInWithPhoneAuthCredential(
        credential: PhoneAuthCredential,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        auth.signInWithCredential(credential)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    onSuccess()
                } else {
                    onFailure(task.exception ?: Exception("Authentication failed"))
                }
            }
    }
}
