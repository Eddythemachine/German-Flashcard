package com.example.data.repository

import android.content.Context
import android.util.Log
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

class FirebaseAuthManager(private val context: Context) {

    init {
        FirebaseConfig.initialize(context)
    }

    private val auth: FirebaseAuth?
        get() = FirebaseConfig.auth

    private val _currentUser = MutableStateFlow<FirebaseUser?>(null)
    val currentUser: StateFlow<FirebaseUser?> = _currentUser.asStateFlow()

    private val _isAuthResolved = MutableStateFlow(false)
    val isAuthResolved: StateFlow<Boolean> = _isAuthResolved.asStateFlow()

    private val _isSigningIn = MutableStateFlow(false)
    val isSigningIn: StateFlow<Boolean> = _isSigningIn.asStateFlow()

    init {
        try {
            val firebaseAuth = auth
            if (firebaseAuth != null) {
                firebaseAuth.addAuthStateListener { fa ->
                    _currentUser.value = fa.currentUser
                    _isAuthResolved.value = true
                }
                _currentUser.value = firebaseAuth.currentUser
                _isAuthResolved.value = true
            } else {
                _currentUser.value = null
                _isAuthResolved.value = true
            }
        } catch (e: Exception) {
            Log.w("FirebaseAuthManager", "AuthStateListener init error: ${e.message}", e)
            _isAuthResolved.value = true
        }
    }

    suspend fun ensureAuthenticated(): FirebaseUser? {
        val firebaseAuth = auth ?: return null
        return firebaseAuth.currentUser
    }

    suspend fun signInWithCredential(credential: AuthCredential): FirebaseUser? {
        val firebaseAuth = auth ?: return null
        return try {
            _isSigningIn.value = true
            val result = firebaseAuth.signInWithCredential(credential).await()
            _currentUser.value = result.user
            result.user
        } catch (e: Exception) {
            Log.e("FirebaseAuthManager", "Sign in with credential failed", e)
            null
        } finally {
            _isSigningIn.value = false
        }
    }

    suspend fun signInWithGoogle(context: Context): FirebaseUser? {
        val firebaseAuth = auth ?: return null
        return try {
            _isSigningIn.value = true
            val credentialManager = androidx.credentials.CredentialManager.create(context)
            val googleIdOption = com.google.android.libraries.identity.googleid.GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId("google_client_id")
                .setAutoSelectEnabled(false)
                .build()

            val request = androidx.credentials.GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val response = credentialManager.getCredential(context = context, request = request)
            val credential = response.credential
            if (credential is androidx.credentials.CustomCredential &&
                credential.type == com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleIdTokenCredential = com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.createFrom(credential.data)
                val authCredential = com.google.firebase.auth.GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
                val authResult = firebaseAuth.signInWithCredential(authCredential).await()
                _currentUser.value = authResult.user
                authResult.user
            } else {
                firebaseAuth.currentUser
            }
        } catch (e: Exception) {
            Log.w("FirebaseAuthManager", "Google sign in option error: ${e.message}")
            firebaseAuth.currentUser
        } finally {
            _isSigningIn.value = false
        }
    }

    suspend fun signInWithEmail(email: String, password: String): FirebaseUser? {
        val firebaseAuth = auth ?: return null
        return try {
            _isSigningIn.value = true
            val result = firebaseAuth.signInWithEmailAndPassword(email, password).await()
            _currentUser.value = result.user
            result.user
        } catch (e: Exception) {
            Log.e("FirebaseAuthManager", "Sign in with email failed", e)
            throw e
        } finally {
            _isSigningIn.value = false
        }
    }

    suspend fun createUserWithEmail(email: String, password: String): FirebaseUser? {
        val firebaseAuth = auth ?: return null
        return try {
            _isSigningIn.value = true
            val result = firebaseAuth.createUserWithEmailAndPassword(email, password).await()
            _currentUser.value = result.user
            result.user
        } catch (e: Exception) {
            Log.e("FirebaseAuthManager", "Register with email failed", e)
            throw e
        } finally {
            _isSigningIn.value = false
        }
    }

    suspend fun signInAnonymously(): FirebaseUser? {
        val firebaseAuth = auth ?: return null
        return try {
            _isSigningIn.value = true
            val result = firebaseAuth.signInAnonymously().await()
            _currentUser.value = result.user
            result.user
        } catch (e: Exception) {
            Log.e("FirebaseAuthManager", "Anonymous sign in failed", e)
            null
        } finally {
            _isSigningIn.value = false
        }
    }

    fun getUserId(): String {
        return auth?.currentUser?.uid ?: "not_signed_in"
    }

    fun isAnonymous(): Boolean {
        return auth?.currentUser?.isAnonymous ?: false
    }

    fun getUserEmail(): String? {
        return auth?.currentUser?.email
    }

    fun getUserDisplayName(): String? {
        val user = auth?.currentUser ?: currentUser.value
        return user?.displayName ?: if (user?.email != null) user.email?.substringBefore("@") else if (user != null) "German Learner" else "Not Signed In"
    }

    fun getPhotoUrl(): String? {
        return (auth?.currentUser ?: currentUser.value)?.photoUrl?.toString()
    }

    fun signOut() {
        try {
            auth?.signOut()
        } catch (e: Exception) {
            Log.e("FirebaseAuthManager", "Sign out failed", e)
        }
        _currentUser.value = null
    }
}
