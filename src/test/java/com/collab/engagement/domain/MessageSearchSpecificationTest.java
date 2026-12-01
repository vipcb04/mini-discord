package com.collab.engagement.domain;

import com.collab.engagement.domain.search.MessageSearchSpecification;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MessageSearchSpecificationTest {
    @Test
    void combinesKeywordSenderChannelAndAttachmentFilters() {
        var spec = new MessageSearchSpecification("hello", 7L, 3L, true);
        assertTrue(spec.matches(new MessageSearchSpecification.SearchableMessage(
                1L, 3L, 7L, "Hello everyone", true)));
        assertFalse(spec.matches(new MessageSearchSpecification.SearchableMessage(
                2L, 3L, 7L, "Goodbye", true)));
    }
}
