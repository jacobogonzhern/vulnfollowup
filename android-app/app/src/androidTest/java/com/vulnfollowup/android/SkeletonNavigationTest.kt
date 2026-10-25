package com.vulnfollowup.android

import android.graphics.Bitmap
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.espresso.Espresso.pressBack
import org.junit.Rule
import org.junit.Test

class SkeletonNavigationTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    // Guardo una captura real del dispositivo para adjuntarla como evidencia de C01.
    private fun capture(name: String) {
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val image = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
        val destination = File(instrumentation.targetContext.getExternalFilesDir(null), name)
        destination.outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        image.recycle()
    }

    // Recorro el flujo y recreo la Activity para comprobar que se restaura el destino.
    @Test fun launchNavigateRecreateAndReturn() {
        compose.onNodeWithText("Todavía no hay contenido disponible.").assertIsDisplayed()
        capture("c01-home.png")
        compose.onNodeWithText("Acerca de VulnFollowUp").performClick()
        compose.onNodeWithText("Seguimiento de vulnerabilidades.").assertIsDisplayed()
        capture("c01-about.png")
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText("Seguimiento de vulnerabilidades.").assertIsDisplayed()
        compose.onNodeWithText("Volver al inicio").performClick()
        compose.onNodeWithText("Todavía no hay contenido disponible.").assertIsDisplayed()
        capture("c01-home.png")
        compose.onNodeWithText("Acerca de VulnFollowUp").performClick()
        // Compruebo también el botón Atrás del sistema, además del botón de la pantalla.
        pressBack()
        compose.onNodeWithText("Todavía no hay contenido disponible.").assertIsDisplayed()
    }
}

