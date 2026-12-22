package com.bhc.sandesi.sms

import android.content.Context
import android.content.Intent
import android.app.role.RoleManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Wraps Android's RoleManager: "is Sandesi the default SMS app, and how do we ask to become it?" */
@Singleton
class DefaultSmsRoleManager @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val roleManager = context.getSystemService(RoleManager::class.java)

    fun isAvailable(): Boolean = roleManager.isRoleAvailable(RoleManager.ROLE_SMS)

    fun isDefault(): Boolean = roleManager.isRoleHeld(RoleManager.ROLE_SMS)

    /** Intent that shows the system "Set as default SMS app?" dialog. Launch it for a result. */
    fun createRequestIntent(): Intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_SMS)
}
