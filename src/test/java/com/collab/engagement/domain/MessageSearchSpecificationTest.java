package com.collab.engagement.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MessageSearchSpecificationTest {
    @Test
    void combinesChannelSenderAttachmentAndKeywordCriteria() {
        MessageSearchSpecification specification =
                new MessageSearchSpecification("release", 42L, 7L, true);

        assertTrue(specification.matches(new MessageSearchSpecification.SearchCandidate(
                7L, 42L, "Prepare RELEASE notes", true
        )));
        assertFalse(specification.matches(new MessageSearchSpecification.SearchCandidate(
                7L, 42L, "Prepare release notes", false
        )));
        assertFalse(specification.matches(new MessageSearchSpecification.SearchCandidate(
                8L, 42L, "Prepare release notes", true
        )));
    }
}
