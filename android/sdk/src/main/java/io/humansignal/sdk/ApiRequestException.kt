package io.humansignal.sdk

/** Sunucu 2xx dışı yanıt döndüğünde fırlatılır; [httpCode] 0 ise yanıt alınamamıştır. */
class ApiRequestException(message: String, val httpCode: Int, val errorCode: String?) : IllegalStateException(message)
