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
<<<<<<< Updated upstream
=======

## 5. Workspace demo (Bước 2)

Chạy các dịch vụ cần thiết, sau đó khởi động một app local với cả hai profile `local` và `demo`:

```bash
docker compose up -d mysql redis rabbitmq
./mvnw spring-boot:run -Dspring-boot.run.profiles=local,demo
```

Flyway tự tạo schema. `DemoDataSeeder` tạo hoặc cập nhật dữ liệu khi app khởi động; log `serverId` để dùng ở các bước sau. Ba tài khoản demo đều có mật khẩu `demo`:

| Email | Vai trò trong server Demo |
| :--- | :--- |
| `tv1@demo.com` | Owner, ADMIN |
| `tv2@demo.com` | MEMBER |
| `tv3@demo.com` | MEMBER |

### Kịch bản demo Bước 2

1. Đăng nhập qua `POST /api/auth/login` bằng `tv1@demo.com` và lưu `accessToken`.
2. Dùng token gọi `GET /api/servers/{serverId}/tree`; ADMIN thấy cả `Public` và `Staff`.
3. Đăng nhập bằng `tv2@demo.com`, gọi cùng endpoint với token MEMBER. MEMBER thấy hai kênh Public (`#general`, `#announcements`) nhưng không thấy category Staff, bao gồm `#dev-updates` và `#staff-chat`.
4. Gọi `GET /api/demo/permission-benchmark` với Bearer token. Endpoint chỉ tồn tại khi bật profile `demo`; phản hồi gồm 1000 lần kiểm tra, `averageMicros`, `p95Micros` và `cacheHitRatio` (tỷ lệ từ 0 đến 1) để đưa vào slide.

Ví dụ đăng nhập và gọi benchmark:

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"tv2@demo.com","password":"demo"}'
curl http://localhost:8080/api/demo/permission-benchmark \
  -H "Authorization: Bearer <accessToken>"
```

Các tài khoản/mật khẩu này chỉ dành cho môi trường demo local; không bật profile `demo` trong production.

### Kịch bản demo Thành viên 3 (Presence, notification, search, attachment, webhook)

Khởi động backend bằng profile `local,demo` như trên, sau đó chạy frontend bằng `npm run dev`. Đăng nhập ít nhất hai cửa sổ trình duyệt bằng các tài khoản demo; dùng ID server/kênh từ workspace tree.

1. **Presence và unread:** mở cùng server ở cả hai cửa sổ. Đổi trạng thái một tài khoản sang `DND` hoặc `Offline`, rồi gửi tin ở kênh mà tài khoản đó không mở. Mention làm tăng số trên icon server; kênh chưa đọc được in đậm và hết in đậm khi mở kênh. Email khi Offline xem ở `http://localhost:8025`.
2. **Tìm kiếm và tệp đính kèm:** tải ảnh lên từ nút `+`, gửi cùng nội dung tin nhắn, sau đó tìm bằng một từ trong nội dung. Tệp chỉ có thể gắn vào tin nhắn bởi tài khoản đã tải lên.
3. **Webhook:** gửi alert vào một kênh đang mở; card sẽ xuất hiện realtime:

```bash
curl -X POST "http://localhost:8080/api/webhooks/local-demo-webhook-token?channelId=<channelId>" \
  -H "Content-Type: application/json" \
  -d '{"title":"Deploy complete","message":"Build passed","source":"CI","color":"#22C55E"}'
```

Token demo chỉ dùng local; cấu hình token khác bằng biến môi trường `WEBHOOK_TOKEN`.

Có thể đổi adapter lưu tệp trong PowerShell trước khi chạy backend:

```powershell
$env:STORAGE_PROVIDER = "cloud-mock" # đổi thành "local" để lưu tệp trong ./uploads
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local,demo"
```

Tài liệu bàn giao module Thành viên 3:

- [Kịch bản failover đa node (TC.3)](./docs/member-3-multi-node-failover.md)
- [ADR-003: Redis TTL Presence và RabbitMQ Notifications](./docs/adr/003-redis-ttl-presence-rabbitmq-notifications.md)
- [C4 Context](./docs/c4/engagement-context.puml), [Container](./docs/c4/engagement-container.puml), [Component](./docs/c4/engagement-component.puml)
- [UML State + Strategy](./docs/uml/member-3-state-strategy.puml), [Search Specification](./docs/uml/member-3-search-specification.puml), [Storage + Webhook Adapter](./docs/uml/member-3-adapter-factory.puml)

## Frontend workspace (React + Vite)

Frontend nằm riêng trong `frontend/` để dùng chung repository mà không ảnh hưởng Maven:

```bash
cd frontend
npm install
npm run dev
```

Mở URL Vite hiển thị trong terminal (thường là `http://localhost:5173`). Vite proxy `/api` và `/ws` tới backend tại `localhost:8080`; chạy backend với profile `local` trước khi đăng nhập. Giao diện có đăng nhập/đăng ký, server/mã mời, cây kênh và chỉnh quyền ACL theo role. Mở quyền channel cần ADMIN; event cập nhật ACL nhận qua STOMP `/ws`.

Build kiểm tra TypeScript và tạo bundle production bằng `npm run build`.
>>>>>>> Stashed changes
