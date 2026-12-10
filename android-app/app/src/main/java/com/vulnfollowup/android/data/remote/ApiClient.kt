package com.vulnfollowup.android.data.remote

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * Separo aquí la configuración de red para no acoplarla a las pantallas.
 * Conservo la factoría común; el contrato de login A06 se implementa en AuthApi.
 */
object ApiClient {
    // Uso un dominio reservado .invalid para indicar que aún no hay un backend configurado.
    // No ejecuto peticiones en C01 ni invento rutas del trabajo de mis compañeros.
    const val BASE_URL = "https://vulnfollowup.invalid/"
    // Creo una sola instancia cuando se necesita; construirla no envía ninguna petición.
    val retrofit: Retrofit by lazy { createRetrofit() }
    val service: VulnFollowUpApi by lazy { retrofit.create(VulnFollowUpApi::class.java) }

    // Permito cambiar la URL en las pruebas sin depender de un servidor real.
    // Añado Gson para preparar la conversión JSON; los modelos llegarán con A06.
    fun createRetrofit(baseUrl: String = BASE_URL): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
}

/** Conservo el servicio del esqueleto; AuthApi contiene el endpoint de login de C03. */
interface VulnFollowUpApi
