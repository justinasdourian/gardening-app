package com.gardeningapp.online

import android.app.Activity
import android.app.Application
import android.os.Bundle
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.ClearCredentialException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.gardeningapp.data.online.SignIn
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.GoogleAuthProvider
import java.lang.ref.WeakReference
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/** [SignIn] with Credential Manager's account list and Firebase. [clientId] is the Firebase project's web client. */
class GoogleSignIn(private val app: Application, private val auth: FirebaseAuth, private val clientId: String) :
    SignIn {
    private var activity = WeakReference<Activity>(null)

    init {
        // Google's list is shown over whichever screen is up.
        app.registerActivityLifecycleCallbacks(
            object : Application.ActivityLifecycleCallbacks {
                override fun onActivityResumed(activity: Activity) {
                    this@GoogleSignIn.activity = WeakReference(activity)
                }

                override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit

                override fun onActivityStarted(activity: Activity) = Unit

                override fun onActivityPaused(activity: Activity) = Unit

                override fun onActivityStopped(activity: Activity) = Unit

                override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

                override fun onActivityDestroyed(activity: Activity) = Unit
            },
        )
    }

    override val availability: SignIn.Availability
        get() = when (GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(app)) {
            ConnectionResult.SERVICE_MISSING,
            ConnectionResult.SERVICE_INVALID,
            ConnectionResult.SERVICE_DISABLED,
            -> SignIn.Availability.NoPlayServices

            // An update is offered by Google's own prompt when she signs in.
            else -> SignIn.Availability.Available
        }

    override val isSignedIn: Boolean get() = auth.currentUser != null

    override suspend fun signIn(): SignIn.Result = withContext(Dispatchers.Main) {
        val screen = activity.get() ?: return@withContext SignIn.Result.Failed
        try {
            GoogleApiAvailability.getInstance().makeGooglePlayServicesAvailable(screen).await()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(GetSignInWithGoogleOption.Builder(clientId).build())
                .build()
            val credential = CredentialManager.create(screen).getCredential(screen, request).credential
            val google = GoogleIdTokenCredential.createFrom(credential.data)
            val user = auth.signInWithCredential(GoogleAuthProvider.getCredential(google.idToken, null)).await().user
            SignIn.Result.Done(user?.email.orEmpty())
        } catch (_: GetCredentialCancellationException) {
            SignIn.Result.Canceled
        } catch (_: NoCredentialException) {
            // The phone has no Google account and she added none.
            SignIn.Result.Failed
        } catch (_: GetCredentialException) {
            SignIn.Result.Failed
        } catch (_: GoogleIdTokenParsingException) {
            SignIn.Result.Failed
        } catch (_: FirebaseException) {
            SignIn.Result.Failed
        }
    }

    override suspend fun token(): SignIn.Token {
        val user = auth.currentUser ?: return SignIn.Token.Expired
        return try {
            user.getIdToken(false).await().token?.let(SignIn.Token::Current) ?: SignIn.Token.Expired
        } catch (_: FirebaseAuthInvalidUserException) {
            SignIn.Token.Expired
        } catch (_: FirebaseException) {
            SignIn.Token.Offline
        }
    }

    override suspend fun signOut() {
        auth.signOut()
        try {
            CredentialManager.create(app).clearCredentialState(ClearCredentialStateRequest())
        } catch (_: ClearCredentialException) {
            // Only means Google's list may preselect her next time.
        }
    }

    override suspend fun deleteUser() {
        try {
            auth.currentUser?.delete()?.await()
        } catch (_: FirebaseException) {
            // She is signed out either way, and the record holds only what Google already has.
        }
    }

    private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { waiting ->
        addOnCompleteListener { task ->
            val failure = task.exception
            when {
                task.isCanceled -> waiting.cancel()
                failure != null -> waiting.resumeWithException(failure)
                else -> waiting.resume(task.result)
            }
        }
    }
}
