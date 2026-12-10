package com.vulnfollowup.android.ui

import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.vulnfollowup.android.R
import com.vulnfollowup.android.BuildConfig
import com.vulnfollowup.android.data.remote.*

// Centralizo los nombres para evitar rutas distintas por un error al escribirlas.
private object Routes {
    const val HOME = "home"
    const val ABOUT = "about"
    const val VULNERABILITIES = "vulnerabilities"
}

@Composable
fun VulnFollowUpApp(appViewModel: AppViewModel = viewModel(), loginViewModel: LoginViewModel = viewModel()) {
    val login by loginViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val localNetworkPermission = "android.permission.ACCESS_LOCAL_NETWORK"
    var networkPermissionDenied by rememberSaveable { mutableStateOf(false) }
    val requestNetwork = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        networkPermissionDenied = !granted
        if (granted) loginViewModel.submit()
    }
    var demo by rememberSaveable { mutableStateOf(false) }
    if (BuildConfig.DEBUG && demo) {
        val repository = remember { DemoVulnerabilityRepository() }
        Scaffold { padding ->
            androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
                VulnerabilityFeature(repository) { demo = false }
            }
        }
        return
    }
    // Creo el controlador que gestiona los destinos y su pila de navegación.
    val navController = rememberNavController()
    // Observo el estado respetando el ciclo de vida de la pantalla.
    val state by appViewModel.uiState.collectAsStateWithLifecycle()
    // Aplico el espacio de las barras del sistema para que no tapen el contenido.
    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        // Protejo la navegación de Inicio y Acerca de con el estado de sesión.
        // Muestro el formulario antes de crear cualquier destino de la sesión.
        if (login.user == null) {
            androidx.compose.foundation.layout.Box(Modifier.padding(innerPadding)) {
                LoginScreen(login, loginViewModel::usernameChanged, loginViewModel::passwordChanged,
                    onLogin = {
                        if (BuildConfig.DEBUG && Build.VERSION.SDK_INT >= 37 &&
                            context.checkSelfPermission(localNetworkPermission) != PackageManager.PERMISSION_GRANTED
                        ) {
                            requestNetwork.launch(localNetworkPermission)
                        } else {
                            networkPermissionDenied = false
                            loginViewModel.submit()
                        }
                    },
                    onDemo = if (BuildConfig.DEBUG) ({ demo = true }) else null,
                    localNetworkPermissionDenied = networkPermissionDenied)
            }
        } else NavHost(navController, startDestination = Routes.HOME, modifier = Modifier.padding(innerPadding)) {
            composable(Routes.HOME) {
                SkeletonScreen(stringResource(R.string.app_name), stringResource(R.string.home_empty)) {
                    // Evito duplicar el destino si ya está en lo alto de la pila.
                    Text(stringResource(R.string.session_user, login.user?.username.orEmpty(), login.user?.role.orEmpty()))
                    TextButton(onClick = { loginViewModel.logout() }) { Text(stringResource(R.string.logout)) }
                    Button(onClick = { navController.navigate(Routes.VULNERABILITIES) { launchSingleTop = true } }) {
                        Text("Ver vulnerabilidades")
                    }
                    Button(onClick = { navController.navigate(Routes.ABOUT) { launchSingleTop = true } }) {
                        Text(stringResource(R.string.open_about))
                    }
                }
            }
            composable(Routes.VULNERABILITIES) {
                val repository = remember {
                    RetrofitVulnerabilityRepository(
                        ApiClient.createRetrofit(BuildConfig.API_BASE_URL).create(VulnerabilitiesApi::class.java),
                        loginViewModel::authorizationHeader)
                }
                VulnerabilityFeature(repository, canEdit = login.user?.role in listOf("ADMIN", "ANALYST")) {
                    navController.popBackStack()
                }
            }
            composable(Routes.ABOUT) {
                SkeletonScreen(stringResource(R.string.about_title), stringResource(R.string.about_description)) {
                    if (!state.backendConfigured) Text(stringResource(R.string.backend_pending))
                    // Retiro el destino actual: vuelvo al inicio sin crear otra copia.
                    TextButton(onClick = { navController.popBackStack() }) {
                        Text(stringResource(R.string.back_home))
                    }
                }
            }
        }
    }
}

@Composable
private fun SkeletonScreen(title: String, message: String, content: @Composable () -> Unit) {
    // Comparto la disposición básica y permito desplazar el contenido en pantallas pequeñas.
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(title, style = MaterialTheme.typography.headlineMedium)
        Text(message, style = MaterialTheme.typography.bodyLarge)
        content()
    }
}
