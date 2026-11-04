package com.vulnfollowup.android

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.vulnfollowup.android.data.remote.*
import com.vulnfollowup.android.ui.*
import com.vulnfollowup.android.ui.theme.VulnFollowUpTheme
import org.junit.Rule
import org.junit.Test

class SkeletonNavigationTest {
    private fun capture(name: String) {
        compose.waitForIdle()
        val instrumentation = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
        val image = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
        val file = java.io.File(instrumentation.targetContext.getExternalFilesDir(null), name)
        file.outputStream().use { image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it) }
        image.recycle()
    }
    @get:Rule val compose = createComposeRule()
    // Simulo la frontera de red para probar el flujo sin depender de A05.
    @Test fun loginNavigationAndLogout() {
        val fake = object : LoginRepository {
            override fun login(username: String, password: String, result: (LoginResult) -> Unit): LoginCancellation {
                result(LoginResult.Success(AuthSession("test-only", LoginUser(2,username,"Demo","ANALYST",true),3600)))
                return LoginCancellation {}
            }
        }
        val vm = LoginViewModel(fake)
        val app = AppViewModel()
        compose.setContent { VulnFollowUpTheme { VulnFollowUpApp(app,vm) } }
        capture("c03-estado-inicial.png")
        compose.onNodeWithText("Iniciar sesión").assertIsDisplayed()
        capture("c03-login-simulado.png")
        compose.onNodeWithText("Entrar").performClick()
        compose.onNodeWithText("Introduce el usuario y la contraseña.").assertIsDisplayed()
        compose.onNodeWithText("Usuario").performTextInput("analyst1")
        compose.onNodeWithText("Contraseña").performTextInput("synthetic-password")
        compose.onNodeWithText("Entrar").performClick()
        compose.onNodeWithText("Sesión: analyst1 · ANALYST").assertIsDisplayed()
        capture("c03-sesion-simulada.png")
        compose.onNodeWithText("Acerca de VulnFollowUp").performClick()
        compose.onNodeWithText("Seguimiento de vulnerabilidades.").assertIsDisplayed()
        compose.onNodeWithText("Volver al inicio").performClick()
        compose.onNodeWithText("Cerrar sesión").performClick()
        capture("c03-estado-inicial.png")
        compose.onNodeWithText("Iniciar sesión").assertIsDisplayed()
        capture("c03-login-simulado.png")
    }
    @Test fun showsLoadingAndCredentialsError() {
        lateinit var finish: (LoginResult) -> Unit
        val fake = object : LoginRepository {
            override fun login(username: String,password: String,result: (LoginResult)->Unit): LoginCancellation {
                finish=result; return LoginCancellation {}
            }
        }
        val vm=LoginViewModel(fake)
        val app = AppViewModel()
        compose.setContent { VulnFollowUpTheme { VulnFollowUpApp(app,vm) } }
        compose.onNodeWithText("Usuario").performTextInput("analyst1")
        compose.onNodeWithText("Contraseña").performTextInput("incorrecta")
        compose.onNodeWithText("Entrar").performClick()
        compose.onNodeWithText("Conectando…").assertIsNotEnabled()
        compose.runOnIdle { finish(LoginResult.Failure(LoginError.CREDENTIALS)) }
        compose.onNodeWithText("Usuario o contraseña incorrectos, o cuenta desactivada.").assertIsDisplayed()
        capture("c03-error-simulado.png")
        compose.onNodeWithText("Entrar").assertIsEnabled()
    }
}
