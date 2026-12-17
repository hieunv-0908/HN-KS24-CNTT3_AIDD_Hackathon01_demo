# AGENT.md — Quy ước dự án (`pawcare-clinic`)

Tài liệu này quy định các quy ước kỹ thuật và quy trình làm việc bắt buộc cho coding agent khi phát triển dự án `pawcare-clinic`.
- Đặc tả nghiệp vụ, trường hợp biên và phạm vi không làm: xem [SPEC.md](./SPEC.md).
- Kế hoạch thực hiện từng bước và cách kiểm chứng: xem [PLAN.md](./PLAN.md).
- Lịch sử làm việc theo từng mốc tiến độ: xem [WORK_HISTORY.md](./WORK_HISTORY.md).

---

## 1. Stack & Lệnh chuẩn
- **Stack**: Backend Java 17 + Spring Boot 3 + MySQL 8 (cổng `8080`); Frontend React + Vite (cổng `5173`).
- **Chạy Backend**: dùng Gradle Wrapper có sẵn trong `backend/` bằng lệnh `.\gradlew.bat bootRun` (Windows) hoặc `./gradlew bootRun` (macOS); **không** dùng Gradle cài ngoài.
- **Chạy & build Frontend**: cài thư viện bằng `npm install`, chạy dev bằng `npm run dev`, kiểm tra build production bằng `npm run build` trong `frontend/`.
- **Nạp lại CSDL mẫu**: dừng Backend trước khi chạy `database/init.sql`, chạy xong mới bật lại Backend.

## 2. Quy ước đặt tên & ngôn ngữ mã nguồn
- Mọi tệp, lớp, hàm, biến, bảng, cột và đường dẫn API mới phải đặt bằng tiếng Anh có nghĩa (VD: `StayRescheduleHistory`, `stay_reschedule_history`, `rescheduleStay`, `completeStay`, `DailyReportResponse`).

## 2. Kiến trúc phân lớp Backend (`backend/src/main/java/com/pawcare/`)
- `controller/`: chỉ tiếp nhận HTTP request, gọi `service` và trả về response; không viết logic nghiệp vụ hay truy vấn DB trực tiếp.
- `service/`: chứa toàn bộ logic kiểm tra điều kiện, tính phí/giảm giá, ném `ApiException(HttpStatus, message)`; dùng `@Transactional` cho các thao tác ghi nhiều bảng (như đổi lịch).
- `repository/`: sử dụng Spring Data JPA (`JpaRepository`), không ghép chuỗi SQL thủ công.
- `model/` & `dto/`: tách biệt Entity ánh xạ MySQL và DTO request/response.

## 3. Ngày hệ thống & định dạng ngày
- Mọi phép tính và so sánh theo ngày hiện tại phải đọc từ cấu hình `pawcare.today` (`PAWCARE_TODAY` trong `.env`, mặc định `2026-12-20`). **Không** dùng `LocalDate.now()` hoặc `CURDATE()`.
- Ngày truyền qua API theo chuẩn `YYYY-MM-DD`, parse nghiêm ngặt bằng `DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT)` để chặn ngày không có thật (VD: `2026-02-31`).

## 4. Tiền tệ & làm tròn
- Đơn vị tiền là VND (số nguyên `int` / `INT`). Giá chuồng: `SMALL = 200000`, `LARGE = 250000`.
- Làm tròn đến đồng bằng `Math.round(...)`.

## 5. Chuẩn mã lỗi HTTP
- Mọi lỗi trả JSON `{ "error": "..." }` thông qua `ApiException` và `GlobalExceptionHandler`:
  - `400 Bad Request`: dữ liệu đầu vào sai/thiếu, ngày không hợp lệ, `status` lọc không hợp lệ, `loyaltyCode` sai hoặc không đủ điều kiện.
  - `404 Not Found`: không tìm thấy đơn theo `id`.
  - `409 Conflict`: vi phạm trạng thái (`CANCELLED`/`COMPLETED`), quá 2 lần đổi lịch, đã qua ngày nhận chuồng, hết sức chứa (`>= 4`), chưa tới ngày nhận chuồng khi hoàn tất.

## 6. CSDL & Frontend
- Bảng mới tạo qua JPA Entity (`spring.jpa.hibernate.ddl-auto=update`); không sửa bảng/dữ liệu mẫu trong `database/init.sql` để đảm bảo Backend chạy được ngay với `init.sql` gốc.
- Mọi lời gọi API Frontend tập trung trong `frontend/src/api/staysApi.js`, xử lý lỗi qua `parseResponse`, hiển thị lỗi lên UI, không để lỗi đỏ trên Console, `npm run build` không lỗi.

## 7. Git & an toàn kho mã
- Giữ nguyên `PAWCARE_TODAY=2026-12-20` trong `.env`.
- Không phá hỏng các API và tính năng đã có sẵn (`GET /api/health`, `GET /api/stays`, `POST /api/stays`).
- Không sửa `sample-agent.diff` và `database/init.sql`.
- Không commit `.env`, `backend/build/`, `backend/.gradle/`, `frontend/node_modules/`.
- Commit theo tiến độ sau mỗi bước hoàn thành; giữ `git status` sạch.

## 8. Quy trình triển khai tuần tự
- Triển khai `PLAN.md` tuần tự từng bước: chỉ chuyển sang bước tiếp theo khi bước hiện tại đã chạy kiểm chứng thành công.
- Nếu một bước không thành công hoặc gặp vấn đề môi trường/nghiệp vụ cần hỗ trợ, dừng lại và báo cáo ngay cho người dùng trước khi tiếp tục.
- Sau mỗi bước hoàn thành, cập nhật `WORK_HISTORY.md` và commit theo tiến độ.
