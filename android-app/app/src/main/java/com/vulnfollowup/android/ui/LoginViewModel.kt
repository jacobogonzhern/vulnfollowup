package com.vulnfollowup.android.ui

import androidx.lifecycle.ViewModel
import com.vulnfollowup.android.BuildConfig
import com.vulnfollowup.android.data.remote.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class LoginUiState(val username: String = "", val password: String = "",
    val loading: Boolean = false, val error: LoginError? = null, val user: LoginUser? = null) {
    override fun toString() = "LoginUiState(loading=$loading, error=$error, password=<redacted>)"
}
class LoginViewModel(private val repository: LoginRepository = RetrofitLoginRepository(
    ApiClient.createRetrofit(BuildConfig.API_BASE_URL).create(AuthApi::class.java)
)) : ViewModel() {
    private val state = MutableStateFlow(LoginUiState())
    val uiState = state.asStateFlow()
    private var pending: LoginCancellation? = null
    private var session: AuthSession? = null
    private var generation = 0

    // Conservo el formulario en el ViewModel durante una rotación, nunca en disco.
    fun usernameChanged(value: String) {
        if (!state.value.loading) state.value = state.value.copy(username = value, error = null)
    }
    fun passwordChanged(value: String) {
        if (!state.value.loading) state.value = state.value.copy(password = value, error = null)
    }
    fun submit() {
        val current = state.value
        if (current.loading || current.user != null) return
        val username = current.username.trim()
        val invalid = when {
            username.isBlank() || current.password.isBlank() -> LoginError.REQUIRED
            username.length > 50 -> LoginError.USERNAME_TOO_LONG
            else -> null
        }
        if (invalid != null) { state.value = current.copy(error = invalid); return }
        val attempt = ++generation
        state.value = current.copy(username = username, loading = true, error = null)
        pending = repository.login(username, current.password) { result ->
            // Descarto respuestas antiguas tras cancelar, cerrar sesión o destruir el ViewModel.
            if (attempt == generation) {
                when (result) {
                    is LoginResult.Success -> {
                        session = result.session
                        state.value = LoginUiState(username = username, user = result.session.user)
                    }
                    is LoginResult.Failure -> state.value = state.value.copy(
                        loading = false, password = "", error = result.error)
                }
            }
        }
    }
    fun logout() {
        generation++
        pending?.cancel()
        pending = null
        session = null
        state.value = LoginUiState()
    }
    fun authorizationHeader(): String? = session?.token?.let { "Bearer $it" }
    override fun onCleared() { logout() }
}
