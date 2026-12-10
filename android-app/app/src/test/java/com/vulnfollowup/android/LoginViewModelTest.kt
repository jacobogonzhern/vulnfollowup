package com.vulnfollowup.android

import com.vulnfollowup.android.data.remote.*
import com.vulnfollowup.android.ui.LoginViewModel
import org.junit.Assert.*
import org.junit.Test

class LoginViewModelTest {
    private class Fake : LoginRepository {
        var count = 0
        var username = ""
        var password = ""
        var cancelled = false
        lateinit var finish: (LoginResult) -> Unit
        override fun login(username: String, password: String, result: (LoginResult) -> Unit): LoginCancellation {
            count++; this.username = username; this.password = password; finish = result
            return LoginCancellation { cancelled = true }
        }
    }
    private fun prepared(fake: Fake): LoginViewModel = LoginViewModel(fake).apply {
        usernameChanged(" analyst1 "); passwordChanged(" demo ")
    }
    @Test fun emptyFieldsDoNotSendRequests() {
        val fake = Fake(); val vm = LoginViewModel(fake)
        vm.submit()
        assertEquals(LoginError.REQUIRED, vm.uiState.value.error); assertEquals(0, fake.count)
    }
    @Test fun longUsernameDoesNotSendRequest() {
        val fake = Fake(); val vm = prepared(fake)
        vm.usernameChanged("x".repeat(51)); vm.submit()
        assertEquals(LoginError.USERNAME_TOO_LONG, vm.uiState.value.error); assertEquals(0, fake.count)
    }
    @Test fun loadingBlocksDuplicateAndPreservesPasswordExactly() {
        val fake = Fake(); val vm = prepared(fake); vm.submit(); vm.submit()
        vm.passwordChanged("replacement")
        assertTrue(vm.uiState.value.loading); assertEquals(1, fake.count)
        assertEquals("analyst1", fake.username); assertEquals(" demo ", fake.password)
        assertEquals(" demo ", vm.uiState.value.password)
    }
    @Test fun successClearsPasswordAndLogoutClearsSession() {
        val fake = Fake(); val vm = prepared(fake); vm.submit()
        fake.finish(LoginResult.Success(AuthSession("synthetic-token", LoginUser(2,"analyst1","Demo","ANALYST",true),3600)))
        assertEquals("ANALYST", vm.uiState.value.user?.role); assertEquals("", vm.uiState.value.password)
        vm.logout(); assertNull(vm.uiState.value.user); assertEquals("", vm.uiState.value.username)
    }
    @Test fun errorsAllowRetryWithoutKeepingPassword() {
        for (error in listOf(LoginError.CREDENTIALS,LoginError.NETWORK,LoginError.SERVER,LoginError.RESPONSE)) {
            val fake = Fake(); val vm = prepared(fake); vm.submit(); fake.finish(LoginResult.Failure(error))
            assertFalse(vm.uiState.value.loading); assertEquals("", vm.uiState.value.password)
            assertEquals(error, vm.uiState.value.error)
            vm.passwordChanged("retry"); vm.submit(); assertEquals(2,fake.count)
        }
    }
    @Test fun cancelledResponseCannotRestoreSession() {
        val fake = Fake(); val vm = prepared(fake); vm.submit(); vm.logout()
        fake.finish(LoginResult.Success(AuthSession("synthetic-token",LoginUser(2,"analyst1","Demo","ANALYST",true),3600)))
        assertTrue(fake.cancelled); assertNull(vm.uiState.value.user)
    }
    @Test fun retrofitUsesContractRouteAndJsonFields() {
        val api = ApiClient.createRetrofit("https://example.test/").create(AuthApi::class.java)
        val request = api.login(LoginRequest("analyst1","synthetic-password")).request()
        assertEquals("POST",request.method); assertEquals("/api/auth/login",request.url.encodedPath)
        val buffer=okio.Buffer(); request.body!!.writeTo(buffer)
        val json=com.google.gson.JsonParser.parseString(buffer.readUtf8()).asJsonObject
        assertEquals(setOf("username","password"),json.keySet())
        assertEquals("synthetic-password",json["password"].asString)
    }
}
