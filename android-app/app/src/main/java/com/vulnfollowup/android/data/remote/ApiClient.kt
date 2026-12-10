package com.vulnfollowup.android.data.remote

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * Separo aquí la configuración de red para no acoplarla a las pantallas.
 * Espero al contrato de A06 para añadir la URL real, los endpoints y los DTO.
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

/** Dejo el servicio sin métodos hasta conocer el contrato de A06. */
interface VulnFollowUpApi
