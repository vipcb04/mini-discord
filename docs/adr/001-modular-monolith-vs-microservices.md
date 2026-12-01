# ADR 001: Modular Monolith thay vì Microservices

- **Trạng thái:** Chấp nhận
- **Ngày:** 2026-12-01
- **Phạm vi:** Nền tảng cộng tác, trọng tâm module `workspace`

## Bối cảnh

Ứng dụng cần nhiều khả năng liên kết chặt: workspace/định danh, messaging và
engagement. Workspace quản lý người dùng, server, role, channel, lời mời và
quyền; các module khác cần truy vấn thông tin workspace hoặc phát sự kiện để
phối hợp. Dự án hiện dùng Java 21, Spring Boot 3, Maven và có thể triển khai
ban đầu với một nhóm nhỏ. Vận hành nhiều dịch vụ, pipeline và môi trường phân
tán ngay từ đầu sẽ làm tăng chi phí trước khi nhu cầu scale độc lập được chứng
minh.

## Quyết định

Tổ chức ứng dụng thành **modular monolith**: một ứng dụng Spring Boot có các
module tách biệt theo nghiệp vụ (`workspace`, `messaging`, `engagement`) và
module dùng chung `shared`. Trong mỗi module, giữ các lớp `api`,
`application`, `domain`, `infrastructure`; phụ thuộc hướng vào domain. Module
khác chỉ giao tiếp với workspace qua các port công khai trong
`workspace.application`. Sự kiện cần xử lý bất đồng bộ đi qua RabbitMQ; mỗi
module sở hữu adapter và dữ liệu của mình, workspace dùng database
`workspace_iam`.

## Lý do

- Dễ phát triển, chạy và kiểm thử như một ứng dụng duy nhất, đồng thời giữ
  ranh giới nghiệp vụ rõ bằng package, port và kiểm tra kiến trúc.
- Gọi use case nội bộ qua port không cần thêm network hop; domain workspace có
  thể được kiểm thử độc lập với Spring và hạ tầng.
- RabbitMQ đã hỗ trợ các tương tác bất đồng bộ như cập nhật ACL và sự kiện
  moderation, tạo đường giao tiếp ít ràng buộc hơn giữa các module.
- Có thể tách riêng module thành dịch vụ sau này khi tải, quyền sở hữu dữ liệu
  hoặc nhu cầu triển khai độc lập tạo ra lợi ích cụ thể.

## Hệ quả

- Một lần triển khai hiện tác động toàn ứng dụng; module chưa thể scale hoặc
  phát hành độc lập.
- Cần duy trì ranh giới bằng quy ước package, ArchUnit và việc không truy cập
  repository/entity của module khác.
- Lỗi hạ tầng hoặc cấu hình dùng chung có thể ảnh hưởng nhiều module; các luồng
  qua broker cần xử lý retry, dead-letter và tính lặp an toàn.
- Tách dịch vụ trong tương lai đòi hỏi thay lời gọi đồng bộ qua port bằng API
  mạng khi thích hợp, xác định quyền sở hữu dữ liệu và xử lý eventual
  consistency. Không chia sẻ bảng giữa các module.

## Phương án đã loại

- **Microservices ngay từ đầu:** bị loại vì chi phí vận hành, quan sát, bảo mật
  liên dịch vụ và nhất quán dữ liệu chưa tương xứng với quy mô hiện tại.
- **Monolith không chia module:** bị loại vì phụ thuộc trực tiếp giữa các phần
  nghiệp vụ sẽ làm mờ quyền sở hữu dữ liệu và khiến việc tách module sau này
  khó hơn.
