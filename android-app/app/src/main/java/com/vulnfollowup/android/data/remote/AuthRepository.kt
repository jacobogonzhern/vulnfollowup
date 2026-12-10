package com.vulnfollowup.android.data.remote

import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

// Uso los nombres exactos de A06 f0511d7; no invento un contrato de autenticación.
data class LoginRequest(val username: String, val password: String) {
    override fun toString() = "LoginRequest(username=$username, password=<redacted>)"
}
data class LoginUser(val id: Long? = null, val username: String? = null,
    val fullName: String? = null, val role: String? = null, val active: Boolean? = null)
data class LoginResponse(val token: String? = null, val tokenType: String? = null,
    val expiresIn: Long? = null, val user: LoginUser? = null) {
    override fun toString() = "LoginResponse(<redacted>)"
}
interface AuthApi {
    @POST("api/auth/login")
    fun login(@Body request: LoginRequest): Call<LoginResponse>
}
// Mantengo el token solo en memoria y fuera del estado que observa la pantalla.
class AuthSession(val token: String, val user: LoginUser, val expiresIn: Long)
enum class LoginError { REQUIRED, USERNAME_TOO_LONG, CREDENTIALS, NETWORK, SERVER, RESPONSE }
sealed interface LoginResult {
    class Success(val session: AuthSession) : LoginResult
    class Failure(val error: LoginError) : LoginResult
}
fun interface LoginCancellation { fun cancel() }
interface LoginRepository {
    fun login(username: String, password: String, result: (LoginResult) -> Unit): LoginCancellation
}
class RetrofitLoginRepository(private val api: AuthApi) : LoginRepository {
    override fun login(username: String, password: String, result: (LoginResult) -> Unit): LoginCancellation {
        val call = api.login(LoginRequest(username, password))
        call.enqueue(object : Callback<LoginResponse> {
            override fun onResponse(call: Call<LoginResponse>, response: Response<LoginResponse>) {
                val body = response.body()
                val user = body?.user
                val outcome = when {
                    response.code() == 401 -> LoginResult.Failure(LoginError.CREDENTIALS)
                    !response.isSuccessful -> LoginResult.Failure(LoginError.SERVER)
                    body?.token.isNullOrBlank() || body?.tokenType != "Bearer" ||
                        (body?.expiresIn ?: 0) <= 0 || user?.id == null ||
                        user.username.isNullOrBlank() || user.active != true ||
                        user.role !in setOf("ADMIN", "ANALYST", "VIEWER") -> LoginResult.Failure(LoginError.RESPONSE)
                    else -> LoginResult.Success(AuthSession(body!!.token!!, user, body.expiresIn!!))
                }
                response.errorBody()?.close()
                result(outcome)
            }
            override fun onFailure(call: Call<LoginResponse>, t: Throwable) {
                if (!call.isCanceled) result(LoginResult.Failure(LoginError.NETWORK))
            }
        })
        return LoginCancellation { call.cancel() }
    }
}
