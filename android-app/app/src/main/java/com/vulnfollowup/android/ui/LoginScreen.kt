package com.vulnfollowup.android.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.vulnfollowup.android.R
import com.vulnfollowup.android.data.remote.LoginError

@Composable
fun LoginScreen(state: LoginUiState, onUsername: (String) -> Unit,
    onPassword: (String) -> Unit, onLogin: () -> Unit, onDemo: (() -> Unit)? = null,
    localNetworkPermissionDenied: Boolean = false) {
    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.login_title), style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(value = state.username, onValueChange = onUsername,
            label = { Text(stringResource(R.string.login_username)) }, singleLine = true,
            enabled = !state.loading, modifier = Modifier.fillMaxWidth())
        // Oculto el contenido y marco el teclado como contraseña; no habilito autocorrección.
        OutlinedTextField(value = state.password, onValueChange = onPassword,
            label = { Text(stringResource(R.string.login_password)) }, singleLine = true,
            enabled = !state.loading, visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth())
        state.error?.let {
            val message = when (it) {
                LoginError.REQUIRED -> R.string.login_required
                LoginError.USERNAME_TOO_LONG -> R.string.login_username_long
                LoginError.CREDENTIALS -> R.string.login_credentials
                LoginError.NETWORK -> R.string.login_network
                LoginError.SERVER -> R.string.login_server
                LoginError.RESPONSE -> R.string.login_response
            }
            Text(stringResource(message), color = MaterialTheme.colorScheme.error)
        }
        if (localNetworkPermissionDenied) {
            Text("Permite el acceso a la red local para conectar con el servidor de pruebas.",
                color = MaterialTheme.colorScheme.error)
        }
        Button(onClick = onLogin, enabled = !state.loading, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(if (state.loading) R.string.login_loading else R.string.login_submit))
        }
        if (state.loading) CircularProgressIndicator()
        onDemo?.let { TextButton(onClick = it) { Text("Probar Android con datos ficticios") } }
    }
}
