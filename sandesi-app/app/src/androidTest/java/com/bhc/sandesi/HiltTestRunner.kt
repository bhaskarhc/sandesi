package com.bhc.sandesi

import android.app.Application
import android.content.Context
import androidx.test.runner.AndroidJUnitRunner
import dagger.hilt.android.testing.HiltTestApplication

/**
 * Test runner that starts the app with `HiltTestApplication` instead of `SandesiApp`, so Hilt tests can
 * replace real modules (database, billing, alarms) with fakes. A fresh dependency graph is built per test.
 */
class HiltTestRunner : AndroidJUnitRunner() {
    override fun newApplication(cl: ClassLoader?, className: String?, context: Context?): Application =
        super.newApplication(cl, HiltTestApplication::class.java.name, context)
}
