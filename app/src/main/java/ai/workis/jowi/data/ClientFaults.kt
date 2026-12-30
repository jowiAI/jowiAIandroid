package ai.workis.jowi.data

import ai.workis.jowi.Graph
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import okhttp3.Interceptor
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Converter
import retrofit2.Retrofit
import java.lang.reflect.Type

/**
 * The one fault the server cannot see (ledger 283; Django `2026-12-30_kirik_kapi_alarmi.md` §2):
 * an answer arrived and the app could not read it. `POST client-fault/ {kind: "decode", path,
 * method, hint}` — once per door per launch, never retried, its own failure shown to nobody.
 * No body, no query string: only the door and the field that failed. 404 / 405 / 5xx are NOT
 * reported from here — the server records those itself.
 */
object ClientFaults {
    private val reported = HashSet<String>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** The call being answered on this thread: OkHttp runs the interceptors and hands the
     *  response to Retrofit's converter on the same dispatcher thread, one call at a time. */
    private val asked = ThreadLocal<Pair<String, String>>()

    /** Notes the door (method, path without the query string) for the converter that follows. */
    val marker = Interceptor { chain ->
        val req = chain.request()
        asked.set(req.method to req.url.encodedPath)
        chain.proceed(req)
    }

    /**
     * "$.quote.lines[0].qty: Unexpected JSON token…" — the path first, then the expectation;
     * the library's "JSON input: …" tail (a piece of the BODY) and any quoted literal value are
     * cut away, and the whole is at most 200 characters.
     */
    fun hint(message: String?): String {
        var m = (message ?: "").substringBefore("JSON input").trim()
        m = m.replace(Regex("""literal '[^']*'"""), "literal")
        val at = m.lastIndexOf(" at path: ")
        if (at >= 0) {
            val path = m.substring(at + " at path: ".length).lineSequence().firstOrNull().orEmpty().trim()
            val why = m.substring(0, at).replace(Regex("""\s+"""), " ").trim()
            m = if (path.isEmpty()) why else "$path: $why"
        } else m = m.replace(Regex("""\s+"""), " ")
        return m.take(200)
    }

    /** True the first time a door is named in this launch; the reporting door itself never. */
    fun first(path: String): Boolean =
        !path.contains("client-fault") && synchronized(reported) { reported.add(path) }

    internal fun unread(e: SerializationException) {
        val (method, path) = asked.get() ?: return
        if (!first(path)) return
        val body = jsonBody("kind" to "decode", "path" to path, "method" to method, "hint" to hint(e.message))
        scope.launch { runCatching { Graph.api.clientFault(body).close() } }
    }

    /** Wraps the JSON converter: a decode failure is reported, then thrown on as it was. */
    class Factory(private val inner: Converter.Factory) : Converter.Factory() {
        override fun responseBodyConverter(type: Type, annotations: Array<out Annotation>, retrofit: Retrofit): Converter<ResponseBody, *>? {
            val c = inner.responseBodyConverter(type, annotations, retrofit) ?: return null
            return Converter<ResponseBody, Any?> { body ->
                try { c.convert(body) } catch (e: SerializationException) { unread(e); throw e }
            }
        }

        override fun requestBodyConverter(
            type: Type, parameterAnnotations: Array<out Annotation>, methodAnnotations: Array<out Annotation>, retrofit: Retrofit,
        ): Converter<*, RequestBody>? = inner.requestBodyConverter(type, parameterAnnotations, methodAnnotations, retrofit)
    }
}

/** `GET console/system/faults/` · `POST …/faults/{id|all}/seen/` → `{faults[…], count}` (the id a NUMBER). */
@Serializable
data class ConsoleFaults(
    val faults: List<ConsoleFault>? = null,
)

@Serializable
data class ConsoleFault(
    @Serializable(with = FlexString::class) val id: String? = null,
    val kind: String? = null,
    val sentence: String? = null,
    val hint: String? = null,
    val lastAt: String? = null,
)
