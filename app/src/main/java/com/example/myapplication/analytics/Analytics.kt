package com.example.myapplication.analytics

import android.util.Log
import com.example.myapplication.auth.AuthMethod

/** Analytics events. Must never carry PII (email, password, tokens). */
sealed class AnalyticsEvent(val name: String, val params: Map<String, String> = emptyMap()) {
    class LoginAttempt(method: AuthMethod) :
        AnalyticsEvent("login_attempt", mapOf("method" to method.analyticsName))

    class LoginSuccess(method: AuthMethod) :
        AnalyticsEvent("login_success", mapOf("method" to method.analyticsName))

    class LoginFailure(method: AuthMethod, reason: String) :
        AnalyticsEvent("login_failure", mapOf("method" to method.analyticsName, "reason" to reason))

    data object ForgotPasswordTapped : AnalyticsEvent("forgot_password_tapped")
    data object SignUpTapped : AnalyticsEvent("sign_up_tapped")
}

interface Analytics {
    fun track(event: AnalyticsEvent)
}

/** TODO(SCRUM-1): Swap for the real analytics SDK once chosen. */
class LogcatAnalytics : Analytics {
    override fun track(event: AnalyticsEvent) {
        Log.i(TAG, "${event.name} ${event.params}")
    }

    private companion object {
        const val TAG = "Analytics"
    }
}
