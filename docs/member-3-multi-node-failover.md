# Kịch bản kiểm chứng Multi-node Failover (TC.3)

Kịch bản này kiểm tra ba client trên frontend qua Nginx, chat liên node qua
Redis Pub/Sub, rồi dừng `collab-app-1` và xác nhận client kết nối lại với node
còn sống. Chạy trong môi trường local/demo; không dùng trên môi trường dùng
chung hoặc production.

## Chuẩn bị

1. Nếu đang chạy backend local trực tiếp trên cổng 8080, dừng tiến trình đó để
   cổng có thể được Nginx Docker sử dụng.
2. Tại thư mục gốc repo, chạy:

   ```powershell
   docker compose up -d --build
   docker compose ps
   ```

3. Chờ `mysql`, `redis`, `rabbitmq`, `app-1`, `app-2`, `nginx` và `frontend`
   sẵn sàng. Kiểm tra entry point:

   ```powershell
   Invoke-RestMethod http://localhost:8080/api/health
   ```

4. Mở `http://localhost:5173` trong ba browser riêng tư hoặc ba profile trình
   duyệt. Đăng nhập lần lượt `tv1@demo.com`, `tv2@demo.com`, `tv3@demo.com`
   (mật khẩu local demo: `demo`) và mở cùng một server/kênh.

## Thực hiện và tiêu chí đạt

1. Gửi một tin có mã nhận diện duy nhất từ mỗi browser. Cả ba browser phải thấy
   các tin theo thời gian thực. Điều này kiểm tra WebSocket sau Nginx và
   broadcast qua Redis khi client kết nối tới hai app node khác nhau.
2. Ở PowerShell thứ tư, dừng đúng app node:

   ```powershell
   docker stop collab-app-1
   ```

3. Đợi Nginx loại node lỗi khỏi upstream (tối đa khoảng 10 giây), sau đó kiểm
   tra endpoint nhiều lần:

   ```powershell
   Invoke-RestMethod http://localhost:8080/api/health
   ```

   Endpoint phải trả trạng thái `UP`; nếu lần đầu nhận lỗi upstream, đợi vài
   giây rồi thử lại trong cửa sổ kiểm tra này.
4. Client đang kết nối qua `app-1` có thể hiện trạng thái reconnecting trong
   lúc WebSocket được thiết lập lại. Sau khi hiện connected, gửi thêm một tin
   từ mỗi browser; cả ba phải tiếp tục nhận tin. Tải lại trang nếu cần; lịch sử
   đã lưu trong MySQL phải còn nguyên.
5. Khôi phục node để kết thúc bài demo:

   ```powershell
   docker start collab-app-1
   docker compose ps
   ```

## Bằng chứng nên ghi lại

- Ảnh ba browser cùng nhận các tin có mã nhận diện.
- Thời điểm chạy `docker stop collab-app-1`, trạng thái reconnecting/connected
  và tin nhắn gửi thành công sau failover.
- Kết quả `/api/health` trước và sau khi dừng node.

WebSocket đang mở trên node bị dừng sẽ phải reconnect; kịch bản xác nhận phục
hồi kết nối và tiếp tục chat, không tuyên bố giữ nguyên session TCP/WebSocket
đang hoạt động.
