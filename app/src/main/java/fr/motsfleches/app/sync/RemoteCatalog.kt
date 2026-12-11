package fr.motsfleches.app.sync

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL

/**
 * Le serveur de grilles est volontairement minimal : de simples fichiers statiques
 * (GitHub Pages, un bucket, Firebase Hosting…).
 *
 *   <base>/index.json          → { "puzzles": [ { "id": "demo-002", "path": "puzzles/demo-002.json" } ] }
 *   <base>/puzzles/<id>.json   → une grille au format PuzzleParser
 */
class RemoteCatalog(private val baseUrl: String) {
    val isConfigured: Boolean get() = baseUrl.isNotBlank()

    @Serializable data class Index(val puzzles: List<Entry>)
    @Serializable data class Entry(val id: String, val path: String)

    private val json = Json { ignoreUnknownKeys = true }

    fun fetchIndex(): List<Entry> =
        json.decodeFromString(Index.serializer(), get("index.json")).puzzles

    fun download(entry: Entry): String = get(entry.path)

    private fun get(path: String): String {
        val url = URL(baseUrl.trimEnd('/') + "/" + path.trimStart('/'))
        val conn = url.openConnection() as HttpURLConnection
        conn.connectTimeout = 10_000
        conn.readTimeout = 15_000
        try {
            if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode} sur $url")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
