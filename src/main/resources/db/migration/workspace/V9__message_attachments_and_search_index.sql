CREATE TABLE IF NOT EXISTS messaging_core.message_attachments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    message_id BIGINT NOT NULL,
    file_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_message_attachment UNIQUE (message_id, file_id),
    INDEX idx_message_attachments_file_id (file_id)
) ENGINE=InnoDB
  DEFAULT CHARACTER SET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;

SET @message_fulltext_index_exists = (
    SELECT COUNT(*)
    FROM information_schema.statistics
    WHERE table_schema = 'messaging_core'
      AND table_name = 'messages'
      AND index_name = 'idx_messages_content_fulltext'
);

SET @create_message_fulltext_sql = IF(
    @message_fulltext_index_exists = 0,
    'CREATE FULLTEXT INDEX idx_messages_content_fulltext ON messaging_core.messages(content) WITH PARSER ngram',
    'SELECT 1'
);

PREPARE create_message_fulltext_statement FROM @create_message_fulltext_sql;
EXECUTE create_message_fulltext_statement;
DEALLOCATE PREPARE create_message_fulltext_statement;
