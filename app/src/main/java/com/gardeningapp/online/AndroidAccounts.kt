package com.gardeningapp.online

import android.annotation.SuppressLint
import android.app.Application
import android.os.Build
import com.gardeningapp.data.online.AccountPlatform
import com.gardeningapp.data.online.HttpAccountClient
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.account_phone_maker
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import io.ktor.client.engine.android.Android
import kotlinx.coroutines.CoroutineScope
import org.jetbrains.compose.resources.getString

/** What accounts need on this phone, or null in a build without Firebase's config. */
fun androidAccounts(app: Application, baseUrl: String, scope: CoroutineScope): AccountPlatform? {
    if (FirebaseApp.getApps(app).isEmpty()) return null
    // Looked up by name, since the string exists only in a build with the config.
    @SuppressLint("DiscouragedApi")
    val id = app.resources.getIdentifier("default_web_client_id", "string", app.packageName)
    if (id == 0) return null
    return AccountPlatform(
        auth = GoogleSignIn(app, FirebaseAuth.getInstance(), app.getString(id)),
        client = HttpAccountClient(Android.create(), baseUrl),
        phoneModel = ::phoneModel,
        saveLater = { SaveJobService.schedule(app) },
        scope = scope,
        updateUrl = updateUrl(app),
    )
}

/** The Play store's page for a copy from Play, or our website for one from GitHub. */
private fun updateUrl(app: Application): String {
    val installer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        app.packageManager.getInstallSourceInfo(app.packageName).installingPackageName
    } else {
        @Suppress("DEPRECATION") // The only way before Android 11.
        app.packageManager.getInstallerPackageName(app.packageName)
    }
    return if (installer == "com.android.vending") {
        "market://details?id=${app.packageName}"
    } else {
        AccountPlatform.WEBSITE
    }
}

/** A Pixel's model is its name. Other phones often report a code, so they go by their maker. */
private suspend fun phoneModel(): String {
    if (Build.MODEL.startsWith("Pixel")) return Build.MODEL
    val maker = Build.MANUFACTURER.takeUnless { it.isBlank() || it == Build.UNKNOWN } ?: return ""
    return getString(Res.string.account_phone_maker, maker.replaceFirstChar(Char::uppercase))
}
