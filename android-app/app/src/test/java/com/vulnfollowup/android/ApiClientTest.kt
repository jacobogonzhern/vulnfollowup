package com.vulnfollowup.android

import com.vulnfollowup.android.data.remote.ApiClient
import com.vulnfollowup.android.ui.AppViewModel
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Call
import retrofit2.http.GET

class ApiClientTest {
    // Defino esta ruta solo para la prueba; no forma parte de la API de la aplicación.
    interface ProbeApi { @GET("probe") fun probe(): Call<Void> }

    // Compruebo la construcción de la petición sin ejecutarla ni necesitar red.
    @Test fun retrofitBuildsRequestsWithoutContactingABackend() {
        val retrofit = ApiClient.createRetrofit("https://example.invalid/api/")
        val call = retrofit.create(ProbeApi::class.java).probe()
        assertEquals("https://example.invalid/api/probe", call.request().url.toString())
        assertEquals("GET", call.request().method)
        assertFalse(call.isExecuted)
    }

    // Verifico que el servicio se crea y que el estado inicial no afirma una conexión inexistente.
    @Test fun serviceIsCreatedAndInitialStateDoesNotClaimABackendConnection() {
        assertNotNull(ApiClient.service)
        assertEquals(ApiClient.BASE_URL, ApiClient.retrofit.baseUrl().toString())
        assertFalse(AppViewModel().uiState.value.backendConfigured)
    }
}
