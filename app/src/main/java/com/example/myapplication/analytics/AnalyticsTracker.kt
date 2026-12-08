package com.example.myapplication.analytics

import android.util.Log
import com.example.myapplication.auth.domain.AuthMethod

/**
 * Analytics events. By construction they carry no credentials or PII (no email, password, token).
 */
sealed class AnalyticsEvent(val name: String, val params: Map<String, String> = emptyMap()) {
    class LoginAttempt(method: AuthMethod) :
        AnalyticsEvent("login_attempt", mapOf("method" to method.analyticsName))

    class LoginSuccess(method: AuthMethod) :
        AnalyticsEvent("login_success", mapOf("method" to method.analyticsName))

    class LoginFailure(method: AuthMethod, reason: FailureReason) :
        AnalyticsEvent("login_failure", mapOf("method" to method.analyticsName, "reason" to reason.value))

    data object ForgotPasswordTapped : AnalyticsEvent("forgot_password_tapped")
    data object SignUpTapped : AnalyticsEvent("sign_up_tapped")

    enum class FailureReason(val value: String) {
        INVALID_CREDENTIALS("invalid_credentials"),
        NETWORK("network"),
        SERVER("server"),
        CANCELLED("cancelled"),
        NO_CREDENTIAL("no_credential"),
        PROVIDER_ERROR("provider_error"),
        LOCKED_OUT("locked_out"),
        LINK_DECLINED("link_declined"),
    }
}

interface AnalyticsTracker {
    fun track(event: AnalyticsEvent)
}

/** Does nothing. */
object NoOpAnalyticsTracker : AnalyticsTracker {
    override fun track(event: AnalyticsEvent) = Unit
}

/**
 * Logs event names and their (credential-free) params to Logcat.
 * TODO(SCRUM-1): replace with the real analytics SDK.
 */
class LogcatAnalyticsTracker : AnalyticsTracker {
    override fun track(event: AnalyticsEvent) {
        Log.d(TAG, "${event.name} ${event.params}")
    }

    private companion object {
        const val TAG = "Analytics"
    }
}
