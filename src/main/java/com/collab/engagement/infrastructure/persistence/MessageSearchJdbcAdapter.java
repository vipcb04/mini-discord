package com.collab.engagement.infrastructure.persistence;

import com.collab.engagement.application.port.MessageSearchPort;
import com.collab.engagement.domain.MessageSearchSpecification;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;

@Repository
public class MessageSearchJdbcAdapter implements MessageSearchPort {
    private final JdbcTemplate jdbcTemplate;

    public MessageSearchJdbcAdapter(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<SearchResult> search(MessageSearchSpecification specification, int limit) {
        StringBuilder sql = new StringBuilder("""
                SELECT m.id, m.channel_id, m.sender_id, m.content, m.created_at,
                       EXISTS (SELECT 1 FROM presence_integration.attachments a
                               WHERE a.message_id = m.id) AS has_attachments
                FROM messaging_core.messages m
                WHERE m.channel_id = ?
                """);
        List<Object> parameters = new ArrayList<>();
        parameters.add(specification.channelId());

        if (specification.senderId() != null) {
            sql.append(" AND m.sender_id = ?");
            parameters.add(specification.senderId());
        }
        if (specification.hasAttachments() != null) {
            sql.append(specification.hasAttachments()
                    ? " AND EXISTS (SELECT 1 FROM presence_integration.attachments a WHERE a.message_id = m.id)"
                    : " AND NOT EXISTS (SELECT 1 FROM presence_integration.attachments a WHERE a.message_id = m.id)");
        }
        if (!specification.query().isBlank()) {
            sql.append(" AND (MATCH(m.content) AGAINST (? IN NATURAL LANGUAGE MODE) OR LOWER(m.content) LIKE LOWER(?) ESCAPE '\\\\')");
            parameters.add(specification.query());
            String escaped = specification.query()
                    .replace("\\", "\\\\")
                    .replace("%", "\\%")
                    .replace("_", "\\_");
            parameters.add("%" + escaped + "%");
        }
        sql.append(" ORDER BY m.id DESC LIMIT ?");
        parameters.add(limit);

        return jdbcTemplate.query(sql.toString(), (result, row) -> new SearchResult(
                result.getLong("id"),
                result.getLong("channel_id"),
                result.getLong("sender_id"),
                result.getString("content"),
                result.getTimestamp("created_at").toInstant(),
                result.getBoolean("has_attachments")
        ), parameters.toArray());
    }
}
