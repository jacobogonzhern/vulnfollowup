package com.vulnfollowup.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.vulnfollowup.android.ui.VulnFollowUpApp
import com.vulnfollowup.android.ui.theme.VulnFollowUpTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Extiendo la interfaz hasta los bordes; aplico los insets en el Scaffold.
        enableEdgeToEdge()
        // Mantengo la Activity como punto de entrada y delego la navegación en Compose.
        setContent { VulnFollowUpTheme { VulnFollowUpApp() } }
    }
}
