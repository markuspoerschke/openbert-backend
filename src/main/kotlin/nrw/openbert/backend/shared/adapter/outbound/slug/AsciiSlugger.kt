package nrw.openbert.backend.shared.adapter.outbound.slug

import com.ibm.icu.text.Transliterator
import nrw.openbert.backend.shared.application.port.outbound.Slugger
import org.springframework.stereotype.Component

@Component
class AsciiSlugger : Slugger {
    private val transliterator: Transliterator = Transliterator.getInstance("Any-Latin; de-ASCII")

    override fun slug(input: String): String =
        input
            .lowercase()
            .trim()
            .replace("\\s".toRegex(), SEPARATOR)
            .let(::replaceSymbols)
            .let(transliterator::transliterate)
            // Remove the characters that are not approved. Keep only letters, numbers, and hyphens.
            .replace("[^\\p{Alpha}\\p{Digit}-]+".toRegex(), "")
            // Replace double hyphens with a single hyphen
            .replace("--+".toRegex(), SEPARATOR)

    /**
     * Replaces symbols in the input string with their ASCII equivalent words.
     */
    private fun replaceSymbols(input: String) =
        SYMBOLS_MAP.entries.fold(input) { acc, (character, replacement) ->
            acc.replace(character.toString(), replacement)
        }

    companion object {
        private const val SEPARATOR = "-"

        private val SYMBOLS_MAP =
            mapOf(
                '&' to "und",
                '€' to "euro",
            )
    }
}
