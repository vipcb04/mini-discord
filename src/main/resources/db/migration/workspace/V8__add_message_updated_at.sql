SET @updated_at_exists = (
    SELECT COUNT(*)
    FROM information_schema.columns
    WHERE table_schema = 'messaging_core'
      AND table_name = 'messages'
      AND column_name = 'updated_at'
);

SET @add_updated_at_sql = IF(
    @updated_at_exists = 0,
    'ALTER TABLE messaging_core.messages ADD COLUMN updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)',
    'SELECT 1'
);

PREPARE add_updated_at_statement FROM @add_updated_at_sql;
EXECUTE add_updated_at_statement;
DEALLOCATE PREPARE add_updated_at_statement;
