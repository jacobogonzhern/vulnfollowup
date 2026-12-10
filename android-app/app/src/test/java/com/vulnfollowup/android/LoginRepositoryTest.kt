package com.vulnfollowup.android

import com.vulnfollowup.android.data.remote.*
import okhttp3.Request
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Timeout
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.io.IOException

class LoginRepositoryTest {
    private class Reply(private val response: Response<LoginResponse>?, private val fail: Boolean = false) : Call<LoginResponse> {
        private var cancelled = false
        override fun enqueue(callback: Callback<LoginResponse>) {
            if (fail) callback.onFailure(this,IOException("simulated offline"))
            else callback.onResponse(this,response!!)
        }
        override fun execute() = response!!
        override fun clone(): Call<LoginResponse> = Reply(response,fail)
        override fun isExecuted() = true
        override fun cancel() { cancelled = true }
        override fun isCanceled() = cancelled
        override fun request() = Request.Builder().url("https://example.test/api/auth/login").build()
        override fun timeout() = Timeout()
    }
    private fun result(response: Response<LoginResponse>?, fail: Boolean = false): LoginResult {
        val api=object : AuthApi {
            override fun login(request: LoginRequest): Call<LoginResponse> = Reply(response,fail)
        }
        var outcome: LoginResult? = null
        RetrofitLoginRepository(api).login("demo","synthetic") { outcome=it }
        return outcome!!
    }
    @Test fun rejects401AndHandlesServerFailureAndOffline() {
        assertEquals(LoginError.CREDENTIALS,(result(Response.error(401,"{}".toResponseBody())) as LoginResult.Failure).error)
        assertEquals(LoginError.SERVER,(result(Response.error(503,"{}".toResponseBody())) as LoginResult.Failure).error)
        assertEquals(LoginError.NETWORK,(result(null,true) as LoginResult.Failure).error)
    }
    @Test fun refusesMissingTokenInactiveAccountAndUnknownRole() {
        val user=LoginUser(2,"analyst1","Demo","ANALYST",true)
        for (body in listOf(LoginResponse(),LoginResponse("","Bearer",3600,user),
            LoginResponse("fake","Bearer",3600,user.copy(active=false)),
            LoginResponse("fake","Bearer",3600,user.copy(role="JEFE")),
            LoginResponse("fake","Bearer",0,user))) {
            assertEquals(LoginError.RESPONSE,(result(Response.success(body)) as LoginResult.Failure).error)
        }
    }
    @Test fun acceptsContractForAllThreeRoles() {
        for (role in listOf("ADMIN","ANALYST","VIEWER")) {
            val body=LoginResponse("synthetic-token","Bearer",3600,LoginUser(2,"demo","Demo",role,true))
            assertEquals(role,(result(Response.success(body)) as LoginResult.Success).session.user.role)
        }
    }
}
