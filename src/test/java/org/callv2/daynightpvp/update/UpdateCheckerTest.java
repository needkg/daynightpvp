package org.callv2.daynightpvp.update;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class UpdateCheckerTest {

    @Test
    void picksTheNewestReleaseAndSkipsPreReleases() {
        var versions = JsonParser.parseString("""
                [{"version_type":"beta","version_number":"2.1.0-rc.1"},
                 {"version_type":"release","version_number":"2.0.0"},
                 {"version_type":"release","version_number":"1.2.10"}]""").getAsJsonArray();
        assertEquals("2.0.0", UpdateChecker.newestRelease(versions));
    }

    @Test
    void returnsNullWhenThereIsNoRelease() {
        assertNull(UpdateChecker.newestRelease(JsonParser.parseString("[]").getAsJsonArray()));
    }
}
