package org.callv2.daynightpvp.update;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SemverTest {

    @Test
    void ordersByNumericParts() {
        assertTrue(Semver.isNewer("2.0.1", "2.0.0"));
        assertTrue(Semver.isNewer("2.10.0", "2.9.9"));
        assertTrue(Semver.isNewer("3.0", "2.9.9"));
        assertFalse(Semver.isNewer("2.0.0", "2.0.0"));
        assertFalse(Semver.isNewer("1.2.10", "2.0.0"));
        assertTrue(Semver.isNewer("1.2.10", "1.2.9.0")); // Modrinth uses 4-part numbers
        assertFalse(Semver.isNewer("1.2.9.0", "1.2.9"));
    }

    @Test
    void releaseBeatsItsPreReleases() {
        assertTrue(Semver.isNewer("2.0.0", "2.0.0-rc.2"));
        assertFalse(Semver.isNewer("2.0.0-rc.2", "2.0.0"));
        assertTrue(Semver.isNewer("2.0.0-rc.10", "2.0.0-rc.2"));
        assertTrue(Semver.isNewer("2.0.0-rc.1", "2.0.0-beta.4"));
        assertTrue(Semver.isNewer("2.0.1-rc.1", "2.0.0"));
    }

    @Test
    void toleratesPrefixAndBuildMetadataAndGarbage() {
        assertTrue(Semver.isNewer("v2.1.0+build.5", "2.0.0"));
        assertFalse(Semver.isNewer("latest", "2.0.0"));
        assertFalse(Semver.isNewer("", "2.0.0"));
    }
}
