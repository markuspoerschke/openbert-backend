package nrw.openbert.backend.shared.adapter.outbound.slug

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource

class AsciiSluggerTest {
    @ParameterizedTest
    @MethodSource("provideTestData")
    fun `test string is converted to slug`(
        input: String,
        expected: String,
    ) {
        assertEquals(
            expected,
            AsciiSlugger().slug(input),
        )
    }

    companion object {
        @JvmStatic
        fun provideTestData() =
            listOf(
                Arguments.of("", ""),
                Arguments.of("foo", "foo"),
                Arguments.of("BAR", "bar"),
                Arguments.of("Foo-Bar", "foo-bar"),
                Arguments.of("Hello!", "hello"),
                Arguments.of("éèáàâe", "eeaaae"),
                Arguments.of("äöüß", "aeoeuess"),
                Arguments.of("A & B", "a-und-b"),
                Arguments.of("5 €", "5-euro"),
                Arguments.of("Привет", "privet"),
                Arguments.of("a / b", "a-b"),
            )
    }
}
