package org.skysongdev.skysongitems.apiimpl;

import org.junit.jupiter.api.Test;
import org.skysongdev.skysongitems.api.BrewResults;
import org.skysongdev.skysongitems.api.SkysongItemsApi;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests {@link BrewResults}, the API form of {@code /si brewing meta}. */
class BrewResultsApiTest extends MockBukkitTest {
    @Test
    void setCleanMarksTheResultAndTellsWhetherItChanged() {
        loadTestPlugin();
        BrewResults results = SkysongItemsApi.get().brewResults();

        assertTrue(results.setClean("skysong:animal_glue", true));
        assertFalse(results.setClean("animal_glue", true));

        assertEquals(List.of("animal_glue"), results.clean());
        assertTrue(results.isClean("skysong:animal_glue"));
        assertTrue(results.setClean("animal_glue", false));
        assertFalse(results.isClean("animal_glue"));
    }
}
