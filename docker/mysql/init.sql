-- Auto-create 3 isolated databases (1 per Bounded Context / Team Member)
CREATE DATABASE IF NOT EXISTS workspace_iam CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS messaging_core CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS presence_integration CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- Grant collab_user access to all 3 bounded-context databases
GRANT ALL PRIVILEGES ON workspace_iam.* TO 'collab_user'@'%';
GRANT ALL PRIVILEGES ON messaging_core.* TO 'collab_user'@'%';
GRANT ALL PRIVILEGES ON presence_integration.* TO 'collab_user'@'%';
FLUSH PRIVILEGES;
