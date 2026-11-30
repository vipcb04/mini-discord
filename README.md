# Mini Discord — Real-time Team Collaboration Platform

Đồ án Kiến trúc Phần mềm (Năm 4) áp dụng **Clean Modular Monolith (Multi-instance)**, **Broker Pub/Sub (Redis)**, **Event-Driven Architecture (RabbitMQ)**, **CQRS (Snowflake Cursor)** và **10 GoF Design Patterns**.

## 1. Quy tắc Chống Conflict cho 3 Thành viên

Mỗi thành viên **CHỈ code bên trong thư mục module và file cấu hình riêng của mình**:

| Thành viên | Package sở hữu | File cấu hình riêng | MySQL Database (`@Table(catalog=...)`) |
| :--- | :--- | :--- | :--- |
| **Thành viên 1** | `com.collab.workspace.*` | `application-workspace.yml` | `workspace_iam` |
| **Thành viên 2** | `com.collab.messaging.*` | `application-messaging.yml` | `messaging_core` |
| **Thành viên 3** | `com.collab.engagement.*` | `application-engagement.yml` | `presence_integration` |

- Không tự ý sửa `com.collab.shared.*` hoặc `application.yml` nếu chưa báo cả nhóm.
- Giao tiếp giữa các module **chỉ đi qua** `..application.port..` và `CollabEvents` (RabbitMQ).
- Trước khi tạo Pull Request vào `develop`, bắt buộc chạy `mvn test` để kiểm tra **ArchUnit** pass 100%.

## 2. Mô hình Database (1 MySQL 8 Container → 3 Databases Độc lập)

Khi chạy Docker Compose, file `docker/mysql/init.sql` sẽ tự tạo sẵn 3 database tách biệt:
- `workspace_iam`
- `messaging_core`
- `presence_integration`

Trong code JPA của từng module, chỉ cần gắn `catalog` tương ứng trên `@Entity`:
```java
@Entity
@Table(name = "messages", catalog = "messaging_core")
public class MessageEntity { ... }
```

## 3. Chạy Hạ tầng & Hệ thống Đa Node (Docker Compose)

```bash
# 1. Chạy toàn bộ hạ tầng + 2 App Instances sau Nginx
docker compose up -d --build

# 2. Kiểm tra Nginx điều phối tải qua app-1 và app-2
curl http://localhost:8080/api/health
curl http://localhost:8080/api/health

# 3. Demo Failover khi bảo vệ: tắt nóng app-1
docker stop collab-app-1
curl http://localhost:8080/api/health
```

- **Entry Point (Nginx):** `http://localhost:8080`
- **Swagger UI:** `http://localhost:8080/swagger-ui/index.html`
- **RabbitMQ Management:** `http://localhost:15672` (`guest` / `guest`)
- **Mailpit Inbox (xem Email Offline `@mention`):** `http://localhost:8025`

## 4. Chạy Kiểm thử Kiến trúc (ArchUnit)

```bash
mvn test
```
