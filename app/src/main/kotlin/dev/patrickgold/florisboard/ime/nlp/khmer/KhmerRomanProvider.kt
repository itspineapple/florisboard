package dev.patrickgold.florisboard.ime.nlp.khmer

import android.content.Context
import dev.patrickgold.florisboard.ime.core.Subtype
import dev.patrickgold.florisboard.ime.editor.EditorContent
import dev.patrickgold.florisboard.ime.editor.EditorRange
import dev.patrickgold.florisboard.ime.nlp.BreakIteratorGroup
import dev.patrickgold.florisboard.ime.nlp.SuggestionCandidate
import dev.patrickgold.florisboard.ime.nlp.SuggestionProvider
import dev.patrickgold.florisboard.ime.nlp.WordSuggestionCandidate
import dev.patrickgold.florisboard.lib.devtools.flogError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Phrase-mode romanized Khmer input: the Latin letters and spaces typed since the last commit stay composing, and
 * the candidates are whole-phrase conversions by [SamdeiDecoder]. The last candidate is the Latin text as typed.
 */
class KhmerRomanProvider(val context: Context) : SuggestionProvider {
    companion object {
        const val ProviderId = "org.florisboard.nlp.providers.khmer.roman"
        private const val MAX_WORDS_PER_PIECE = 8 // as the model card asks: longer inputs repeat words
    }

    override val providerId = ProviderId

    private val loadLock = Mutex()
    private var decoder: SamdeiDecoder? = null

    private suspend fun decoder(): SamdeiDecoder = loadLock.withLock {
        decoder ?: withContext(Dispatchers.IO) {
            fun asset(name: String) = context.assets.open("khmer/$name").use { it.readBytes() }
            SamdeiDecoder(asset("encoder_kv.int8.onnx"), asset("decoder_step.int8.onnx"), asset("vocab.json").decodeToString())
        }.also { decoder = it }
    }

    override suspend fun create() {}

    override suspend fun preload(subtype: Subtype) {
        if (subtype.nlpProviders.suggestion == ProviderId) decoder()
    }

    override suspend fun suggest(
        subtype: Subtype,
        content: EditorContent,
        maxCandidateCount: Int,
        allowPossiblyOffensive: Boolean,
        isPrivateSession: Boolean,
    ): List<SuggestionCandidate> {
        val raw = content.composingText.trim()
        if (raw.isEmpty()) return emptyList()
        val pieces = raw.split(' ').filter { it.isNotEmpty() }.chunked(MAX_WORDS_PER_PIECE).map { it.joinToString(" ") }
        val texts = try {
            val dec = decoder()
            val prefix = pieces.dropLast(1).joinToString("") { dec.beam(it, k = 1)[0].first + " " }
            dec.beam(pieces.last()).map { prefix + it.first }
        } catch (e: Exception) {
            flogError { "Khmer conversion failed for '$raw': $e" }
            emptyList()
        }
        // Beams often differ only in where a space goes; keep the first of each.
        val seen = mutableSetOf<String>()
        return (texts + raw)
            .filter { seen.add(it.replace(" ", "")) }
            .take(maxCandidateCount)
            .map { WordSuggestionCandidate(text = it, confidence = 0.5, sourceProvider = this) }
    }

    override suspend fun notifySuggestionAccepted(subtype: Subtype, candidate: SuggestionCandidate) {}

    override suspend fun notifySuggestionReverted(subtype: Subtype, candidate: SuggestionCandidate) {}

    override suspend fun removeSuggestion(subtype: Subtype, candidate: SuggestionCandidate) = false

    override suspend fun getListOfWords(subtype: Subtype) = emptyList<String>()

    override suspend fun getFrequencyForWord(subtype: Subtype, word: String) = 0.0

    override suspend fun destroy() {
        loadLock.withLock {
            decoder?.close()
            decoder = null
        }
    }

    /**
     * The trailing run of ASCII letters, digits and spaces after the last commit, starting at its first letter.
     * Digits are kept because chat spelling writes ៗ as "2" (kmeng2 -> ក្មេងៗ); a run of only digits stays plain.
     */
    override suspend fun determineLocalComposing(
        subtype: Subtype,
        textBeforeSelection: CharSequence,
        breakIterators: BreakIteratorGroup,
        localLastCommitPosition: Int,
    ): EditorRange {
        val end = textBeforeSelection.length
        var start = end
        while (start > localLastCommitPosition.coerceAtLeast(0) && textBeforeSelection[start - 1].let { it == ' ' || it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' }) {
            start--
        }
        while (start < end && textBeforeSelection[start].let { it == ' ' || it in '0'..'9' }) start++
        return if (start < end) EditorRange(start, end) else EditorRange.Unspecified
    }

    override val forcesSuggestionOn
        get() = true
}
