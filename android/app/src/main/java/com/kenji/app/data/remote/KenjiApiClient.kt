package com.kenji.app.data.remote

import com.kenji.app.domain.ActiveLang
import com.kenji.app.domain.DayMode
import com.kenji.app.domain.DayType
import com.kenji.app.domain.ErrorEntry
import com.kenji.app.domain.ExtraEntry
import com.kenji.app.domain.LogItem
import com.kenji.app.domain.ScheduleTier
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
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class SyncMutationDto(
    @SerialName("mutation_id") val mutationId: String,
    @SerialName("date") val date: String,
    @SerialName("version") val version: Int,
    @SerialName("day_type") val dayType: DayType,
    @SerialName("schedule_tier") val scheduleTier: ScheduleTier,
    @SerialName("day_mode") val dayMode: DayMode,
    @SerialName("active_lang") val activeLang: ActiveLang,
    @SerialName("energy") val energy: Int,
    @SerialName("note") val note: String? = null,
    @SerialName("items") val items: List<LogItem>,
    @SerialName("extras") val extras: List<ExtraEntry>,
)

@Serializable
data class SyncPushRequest(
    @SerialName("mutations") val mutations: List<SyncMutationDto>,
    @SerialName("error_entries") val errorEntries: List<ErrorEntry> = emptyList(),
)

@Serializable
data class SyncPushResultDto(
    @SerialName("mutation_id") val mutationId: String,
    @SerialName("date") val date: String,
    @SerialName("status") val status: String,
    @SerialName("sync_seq") val syncSeq: Long,
    @SerialName("version") val version: Int,
)

@Serializable
data class SyncPushResponse(
    @SerialName("results") val results: List<SyncPushResultDto>,
)

@Serializable
data class SyncPullLogDto(
    @SerialName("date") val date: String,
    @SerialName("sync_seq") val syncSeq: Long = 0L,
    @SerialName("version") val version: Int = 1,
    @SerialName("day_type") val dayType: DayType? = null,
    @SerialName("schedule_tier") val scheduleTier: ScheduleTier? = null,
    @SerialName("day_mode") val dayMode: DayMode? = null,
    @SerialName("active_lang") val activeLang: ActiveLang? = null,
    @SerialName("energy") val energy: Int? = null,
    @SerialName("note") val note: String? = null,
    @SerialName("items") val items: List<LogItem> = emptyList(),
    @SerialName("extras") val extras: List<ExtraEntry> = emptyList(),
)

@Serializable
data class SyncPullResponse(
    @SerialName("cursor") val cursor: Long,
    @SerialName("logs") val logs: List<SyncPullLogDto>,
    @SerialName("error_entries") val errorEntries: List<ErrorEntry> = emptyList(),
)

class KenjiApiClient {
    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(this@KenjiApiClient.json)
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 20_000
            connectTimeoutMillis = 10_000
        }
    }

    suspend fun push(
        apiUrl: String,
        apiKey: String,
        request: SyncPushRequest,
    ): Result<SyncPushResponse> = runCatching {
        val response = client.post("${apiUrl.trimEnd('/')}/v1/sync/push") {
            header(HttpHeaders.Authorization, "Bearer $apiKey")
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        if (!response.status.isSuccess()) {
            error("Push failed (${response.status.value}): ${response.bodyAsText()}")
        }
        response.body()
    }

    suspend fun pull(
        apiUrl: String,
        apiKey: String,
        cursor: Long,
    ): Result<SyncPullResponse> = runCatching {
        val response = client.get("${apiUrl.trimEnd('/')}/v1/sync/pull") {
            header(HttpHeaders.Authorization, "Bearer $apiKey")
            parameter("cursor", cursor)
        }
        if (!response.status.isSuccess()) {
            error("Pull failed (${response.status.value}): ${response.bodyAsText()}")
        }
        response.body()
    }

    suspend fun exportJsonl(
        apiUrl: String,
        apiKey: String,
    ): Result<String> = runCatching {
        val response = client.get("${apiUrl.trimEnd('/')}/v1/export.jsonl") {
            header(HttpHeaders.Authorization, "Bearer $apiKey")
        }
        if (!response.status.isSuccess()) {
            error("Export failed (${response.status.value}): ${response.bodyAsText()}")
        }
        response.bodyAsText()
    }
}
