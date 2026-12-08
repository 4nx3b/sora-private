package com.mochyy.mochymusic.muzo.cloud

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

sealed class WorkosPanelState {
    data object Idle : WorkosPanelState()
    data class Working(val message: String) : WorkosPanelState()
    data class Problem(val message: String) : WorkosPanelState()
}

/**
 * Coordinates WorkOS AuthKit sign-in, `/api/auth/me` verification before persisting session,
 * `MuzoRefreshTokenKey` storage, and `POST /api/auth/workos/refresh` renewal.
 */
object MuzoWorkos {

    const val MUZO_REFRESH_TOKEN_KEY = "MuzoRefreshTokenKey"

    private val refreshMutex = Mutex()

    private val _panelState = MutableStateFlow<WorkosPanelState>(WorkosPanelState.Idle)
    val panelState: StateFlow<WorkosPanelState> = _panelState.asStateFlow()

    fun setWorking(message: String) {
        _panelState.value = WorkosPanelState.Working(message)
    }

    fun setProblem(message: String) {
        _panelState.value = WorkosPanelState.Problem(message)
    }

    fun clearState() {
        _panelState.value = WorkosPanelState.Idle
    }

    suspend fun completeSignIn(result: WorkosCallbackResult): Result<MuzoCloudUser> =
        withContext(Dispatchers.IO) {
            when (result) {
                is WorkosCallbackResult.Error -> {
                    _panelState.value = WorkosPanelState.Problem(result.message)
                    Result.failure(IllegalStateException(result.message))
                }
                is WorkosCallbackResult.Success -> {
                    _panelState.value = WorkosPanelState.Working("Verifying Muzo account...")
                    val verified = MuzoCloudClient.verifyAndSaveWorkosSession(
                        accessToken = result.accessToken,
                        refreshToken = result.refreshToken
                    )
                    verified.onSuccess {
                        _panelState.value = WorkosPanelState.Idle
                        MuzoRealtimeClient.connectIfAuthenticated()
                    }.onFailure { err ->
                        _panelState.value = WorkosPanelState.Problem(
                            err.message ?: "Muzo server rejected the sign-in token"
                        )
                    }
                    verified
                }
            }
        }

    suspend fun refreshSession(): Result<MuzoCloudUser> = refreshMutex.withLock {
        withContext(Dispatchers.IO) {
            val refreshToken = MuzoCloudClient.getWorkosRefreshToken()
                ?: return@withContext Result.failure(IllegalStateException("No WorkOS refresh token stored"))
            val res = MuzoCloudClient.refreshWorkosSession(refreshToken)
            res.onSuccess {
                MuzoRealtimeClient.connectIfAuthenticated()
            }
            res
        }
    }
}
