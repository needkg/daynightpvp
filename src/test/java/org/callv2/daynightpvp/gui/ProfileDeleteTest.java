package org.callv2.daynightpvp.gui;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProfileDeleteTest {

    @Test
    void anUnusedProfileWhoseFileExistsMayBeDeleted() {
        assertEquals(ProfileDelete.Verdict.OK, ProfileDelete.check("vip", List.of(), true));
    }

    @Test
    void theDefaultProfileIsNeverDeletedWhateverElseIsTrue() {
        assertEquals(ProfileDelete.Verdict.DEFAULT, ProfileDelete.check("default", List.of(), true));
        assertEquals(ProfileDelete.Verdict.DEFAULT, ProfileDelete.check("default", List.of("world"), false));
    }

    @Test
    void aProfileSomeWorldUsesIsKept() {
        assertEquals(ProfileDelete.Verdict.IN_USE, ProfileDelete.check("vip", List.of("world"), true));
    }

    @Test
    void aProfileWhoseFileIsAlreadyGoneHasNothingToDelete() {
        assertEquals(ProfileDelete.Verdict.FILE_GONE, ProfileDelete.check("vip", List.of(), false));
    }

    @Test
    void theNameIsComparedExactlyBecauseOnlyTheBuiltInNameIsProtected() {
        assertEquals(ProfileDelete.Verdict.OK, ProfileDelete.check("Default", List.of(), true));
    }
}
