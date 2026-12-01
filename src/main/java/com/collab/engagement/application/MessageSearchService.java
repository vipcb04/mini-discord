package com.collab.engagement.application;

import com.collab.engagement.domain.search.MessageSearchSpecification;
import com.collab.messaging.application.port.MessageSearchQueryPort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MessageSearchService {
    private final MessageSearchQueryPort searchQuery;

    public MessageSearchService(MessageSearchQueryPort searchQuery) {
        this.searchQuery = searchQuery;
    }

    public List<MessageSearchSpecification.SearchableMessage> search(MessageSearchSpecification specification) {
        return searchQuery.search(
                        specification.keyword(),
                        specification.senderId(),
                        specification.channelId(),
                        specification.withAttachment(),
                        50
                ).stream()
                .map(result -> new MessageSearchSpecification.SearchableMessage(
                        result.id(),
                        result.channelId(),
                        result.senderId(),
                        result.content(),
                        result.hasAttachment()))
                .filter(specification::matches)
                .toList();
    }
}
