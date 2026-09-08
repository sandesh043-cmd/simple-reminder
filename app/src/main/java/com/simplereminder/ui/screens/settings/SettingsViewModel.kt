package com.simplereminder.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.simplereminder.auth.AuthManager
import com.simplereminder.util.PermissionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val permissionManager: PermissionManager,
    private val authManager: AuthManager
) : ViewModel() {

    private val _healthStatus = MutableStateFlow(permissionManager.getHealthStatus())
    val healthStatus: StateFlow<PermissionManager.HealthStatus> = _healthStatus.asStateFlow()

    private val _signedOut = MutableStateFlow(false)
    val signedOut: StateFlow<Boolean> = _signedOut.asStateFlow()

    val userEmail: String? get() = FirebaseAuth.getInstance().currentUser?.email

    fun refreshHealthStatus() {
        _healthStatus.value = permissionManager.getHealthStatus()
    }

    fun signOut() {
        viewModelScope.launch {
            authManager.signOut()
            _signedOut.value = true
        }
    }

    fun getExactAlarmSettingsIntent() = permissionManager.exactAlarmSettingsIntent()
    fun getBatteryOptimizationIntent() = permissionManager.batteryOptimizationIntent()
    fun getNotificationSettingsIntent() = permissionManager.notificationSettingsIntent()
    fun getSamsungBatterySettingsIntent() = permissionManager.samsungBatterySettingsIntent()
}
