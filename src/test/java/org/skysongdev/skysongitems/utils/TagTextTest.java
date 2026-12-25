package org.skysongdev.skysongitems.utils;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class TagTextTest {
    @Test
    void tokensSplitOnSpacesOutsideQuotesAndKeepWhatWasTyped() {
        String[] typed = {"title", "\"Fire", "Resistance\"", "24h"};

        assertArrayEquals(new String[]{"title", "\"Fire Resistance\"", "24h"}, TagText.tokens(typed).orElseThrow());
    }

    @Test
    void anEscapedQuoteNeitherOpensNorClosesAndAnOpenQuoteGivesNoTokens() {
        assertArrayEquals(new String[]{"a\\\"b", "c"}, TagText.tokens(new String[]{"a\\\"b", "c"}).orElseThrow());
        assertEquals(Optional.empty(), TagText.tokens(new String[]{"\"open", "value"}));
    }

    @Test
    void unquoteTakesQuotesAwayAndReadsOnlyQuoteAndBackslashEscapes() {
        assertEquals("Fire Resistance", TagText.unquote("\"Fire Resistance\""));
        assertEquals("say \"hi\" \\ C:\\dir", TagText.unquote("say \\\"hi\\\" \\\\ C:\\dir"));
    }

    @Test
    void quoteGivesTextThatUnquotesToTheSameValue() {
        for (String value : new String[]{"plain", "two words", "", "a \"quote\"", "back\\slash"}) {
            String text = TagText.quote(value);

            assertEquals(1, TagText.tokens(new String[]{text}).orElseThrow().length, text);
            assertEquals(value, TagText.unquote(text));
        }
    }

    @Test
    void elementsSplitOnCommasOutsideQuotesAndBracketsAreNone() {
        assertEquals(List.of("a", "b c", "d,e", ""), TagText.elements("a,\"b c\",\"d,e\","));
        assertEquals(List.of(), TagText.elements("[]"));
    }

    @Test
    void ofArrayGivesTextWhoseElementsAreTheSameValues() {
        List<String> values = List.of("plain", "two words", "a,b", "", "[]", "#2", "say \"hi\"");

        assertEquals(values, TagText.elements(TagText.ofArray(values)));
        assertEquals("[]", TagText.ofArray(List.of()));
        assertEquals("1,2", TagText.ofArray(List.of(1, 2)));
    }
}
