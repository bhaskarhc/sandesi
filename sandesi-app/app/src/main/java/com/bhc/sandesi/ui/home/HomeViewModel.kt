package com.bhc.sandesi.ui.home

import androidx.lifecycle.ViewModel
import com.bhc.sandesi.sms.DefaultSmsRoleManager
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Holds the state of the home screen. A ViewModel survives screen rotation, and the UI only
 * *observes* its [StateFlow]; it never decides anything itself. This split keeps UI code simple.
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val roleManager: DefaultSmsRoleManager,
) : ViewModel() {

    private val _isDefaultSmsApp = MutableStateFlow(roleManager.isDefault())
    /** Read-only view of the state, so only this class can change it. */
    val isDefaultSmsApp: StateFlow<Boolean> = _isDefaultSmsApp.asStateFlow()

    val canRequestRole: Boolean get() = roleManager.isAvailable()

    fun requestRoleIntent() = roleManager.createRequestIntent()

    /** Call after the role dialog closes or the app resumes, to pick up changes. */
    fun refresh() {
        _isDefaultSmsApp.value = roleManager.isDefault()
    }
}
