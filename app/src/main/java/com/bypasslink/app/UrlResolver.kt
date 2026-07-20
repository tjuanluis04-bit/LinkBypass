package com.bypasslink.app

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Resultado de resolver un enlace: la URL final tras seguir todas las
 * redirecciones HTTP (301/302/303/307/308), más la lista de "saltos"
 * intermedios por los que pasó, para que el usuario pueda ver el camino.
 */
data class ResolveResult(
    val finalUrl: String,
    val hops: List<String>
)

sealed class ResolveOutcome {
    data class Success(val result: ResolveResult) : ResolveOutcome()
    data class Failure(val message: String) : ResolveOutcome()
}

object UrlResolver {

    // OkHttp sigue las redirecciones automáticamente. Con followRedirects/
    // followSslRedirects activados, response.request.url ya es la URL final.
    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private val USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

    /**
     * Sigue la cadena de redirecciones de [rawUrl] y devuelve la URL final.
     * Se ejecuta de forma síncrona: debe llamarse desde un hilo en segundo plano.
     */
    fun resolve(rawUrl: String): ResolveOutcome {
        val normalized = normalize(rawUrl) ?: return ResolveOutcome.Failure(
            "URL no válida. Debe empezar por http:// o https://"
        )

        val request = Request.Builder()
            .url(normalized)
            .header("User-Agent", USER_AGENT)
            // Algunos servidores no responden bien a HEAD, así que usamos GET.
            .get()
            .build()

        return try {
            client.newCall(request).execute().use { response: Response ->
                if (!response.isSuccessful && response.code >= 400) {
                    return ResolveOutcome.Failure("El servidor respondió con código ${response.code}")
                }

                val hops = mutableListOf<String>()
                var prior = response.priorResponse
                while (prior != null) {
                    hops.add(0, prior.request.url.toString())
                    prior = prior.priorResponse
                }

                ResolveOutcome.Success(
                    ResolveResult(
                        finalUrl = response.request.url.toString(),
                        hops = hops
                    )
                )
            }
        } catch (e: IOException) {
            ResolveOutcome.Failure(e.message ?: "Error de red desconocido")
        } catch (e: Exception) {
            ResolveOutcome.Failure(e.message ?: "Error desconocido")
        }
    }

    private fun normalize(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        val withScheme = if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            "https://$trimmed"
        } else {
            trimmed
        }
        return try {
            val url = okhttp3.HttpUrl.parse(withScheme) ?: return null
            url.toString()
        } catch (e: Exception) {
            null
        }
    }
}
