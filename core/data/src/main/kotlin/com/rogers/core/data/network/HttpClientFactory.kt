package com.rogers.core.data.network

import android.content.Context
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.DEFAULT
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/**
 * Creates an [HttpClient] backed by a [MockEngine].
 *
 * Since no real API endpoints are available, all responses are served from
 * bundled JSON asset files in the app's assets folder. This simulates
 * real network I/O (delays, error codes) without requiring a live server.
 *
 */
object HttpClientFactory {

    fun create(context: Context): HttpClient {
        val mockEngine = MockEngine { request ->
            val path = request.url.encodedPath
            val assetFile = routeToAsset(path)

            try {
                val json = context.assets.open("mock/$assetFile")
                    .bufferedReader()
                    .use { it.readText() }

                respond(
                    content = json,
                    status = HttpStatusCode.OK,
                    headers = headersOf(
                        HttpHeaders.ContentType,
                        ContentType.Application.Json.toString()
                    )
                )
            } catch (e: Exception) {
                respond(
                    content = """{"error":"Not found"}""",
                    status = HttpStatusCode.NotFound,
                    headers = headersOf(
                        HttpHeaders.ContentType,
                        ContentType.Application.Json.toString()
                    )
                )
            }
        }

        return HttpClient(mockEngine) {
            install(ContentNegotiation) {
                json(Json {
                    ignoreUnknownKeys = true
                    isLenient = true
                    prettyPrint = false
                })
            }
            install(Logging) {
                logger = Logger.DEFAULT
                level = LogLevel.INFO
            }
        }
    }

    /**
     * Maps API route paths to local asset file names.
     * /api/listings          → listings.json
     * /api/listings/{id}     → listing_detail.json
     * /api/sync/listings     → sync_response.json
     */
    private fun routeToAsset(path: String): String = when {
        path.matches(Regex("/api/listings/[^/]+")) -> "listing_detail.json"
        path == "/api/listings" -> "listings.json"
        path == "/api/sync/listings" -> "sync_response.json"
        path == "/api/sync/upload" -> "sync_response.json"
        else -> "listings.json"
    }
}
