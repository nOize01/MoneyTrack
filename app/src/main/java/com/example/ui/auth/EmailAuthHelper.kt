package com.example.ui.auth

import android.util.Log
import android.util.Patterns
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

sealed interface EmailAuthResult {
    data object Success : EmailAuthResult
    data class Error(val message: String) : EmailAuthResult
}

private fun validateEmail(email: String): String? {
    val trimmed = email.trim()
    return when {
        trimmed.isEmpty() -> "Masukkan alamat email terlebih dahulu."
        !Patterns.EMAIL_ADDRESS.matcher(trimmed).matches() -> "Format alamat email tidak valid."
        else -> null
    }
}

private fun translateFirebaseAuthError(e: FirebaseAuthException): String {
    return when (e.errorCode) {
        "ERROR_INVALID_CREDENTIAL",
        "ERROR_WRONG_PASSWORD",
        "ERROR_USER_NOT_FOUND",
        -> "Email atau kata sandi salah. Periksa kembali atau gunakan Lupa Password."
        "ERROR_INVALID_EMAIL" -> "Format alamat email tidak valid."
        "ERROR_EMAIL_ALREADY_IN_USE" -> "Email ini sudah terdaftar. Silakan masuk atau gunakan Lupa Password."
        "ERROR_WEAK_PASSWORD" -> "Kata sandi terlalu lemah. Gunakan minimal 6 karakter."
        "ERROR_USER_DISABLED" -> "Akun ini telah dinonaktifkan."
        "ERROR_TOO_MANY_REQUESTS" -> "Terlalu banyak percobaan. Tunggu beberapa saat lalu coba lagi."
        "ERROR_NETWORK_REQUEST_FAILED" -> "Koneksi internet bermasalah. Pastikan perangkat terhubung ke internet."
        "ERROR_OPERATION_NOT_ALLOWED" ->
            "Login Email/Password belum aktif di Firebase Console (Authentication → Sign-in method → Email/Password)."
        else -> e.localizedMessage ?: "Gagal autentikasi (${e.errorCode})."
    }
}

suspend fun signInWithEmail(email: String, password: String): EmailAuthResult {
    validateEmail(email)?.let { return EmailAuthResult.Error(it) }
    if (password.length < 6) {
        return EmailAuthResult.Error("Kata sandi minimal 6 karakter.")
    }
    return try {
        Firebase.auth.signInWithEmailAndPassword(email.trim(), password).await()
        EmailAuthResult.Success
    } catch (e: CancellationException) {
        throw e
    } catch (e: FirebaseAuthException) {
        Log.w("EmailAuth", "Sign-in failed: ${e.errorCode} - ${e.message}", e)
        EmailAuthResult.Error(translateFirebaseAuthError(e))
    } catch (e: Exception) {
        Log.e("EmailAuth", "Sign-in unexpected error", e)
        EmailAuthResult.Error(e.localizedMessage ?: "Gagal masuk. Silakan coba lagi.")
    }
}

suspend fun registerWithEmail(
    fullName: String,
    email: String,
    password: String,
    confirmPassword: String,
): EmailAuthResult {
    val cleanName = fullName.trim()
    if (cleanName.isEmpty()) {
        return EmailAuthResult.Error("Masukkan nama lengkap terlebih dahulu.")
    }
    if (cleanName.length > 80) {
        return EmailAuthResult.Error("Nama lengkap maksimal 80 karakter.")
    }
    validateEmail(email)?.let { return EmailAuthResult.Error(it) }
    if (password.length < 6) {
        return EmailAuthResult.Error("Kata sandi minimal 6 karakter.")
    }
    if (password != confirmPassword) {
        return EmailAuthResult.Error("Konfirmasi kata sandi tidak cocok.")
    }
    return try {
        val result = Firebase.auth.createUserWithEmailAndPassword(email.trim(), password).await()
        val user = result.user
        if (user != null) {
            try {
                user.updateProfile(
                    UserProfileChangeRequest.Builder()
                        .setDisplayName(cleanName)
                        .build(),
                ).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("EmailAuth", "Failed to set displayName: ${e.message}")
            }
        }
        EmailAuthResult.Success
    } catch (e: CancellationException) {
        throw e
    } catch (e: FirebaseAuthException) {
        Log.w("EmailAuth", "Register failed: ${e.errorCode} - ${e.message}", e)
        EmailAuthResult.Error(translateFirebaseAuthError(e))
    } catch (e: Exception) {
        Log.e("EmailAuth", "Register unexpected error", e)
        EmailAuthResult.Error(e.localizedMessage ?: "Gagal mendaftarkan akun. Silakan coba lagi.")
    }
}

suspend fun sendPasswordReset(email: String): EmailAuthResult {
    validateEmail(email)?.let { return EmailAuthResult.Error(it) }
    return try {
        Firebase.auth.sendPasswordResetEmail(email.trim()).await()
        EmailAuthResult.Success
    } catch (e: CancellationException) {
        throw e
    } catch (e: FirebaseAuthException) {
        Log.w("EmailAuth", "Password reset failed: ${e.errorCode} - ${e.message}", e)
        EmailAuthResult.Error(translateFirebaseAuthError(e))
    } catch (e: Exception) {
        Log.e("EmailAuth", "Password reset unexpected error", e)
        EmailAuthResult.Error(e.localizedMessage ?: "Gagal mengirim email reset kata sandi.")
    }
}
