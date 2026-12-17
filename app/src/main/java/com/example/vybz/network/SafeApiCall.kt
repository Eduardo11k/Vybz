package com.example.vybz.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException

sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Error(val message: String, val code: Int? = null) : ApiResult<Nothing>()
    object TokenExpired : ApiResult<Nothing>()
}

suspend fun <T> safeApiCall(apiCall: suspend () -> T): ApiResult<T> {
    return withContext(Dispatchers.IO) {
        try {
            ApiResult.Success(apiCall())
        } catch (e: HttpException) {
            val code = e.code()
            if (code == 401) {
                // Authenticator already attempted renewal. A remaining 401 can be transient,
                // caused by revoked scopes, or caused by unreadable local credentials; do not
                // translate it into an automatic logout here.
                ApiResult.Error("O Spotify não aceitou a sessão. Tenta novamente ou inicia sessão outra vez.", code)
            } else {
                val errorBody = e.response()?.errorBody()?.string()
                val message = errorBody?.takeIf { it.isNotBlank() } ?: e.message() ?: "Erro HTTP desconhecido ($code)"
                ApiResult.Error(message, code)
            }
        } catch (e: IOException) {
            ApiResult.Error("Erro de ligação à rede. Verifique a sua conexão.")
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Ocorreu um erro inesperado.")
        }
    }
}
