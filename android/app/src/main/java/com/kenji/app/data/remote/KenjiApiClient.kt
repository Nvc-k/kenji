package com.kenji.app.data.remote

import com.kenji.domain.model.IstDate
import com.kenji.domain.sync.SyncPullResponse
import com.kenji.domain.sync.SyncPushRequest
import com.kenji.domain.sync.SyncPushResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class HealthResponse(
    val ok: Boolean,
    val version: String,
    val dbOk: Boolean,
    val serverTimeIst: String
)

@Serializable
data class DailySummaryResponse(
    val date: String,
    val dayMode: String,
    val cbseSec: Int,
    val videoSec: Int,
    val solveSec: Int,
    val penDeficitSec: Int,
    val langSec: Int,
    val ankiSec: Int,
    val errorsDueCount: Int
)

data class PushHttpResult(
    val statusCode: Int,
    val response: SyncPushResponse
)

interface KenjiApi {
    suspend fun health(baseUrl: String): HealthResponse
    suspend fun push(baseUrl: String, token: String, request: SyncPushRequest): PushHttpResult
    suspend fun pull(baseUrl: String, token: String, sinceMs: Long, limit: Int = 200): SyncPullResponse
    suspend fun summary(baseUrl: String, token: String, dateIst: IstDate): DailySummaryResponse
    suspend fun exportJsonl(baseUrl: String, token: String): String
}

class KenjiApiClient(
    private val json: Json = DefaultSyncJson
) : KenjiApi {

    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(json)
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 20_000
            connectTimeoutMillis = 10_000
            socketTimeoutMillis = 20_000
        }
    }

    override suspend fun health(baseUrl: String): HealthResponse {
        val cleanUrl = baseUrl.trimEnd('/')
        val response = client.get("$cleanUrl/v1/health")
        if (!response.status.isSuccess()) {
            throw ApiException(response.status.value, response.bodyAsText())
        }
        return response.body()
    }

    override suspend fun push(
        baseUrl: String,
        token: String,
        request: SyncPushRequest
    ): PushHttpResult {
        val cleanUrl = baseUrl.trimEnd('/')
        val response = client.post("$cleanUrl/v1/sync/push") {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        val status = response.status.value
        if (response.status.isSuccess() || response.status == HttpStatusCode.UnprocessableEntity) {
            val bodyText = response.bodyAsText()
            val parsed = json.decodeFromString<SyncPushResponse>(bodyText)
            return PushHttpResult(statusCode = status, response = parsed)
        }
        throw ApiException(status, response.bodyAsText())
    }

    override suspend fun pull(
        baseUrl: String,
        token: String,
        sinceMs: Long,
        limit: Int
    ): SyncPullResponse {
        val cleanUrl = baseUrl.trimEnd('/')
        val response = client.get("$cleanUrl/v1/sync/pull") {
            header(HttpHeaders.Authorization, "Bearer $token")
            parameter("sinceMs", sinceMs)
            parameter("limit", limit)
        }
        if (!response.status.isSuccess()) {
            throw ApiException(response.status.value, response.bodyAsText())
        }
        return response.body()
    }

    override suspend fun summary(
        baseUrl: String,
        token: String,
        dateIst: IstDate
    ): DailySummaryResponse {
        val cleanUrl = baseUrl.trimEnd('/')
        val response = client.get("$cleanUrl/v1/summary") {
            header(HttpHeaders.Authorization, "Bearer $token")
            parameter("date", dateIst.iso)
        }
        if (!response.status.isSuccess()) {
            throw ApiException(response.status.value, response.bodyAsText())
        }
        return response.body()
    }

    override suspend fun exportJsonl(baseUrl: String, token: String): String {
        val cleanUrl = baseUrl.trimEnd('/')
        val response = client.get("$cleanUrl/v1/export.jsonl") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        if (!response.status.isSuccess()) {
            throw ApiException(response.status.value, response.bodyAsText())
        }
        return response.bodyAsText()
    }

    companion object {
        val DefaultSyncJson: Json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            classDiscriminator = "entityType"
        }
    }
}

class ApiException(val statusCode: Int, val rawBody: String) :
    RuntimeException("Kenji API error ($statusCode): $rawBody")
