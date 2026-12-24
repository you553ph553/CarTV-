package com.kododake.aabrowser.web

import android.app.Activity
import android.net.Uri
import android.net.http.SslError
import android.webkit.SslErrorHandler
import androidx.appcompat.app.AlertDialog
import com.example.R

object SslErrorHandlerHelper {

    private val allowedSslHosts = HashSet<String>()

    fun handleSslError(activity: Activity, handler: SslErrorHandler, error: SslError) {
        val url = error.url ?: ""
        val host = runCatching { Uri.parse(url).host?.lowercase() }.getOrNull()

        if (host != null && allowedSslHosts.contains(host)) {
            handler.proceed()
            return
        }

        if (activity.isFinishing || activity.isDestroyed) {
            handler.cancel()
            return
        }

        val errorDescription = getSslErrorDescription(activity, error.primaryError)
        val hostLabel = host ?: url

        try {
            AlertDialog.Builder(activity)
                .setTitle(R.string.ssl_error_title)
                .setMessage(
                    activity.getString(R.string.ssl_error_message, hostLabel) + "\n\n" +
                        activity.getString(R.string.ssl_error_reason_prefix, errorDescription)
                )
                .setCancelable(false)
                .setPositiveButton(R.string.ssl_error_proceed) { dialog, _ ->
                    dialog.dismiss()
                    if (host != null) allowedSslHosts.add(host)
                    handler.proceed()
                }
                .setNegativeButton(R.string.ssl_error_cancel) { dialog, _ ->
                    dialog.dismiss()
                    handler.cancel()
                }
                .show()
        } catch (_: Exception) {
            handler.cancel()
        }
    }

    private fun getSslErrorDescription(activity: Activity, errorCode: Int): String {
        return when (errorCode) {
            SslError.SSL_EXPIRED -> activity.getString(R.string.ssl_error_expired)
            SslError.SSL_IDMISMATCH -> activity.getString(R.string.ssl_error_idmismatch)
            SslError.SSL_UNTRUSTED -> activity.getString(R.string.ssl_error_untrusted)
            SslError.SSL_NOTYETVALID -> activity.getString(R.string.ssl_error_notyetvalid)
            SslError.SSL_DATE_INVALID -> activity.getString(R.string.ssl_error_date_invalid)
            else -> activity.getString(R.string.ssl_error_invalid)
        }
    }

    fun clearAllowedSslHosts() {
        allowedSslHosts.clear()
    }
}
