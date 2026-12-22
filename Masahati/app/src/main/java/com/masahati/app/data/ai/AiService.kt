package com.masahati.app.data.ai

/** Summary length requested by the user in the editor. */
enum class SummaryLength { SHORT, MID, FULL }

/**
 * Pluggable AI interface. The app ships with a fully local extractive
 * summarizer (no network, no data leaves the device). To connect a real
 * remote AI service later, implement this interface with an HTTP client
 * and swap the instance in [AppContainer] — the editor UI stays unchanged.
 */
interface AiService {
    suspend fun summarize(text: String, length: SummaryLength): String
}

/**
 * Local extractive summarizer: scores sentences by word frequency and
 * picks the most informative ones. Deterministic, offline, privacy-safe.
 */
class LocalSummaryService : AiService {
    override suspend fun summarize(text: String, length: SummaryLength): String {
        val clean = text.replace(Regex("[*_~=#>]"), "").trim()
        if (clean.isBlank()) return "لا يوجد نص كافٍ لتلخيصه."
        val sentences = clean
            .split(Regex("(?<=[.!؟?\\n])\\s+"))
            .map { it.trim() }
            .filter { it.length > 8 }
        if (sentences.isEmpty()) return clean.take(200)

        val words = clean.lowercase()
            .split(Regex("[^\\p{L}\\p{N}]+"))
            .filter { it.length > 2 }
        val freq = words.groupingBy { it }.eachCount()
        val scored = sentences.map { s ->
            val ws = s.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length > 2 }
            val score = ws.sumOf { freq[it] ?: 0 }.toDouble() / (ws.size + 1)
            s to score
        }.sortedByDescending { it.second }

        val count = when (length) {
            SummaryLength.SHORT -> 1
            SummaryLength.MID -> 2
            SummaryLength.FULL -> 3
        }
        val picked = scored.take(count).map { it.first }
        // Restore original order for readability.
        val ordered = sentences.filter { it in picked }
        return when (length) {
            SummaryLength.SHORT -> "• " + ordered.joinToString(" ")
            SummaryLength.MID -> "ملخص الفكرة:\n" + ordered.joinToString("\n")
            SummaryLength.FULL -> "قراءة تفصيلية (محلية):\n" +
                ordered.mapIndexed { i, s -> "${i + 1}. $s" }.joinToString("\n")
        }
    }
}
