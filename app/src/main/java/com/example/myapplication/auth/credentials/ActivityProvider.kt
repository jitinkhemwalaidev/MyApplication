package com.example.myapplication.auth.credentials

import android.app.Activity
import java.lang.ref.WeakReference

/**
 * Credential Manager needs an Activity context to show its bottom sheet. ViewModels must not hold
 * Activities, so the current Activity is registered here (weakly) and looked up at call time.
 */
class CurrentActivityHolder {
    private var ref: WeakReference<Activity>? = null

    fun attach(activity: Activity) {
        ref = WeakReference(activity)
    }

    fun detach(activity: Activity) {
        if (ref?.get() === activity) ref = null
    }

    fun current(): Activity? = ref?.get()?.takeUnless { it.isFinishing || it.isDestroyed }
}
