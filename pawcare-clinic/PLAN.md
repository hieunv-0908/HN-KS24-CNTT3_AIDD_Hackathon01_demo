# PLAN.md — Kế hoạch thực hiện (`pawcare-clinic`)

## Bước 0: Chuẩn bị môi trường & Commit nền tảng
- **Công việc**:
  - Khởi tạo Git tại `starter-kit/` với commit đầu tiên là mã nguồn starter-kit chưa sửa.
  - Kiểm tra `.env`, nạp `database/init.sql`, chạy Backend kiểm tra `/api/health`.
- **Cách kiểm**:
  - `git log --oneline` có commit `chore: initial starter-kit`.
  - `GET http://localhost:8080/api/health` trả `"today":"2026-12-20"`.

## Bước 1: Triển khai Mục 4.1 (Lọc theo tên, sửa lỗi 400 status, Huỷ đơn)
- **Công việc**:
  - Backend: cập nhật `StayRepository`, `StayService`, `StayController` để hỗ trợ lọc `petName` (trim, không phân biệt hoa/thường, kết hợp với `status`), trả `400` khi `status` không hợp lệ, thêm `POST /api/stays/{id}/cancel`.
  - Frontend: cập nhật `staysApi.js` và `App.jsx` thêm ô lọc tên và nút **Huỷ**.
- **Cách kiểm**:
  - `curl.exe -s -w "\nHTTP:%{http_code}" "http://localhost:8080/api/stays?status=UNKNOWN"` → HTTP `400`.
  - `curl.exe -s "http://localhost:8080/api/stays?petName=%20milo%20"` → HTTP `200` (tìm thấy Milo).
  - `curl.exe -s -w "\nHTTP:%{http_code}" -X POST "http://localhost:8080/api/stays/1/cancel"` → HTTP `200`; đối chiếu MySQL `SELECT id, status FROM stays WHERE id = 1;` vẫn còn dòng với `status = 'CANCELLED'`.
  - Huỷ lại đơn `id=1` (`CANCELLED`) hoặc `id=5` (`COMPLETED`) → HTTP `409`; `id=999` → HTTP `404`.
  - Kiểm tra trực tiếp ô lọc tên và nút **Huỷ** trên giao diện React.
  - Cập nhật `WORK_HISTORY.md` và commit.

## Bước 2: Triển khai Mục 4.2 (Đổi ngày nhận chuồng & Lịch sử)
- **Công việc**:
  - Backend: tạo `StayRescheduleHistory`, `StayRescheduleHistoryRepository`, DTO đổi lịch; cài đặt `rescheduleStay` & `getRescheduleHistory` trong `StayService` và `StayController`.
  - Frontend: cập nhật `staysApi.js` và `App.jsx` thêm nút **Đổi ngày** và chỗ xem **Lịch sử đổi lịch**.
- **Cách kiểm**:
  - Gọi `curl.exe -X POST http://localhost:8080/api/stays/{id}/reschedule` kiểm tra đủ 3 mức phí: báo trước ≥ 3 ngày (`0đ`), 1–2 ngày (`15%`), 0 ngày (`30%`).
  - Kiểm tra các ca lỗi: quá 2 lần (`409`), ngày mới đủ 4 đơn cùng loại (`409`, tách riêng `SMALL`/`LARGE`), đã qua ngày nhận chuồng (`409`), sai trạng thái (`409`), không tồn tại (`404`), ngày mới sai như `2026-02-31` hoặc trùng ngày cũ hoặc `< TODAY` (`400`).
  - Đối chiếu MySQL `SELECT * FROM stay_reschedule_history;` có đầy đủ bản ghi; thử đổi ngày trên giao diện React và bấm `F5` tải lại trang để xác nhận lịch sử vẫn còn.
  - Cập nhật `WORK_HISTORY.md` và commit.

## Bước 3: Triển khai Mục 4.3 (Hoàn tất đơn & Báo cáo theo ngày)
- **Công việc**:
  - Backend: tạo DTO hoàn tất & báo cáo ngày; cài đặt `POST /api/stays/{id}/complete` và `GET /api/reports/daily?date=YYYY-MM-DD`.
  - Frontend: cập nhật `staysApi.js` và `App.jsx` thêm nút **Hoàn tất** (nhập tùy chọn `loyaltyCode`) và khu vực **Báo cáo theo ngày**.
- **Cách kiểm**:
  - Gọi `curl.exe -X POST http://localhost:8080/api/stays/{id}/complete` kiểm tra: không mã (`discount = 0`, `finalAmount = totalPrice + totalFee`), có `PAW10` (≥ 2 đêm giảm 10%, tối đa `100.000`).
  - `PAW10` cho đơn 1 đêm hoặc mã khác `PAW10` → `400`; đơn chưa tới ngày nhận chuồng → `409`; đổi lịch hoặc huỷ sau `COMPLETED` → `409`.
  - Gọi `curl.exe "http://localhost:8080/api/reports/daily?date=2026-12-19"` kiểm tra công suất (`SMALL`/`LARGE`, còn trống trên 4) và 4 tổng tiền doanh thu; thiếu/sai ngày → `400`.
  - Kiểm tra thao tác hoàn tất và xem báo cáo trên giao diện React, chạy `npm run build` tại `frontend/`.
  - Cập nhật `WORK_HISTORY.md` và commit.

## Bước 4: Nghiệm thu, Phản biện & Bàn giao
- **Công việc**:
  - Nạp lại `database/init.sql` gốc, chạy lại toàn bộ các ca kiểm thử (thành công + lỗi) và ghi bằng chứng chạy thật vào `submission.md`.
  - Đọc `sample-agent.diff` và phân tích đúng 3 lỗi vào bảng mục 5 của `submission.md`.
  - Chạy `npm run build` tại `frontend/`, kiểm tra Console trình duyệt, kiểm tra `git diff --stat` và `git status`.
- **Cách kiểm**:
  - `npm run build` thành công không lỗi.
  - `git status` sạch, không có `.env`, `backend/build/`, `backend/.gradle/`, `frontend/node_modules/`.
  - Cập nhật `WORK_HISTORY.md` và commit cuối.
