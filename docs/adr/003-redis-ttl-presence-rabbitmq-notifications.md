# ADR 003: Redis TTL Presence and RabbitMQ Notifications

- **Trạng thái:** Chấp nhận
- **Ngày:** 2026-12-01
- **Phạm vi:** Module `engagement`

## Bối cảnh

Presence cần cập nhật nhanh khi người dùng chuyển Online, Idle, DND hoặc rời
trang; ghi từng heartbeat vào MySQL sẽ tạo tải ghi không cần thiết. Việc gửi
thông báo @mention cũng không nên làm chậm luồng gửi tin nhắn, đồng thời phải
chọn cách xử lý theo trạng thái và kênh người nhận đang xem.

## Quyết định

- Lưu trạng thái, kênh đang mở, số @mention và unread count trong Redis. Client
  heartbeat mỗi 20 giây; key Presence có TTL 35 giây để tự chuyển Offline khi
  client mất kết nối.
- Phát sự kiện MessageCreated/MentionDetected qua RabbitMQ. Consumer engagement
  kiểm tra membership/quyền xem kênh, cập nhật Redis và chọn chiến lược:
  WebSocket toast cho Online/Idle ngoài kênh đang mở, im lặng cho DND, email
  cho Offline.
- Dùng durable queue, retry tối đa 3 lần với backoff và dead-letter queue để
  lỗi xử lý không bị requeue vô hạn. Đăng ký với Mailpit để kiểm thử email local.

## Hệ quả

- Heartbeat và counter không ghi vào SQL; trạng thái stale tự hết hạn, còn
  notification được xử lý bất đồng bộ ngoài request gửi tin.
- Redis và RabbitMQ trở thành dependency khi chạy local/demo. Pub/Sub WebSocket
  vẫn có thể mất frame trong lúc client ngắt; client reconnect và tải lại lịch
  sử tin nhắn từ MySQL.
- Counter Presence/unread là dữ liệu tạm thời trong Redis, không phải lịch sử
  kiểm toán. Nếu cần số liệu bền vững cần bổ sung persistence riêng.

## Phương án đã loại

- Ghi heartbeat vào MySQL: bị loại vì tạo write amplification và dữ liệu có
  vòng đời ngắn.
- Gửi email/toast đồng bộ trong request gửi tin: bị loại vì phụ thuộc latency
  của SMTP và trạng thái kết nối client.
- Dùng một delivery path cho mọi trạng thái: bị loại vì không đáp ứng DND,
  active-channel suppression và Offline email fallback.
