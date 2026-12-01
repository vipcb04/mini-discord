Dự án: Real-time Team Collaboration Platform (giống Discord). Java 21, Spring Boot 3.x, Maven, MySQL 8, Redis, RabbitMQ.
Kiến trúc: Clean Modular Monolith, package gốc com.collab. Tôi CHỈ phụ trách module `workspace` (com.collab.workspace, database workspace_iam). Không viết code cho module messaging và engagement.
Cấu trúc: workspace/{api,application,domain,infrastructure}. Kernel dùng chung com.collab.shared (SnowflakeIdGenerator, DomainEvent, BaseException).

Quy tắc bắt buộc:
1. `domain` là Java thuần: KHÔNG import Spring, JPA, Jackson, Redis. Test bằng JUnit 5 + AssertJ, chạy dưới 1 giây, không cần Spring context hay Docker.
2. Phụ thuộc hướng vào trong: api -> application -> domain; infrastructure cài đặt các port khai báo ở domain/application.
3. JPA entity chỉ ở infrastructure, map qua lại với domain object. Controller chỉ trả DTO (record), không trả entity.
4. Module khác chỉ gọi workspace qua PermissionQueryPort và WorkspaceQueryPort (workspace.application). Không ai chạm repository của workspace.
5. Id là Long (Snowflake) sinh bởi shared SnowflakeIdGenerator, cột BIGINT, KHÔNG auto increment.
6. Constructor injection, ưu tiên record và sealed interface, không dùng Lombok.
7. Bảng tạo bằng Flyway (file V<n>__*.sql, không sửa file đã chạy); spring.jpa.hibernate.ddl-auto=validate.
8. Pattern đặt tên đúng vai trò GoF; Javadoc đầu class pattern: "Pattern: <tên> | Role: <vai trò GoF> | Why: <lý do trong dự án>".
9. Mỗi pattern có test "chứng minh pattern", @DisplayName tiếng Việt.
10. Code, tên biến, comment bằng tiếng Anh. Sau khi sinh code, giải thích ngắn bằng tiếng Việt và liệt kê các file đã tạo/sửa.
Hợp đồng cố định (KHÔNG đổi chữ ký):
- boolean PermissionQueryPort.hasPermission(Long userId, Long channelId, PermissionBit perm)
- ChannelMetadata WorkspaceQueryPort.getChannelInfo(Long channelId)
- List<Long> WorkspaceQueryPort.getMemberIdsByRole(Long serverId, Long roleId)
- Event ChannelRoleUpdatedEvent(serverId, channelId, affectedRoles), routing key workspace.acl.updated
- RealtimeBroadcastPort.broadcastToChannel(Long channelId, RealtimePacket packet) do module messaging cung cấp; tôi chỉ dùng và tạo bản NoOp.