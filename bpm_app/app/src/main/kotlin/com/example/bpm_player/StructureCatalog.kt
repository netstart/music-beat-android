package com.example.bpm_player

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Catálogo público de estruturas no GitHub (pasta `structures/` do repositório, formato do emusicality).
 * O app baixa o `songs.json` (no máximo 1×/dia) e, se a música estiver lá, o `breakdown.json` dela.
 * Só título + artista decidem o id; nada do aparelho é enviado. Chamar fora da main thread.
 */
object StructureCatalog {

    private const val BASE = "https://raw.githubusercontent.com/netstart/music-beat-android/main/structures/"
    private const val MAX_AGE_MS = 24 * 60 * 60 * 1000L

    /** Estrutura revisada do catálogo para esta música, ou null (fora do catálogo, sem rede ou erro). */
    fun find(context: Context, title: String, artist: String): ManualStructure? = runCatching {
        val id = ManualStructure.slug("$title $artist")
        val entry = catalog(context).optJSONObject(id) ?: return null
        ManualStructure.fromJson(entry, JSONObject(get("$BASE$id/breakdown.json")))
    }.getOrNull()

    private fun catalog(context: Context): JSONObject {
        val f = File(context.cacheDir, "catalog-songs.json")
        if (!f.exists() || System.currentTimeMillis() - f.lastModified() > MAX_AGE_MS) {
            runCatching { f.writeText(get("${BASE}songs.json")) }
        }
        return runCatching { JSONObject(f.readText()) }.getOrDefault(JSONObject())
    }

    private fun get(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        return try {
            conn.connectTimeout = 5000
            conn.readTimeout = 5000
            check(conn.responseCode == 200) { "HTTP ${conn.responseCode}" }
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
