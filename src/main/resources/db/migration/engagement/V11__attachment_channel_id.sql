SET @attachment_channel_id_migration = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE presence_integration.attachments ADD COLUMN channel_id BIGINT NULL',
        'SELECT 1'
    )
    FROM information_schema.columns
    WHERE table_schema = 'presence_integration'
      AND table_name = 'attachments'
      AND column_name = 'channel_id'
);

PREPARE attachment_channel_id_statement FROM @attachment_channel_id_migration;
EXECUTE attachment_channel_id_statement;
DEALLOCATE PREPARE attachment_channel_id_statement;
