package app.ocmobile.marvy

import app.ocmobile.Graph
import fi.iki.elonen.NanoHTTPD
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.TimeUnit

/**
 * Local-only pairing/status bridge. This first milestone intentionally does not proxy prompts or tools.
 * OpenCode's own Basic-auth password and provider credentials never leave this process.
 */
class MarvyBridge : NanoHTTPD("127.0.0.1", PORT) {
    companion object {
        const val PORT = 4097
        private const val PAIR_TTL_MS = 120_000L
        private const val MAX_BODY = 4_096
        private val json = Json { ignoreUnknownKeys = true }
        private val random = SecureRandom()
    }

    fun issuePairCode(): String {
        val code = (100_000 + random.nextInt(900_000)).toString()
        Graph.prefs.marvyPairCode = code
        Graph.prefs.marvyPairExpiresAt = System.currentTimeMillis() + PAIR_TTL_MS
        return code
    }

    fun revokePairing() {
        Graph.prefs.marvyBearerToken = ""
        Graph.prefs.marvyPairCode = ""
        Graph.prefs.marvyPairExpiresAt = 0L
        Graph.prefs.marvySessionId = ""
    }

    @Volatile private var failedPairs = 0
    @Volatile private var blockedUntil = 0L

    override fun serve(session: IHTTPSession): Response {
        if (session.method == Method.OPTIONS) return response(Response.Status.METHOD_NOT_ALLOWED, error("method_not_allowed"))
        return try {
            when {
                session.method == Method.POST && session.uri == "/marvy/v1/pair" -> pair(session)
                session.method == Method.GET && session.uri == "/marvy/v1/status" -> {
                    if (!authorized(session)) response(Response.Status.UNAUTHORIZED, error("invalid_token"))
                    else status()
                }
                session.method == Method.POST && session.uri == "/marvy/v1/revoke" -> {
                    if (!authorized(session)) response(Response.Status.UNAUTHORIZED, error("invalid_token"))
                    else { revokePairing(); response(Response.Status.OK, """{"ok":true}""") }
                }
                else -> response(Response.Status.NOT_FOUND, error("not_found"))
            }
        } catch (_: BodyTooLarge) {
            response(Response.Status.PAYLOAD_TOO_LARGE, error("body_too_large"))
        } catch (_: Exception) {
            response(Response.Status.INTERNAL_ERROR, error("bridge_error"))
        }
    }

    private fun pair(session: IHTTPSession): Response {
        val now = System.currentTimeMillis()
        if (now < blockedUntil) return response(Response.Status.SERVICE_UNAVAILABLE, error("pair_rate_limited"))
        val body = readBody(session)
        val code = runCatching { json.parseToJsonElement(body).let { (it as kotlinx.serialization.json.JsonObject)["code"]?.toString()?.trim('"') } }.getOrNull()
            ?: return response(Response.Status.BAD_REQUEST, error("invalid_request"))
        val prefs = Graph.prefs
        val expected = prefs.marvyPairCode
        val valid = expected.isNotBlank() &&
            System.currentTimeMillis() <= prefs.marvyPairExpiresAt &&
            MessageDigest.isEqual(expected.toByteArray(), code.toByteArray())
        if (!valid) {
            failedPairs++
            if (failedPairs >= 5) { blockedUntil = now + 60_000L; failedPairs = 0 }
            if (now > prefs.marvyPairExpiresAt) {
                prefs.marvyPairCode = ""
                prefs.marvyPairExpiresAt = 0L
            }
            return response(Response.Status.UNAUTHORIZED, error("pair_code_invalid_or_expired"))
        }
        failedPairs = 0
        blockedUntil = 0L
        prefs.marvyPairCode = ""
        prefs.marvyPairExpiresAt = 0L
        val tokenBytes = ByteArray(32).also(random::nextBytes)
        val token = tokenBytes.joinToString("") { "%02x".format(it) }
        prefs.marvyBearerToken = token
        prefs.marvySessionId = ""
        return response(Response.Status.OK, buildJsonObject {
            put("token", token)
            put("bridge_version", 1)
            put("expires_in", 0)
        }.toString())
    }

    private fun status(): Response {
        val prefs = Graph.prefs
        val modelParts = prefs.defaultModel.split('\t')
        val provider = modelParts.getOrNull(0)?.takeIf { it.isNotBlank() } ?: prefs.providerId
        val model = modelParts.getOrNull(1)?.takeIf { it.isNotBlank() } ?: prefs.modelId
        val variant = modelParts.getOrNull(2)?.takeIf { it.isNotBlank() } ?: prefs.variant
        val ready = runCatching {
            runBlocking(Dispatchers.IO) { withTimeoutHealth() }
        }.getOrNull() == true
        val body = buildJsonObject {
            put("bridge_version", 1)
            put("opencode_ready", ready)
            put("model_selected", provider.isNotBlank() && model.isNotBlank())
            if (provider.isNotBlank() && model.isNotBlank()) {
                put("provider_id", provider)
                put("model_id", model)
                put("variant", variant)
            }
        }
        return response(Response.Status.OK, body.toString())
    }

    private suspend fun withTimeoutHealth(): Boolean =
        kotlinx.coroutines.withTimeout(2_500) { Graph.api.healthVersion() != null }

    private fun authorized(session: IHTTPSession): Boolean {
        val token = Graph.prefs.marvyBearerToken
        if (token.isBlank()) return false
        val header = session.headers["authorization"] ?: return false
        val supplied = header.removePrefix("Bearer ").takeIf { header.startsWith("Bearer ") } ?: return false
        return MessageDigest.isEqual(token.toByteArray(), supplied.toByteArray())
    }

    private fun readBody(session: IHTTPSession): String {
        val length = session.headers["content-length"]?.toLongOrNull() ?: 0L
        if (length !in 1..MAX_BODY.toLong()) throw BodyTooLarge()
        val files = HashMap<String, String>()
        session.parseBody(files)
        val data = files["postData"] ?: throw IllegalArgumentException("missing body")
        if (data.toByteArray().size > MAX_BODY) throw BodyTooLarge()
        return data
    }

    private fun error(code: String) = """{"error":"$code"}"""
    private fun response(status: Response.IStatus, body: String) =
        newFixedLengthResponse(status, "application/json; charset=utf-8", body)

    private class BodyTooLarge : Exception()
}
