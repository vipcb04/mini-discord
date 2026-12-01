# ADR-002: Redis Pub/Sub WebSocket Backplane & Snowflake ID Cursor Pagination

## Status
Accepted

## Context
Trong hệ thống chat nhóm thời gian thực chạy đa phiên bản (`app-1`, `app-2` đứng sau Nginx Load Balancer):
1. **Stateful WebSocket Problem:** Kết nối STOMP/WebSocket của User A nằm trong RAM của `app-1`, trong khi kết nối của User B nằm trên `app-2`. Nếu dùng bộ nhớ cục bộ của Spring SimpleBroker thì User B sẽ không bao giờ nhận được tin nhắn từ User A.
2. **Offset Pagination Drift:** Trong kênh chat có tin nhắn mới đến liên tục, phân trang kiểu `LIMIT 50 OFFSET 50` vừa chậm trên MySQL khi bảng lớn, vừa gây trùng lặp hoặc bỏ sót tin nhắn khi người dùng cuộn ngược lên trên.

## Decision
1. **Redis Pub/Sub Backplane:** Mọi sự kiện real-time đều được phát qua `RealtimeBroadcastPort` (`RedisPubSubBroadcastAdapter`) vào kênh Redis `collab:ws:broadcast`. Cả `app-1` và `app-2` đều đăng ký `RedisPubSubMessageListener` để chuyển tiếp gói tin xuống các WebSocket session cục bộ thuộc `/topic/channel.{channelId}`.
2. **CQRS + 64-bit Snowflake ID Cursor Pagination:** Tách `MessageCommandService` (ghi nối đuôi với mã Snowflake tăng dần theo thời gian, mỗi node mang `SNOWFLAKE_NODE_ID` riêng) và `MessageQueryService` (truy vấn `WHERE channel_id = :channelId AND id < :beforeId ORDER BY id DESC LIMIT :limit`, không dùng `OFFSET`, khóa cứng bằng ArchUnit).

## Consequences
- **Ưu điểm:** Mở rộng ngang tức thì (chỉ cần thêm node `app-3`), chịu lỗi Failover mượt khi chạy `docker stop collab-app-1`, và tải lịch sử tin nhắn ổn định ở độ phức tạp O(log N) nhờ Clustered Index trên khóa chính `id`.
- **Đánh đổi:** Redis Pub/Sub theo cơ chế *at-most-once* trong lúc mạng đứt quãng; bù lại client tự động gọi lại `GET /api/channels/{id}/messages` (CQRS Query) sau khi reconnect để đồng bộ đầy đủ tin nhắn từ MySQL.
