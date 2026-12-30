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
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.GoogleAuthProvider
import java.lang.ref.WeakReference
import kotlin.coroutines.cancellation.CancellationException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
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

    override suspend fun signIn(): SignIn.Result = withGoogle { credential ->
        val user = auth.signInWithCredential(credential).await().user
        SignIn.Result.Done(user?.email.orEmpty())
    }

    override suspend fun confirm(): SignIn.Result = withGoogle { credential ->
        val user = auth.currentUser ?: return@withGoogle SignIn.Result.Failed
        try {
            user.reauthenticate(credential).await()
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            // Firebase refuses another person's Google account and stays signed in as her.
            if (e.errorCode == "ERROR_USER_MISMATCH") return@withGoogle SignIn.Result.WrongAccount
            throw e
        }
        user.getIdToken(true).await()
        SignIn.Result.Done(user.email.orEmpty())
    }

    /** Shows Google's account list and hands [use] the sign-in for the one she picks. */
    private suspend fun withGoogle(use: suspend (AuthCredential) -> SignIn.Result): SignIn.Result = withContext(
        Dispatchers.Main,
    ) {
        val screen = activity.get() ?: return@withContext SignIn.Result.Failed
        try {
            GoogleApiAvailability.getInstance().makeGooglePlayServicesAvailable(screen).await()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(GetSignInWithGoogleOption.Builder(clientId).build())
                .build()
            val credential = CredentialManager.create(screen).getCredential(screen, request).credential
            val google = GoogleIdTokenCredential.createFrom(credential.data)
            use(GoogleAuthProvider.getCredential(google.idToken, null))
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
        } catch (_: ApiException) {
            // Google Play services turned down its own update.
            SignIn.Result.Failed
        } catch (cancellation: CancellationException) {
            // The screen closed under one of Google's prompts, unless it is this work that was canceled.
            currentCoroutineContext().ensureActive()
            SignIn.Result.Failed
        }
    }

    override suspend fun token(isFresh: Boolean): SignIn.Token {
        val user = auth.currentUser ?: return SignIn.Token.Expired
        return try {
            user.getIdToken(isFresh).await().token?.let(SignIn.Token::Current) ?: SignIn.Token.Expired
        } catch (_: FirebaseAuthInvalidUserException) {
            SignIn.Token.Expired
        } catch (_: FirebaseNetworkException) {
            SignIn.Token.Offline
        } catch (_: FirebaseException) {
            SignIn.Token.Failed
        } catch (_: TaskCanceled) {
            SignIn.Token.Failed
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

    override suspend fun deleteUser(): Boolean {
        val user = auth.currentUser ?: return true
        return try {
            user.delete().await()
            true
        } catch (e: FirebaseAuthInvalidUserException) {
            // Already gone, which is what was asked for.
            e.errorCode == "ERROR_USER_NOT_FOUND"
        } catch (_: FirebaseException) {
            false
        } catch (_: TaskCanceled) {
            false
        }
    }

    /** Google's task was canceled, which mustn't read as this work being canceled. */
    private class TaskCanceled : CancellationException()

    private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { waiting ->
        addOnCompleteListener { task ->
            val failure = task.exception
            when {
                task.isCanceled -> waiting.resumeWithException(TaskCanceled())
                failure != null -> waiting.resumeWithException(failure)
                else -> waiting.resume(task.result)
            }
        }
    }
}
