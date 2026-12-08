package dev.garado.strings

import android.Manifest
import com.thelightphone.sdk.checkPermission
import com.thelightphone.sdk.shared.LightServiceMethod
import com.thelightphone.sdk.shared.asKotlinResult

suspend fun refreshMicPermissionState() {
    val granted = checkPermission(Manifest.permission.RECORD_AUDIO).asKotlinResult
        .map { it.permissionResult == LightServiceMethod.GetPermission.Result.Granted }
        .getOrDefault(false)
    StringsState.setMicPermissionGranted(granted)
}
