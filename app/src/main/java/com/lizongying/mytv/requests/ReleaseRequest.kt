package com.lizongying.mytv.requests

import com.lizongying.mytv.UpdateManager

/** Compatibility wrapper for the settings screen. The manifest is now owned by GQTV. */
class ReleaseRequest {
    suspend fun getRelease(): ReleaseResponse? = UpdateManager.fetchManifest()?.let {
        ReleaseResponse(it.version_code.toInt(), it.version_name)
    }
}
