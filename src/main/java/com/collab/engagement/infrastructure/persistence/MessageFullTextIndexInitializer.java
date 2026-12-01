package com.collab.engagement.infrastructure.persistence;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class MessageFullTextIndexInitializer implements ApplicationRunner {
    private final JdbcTemplate jdbcTemplate;

    public MessageFullTextIndexInitializer(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Integer lockAcquired = jdbcTemplate.queryForObject(
                "SELECT GET_LOCK('engagement.messages.fulltext', 15)", Integer.class);
        if (!Integer.valueOf(1).equals(lockAcquired)) {
            throw new IllegalStateException("Could not acquire MySQL lock to initialize the full-text index.");
        }
        try {
            Integer tableExists = jdbcTemplate.queryForObject("""
                    SELECT COUNT(*) FROM information_schema.tables
                    WHERE table_schema = 'messaging_core' AND table_name = 'messages'
                    """, Integer.class);
            if (tableExists == null || tableExists == 0) {
                return;
            }
            Integer indexExists = jdbcTemplate.queryForObject("""
                    SELECT COUNT(*) FROM information_schema.statistics
                    WHERE table_schema = 'messaging_core' AND table_name = 'messages'
                      AND index_name = 'idx_messages_content_fulltext'
                    """, Integer.class);
            if (indexExists == null || indexExists == 0) {
                jdbcTemplate.execute(
                        "ALTER TABLE messaging_core.messages " +
                                "ADD FULLTEXT INDEX idx_messages_content_fulltext (content)"
                );
            }
        } finally {
            jdbcTemplate.queryForObject("SELECT RELEASE_LOCK('engagement.messages.fulltext')", Integer.class);
        }
    }
}
