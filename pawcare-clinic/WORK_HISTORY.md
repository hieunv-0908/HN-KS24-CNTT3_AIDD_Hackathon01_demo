# WORK_HISTORY.md — Lịch sử làm việc (`pawcare-clinic`)

Ghi chép tiến độ từng bước thực hiện, kết quả kiểm chứng và mã commit tương ứng.

---

## Mốc 0 — Khởi tạo Git với starter-kit gốc
- **Thời điểm**: 2026-12-17
- **Nội dung thực hiện**:
  - Khởi tạo Git repository tại thư mục gốc `starter-kit/`.
  - Kiểm tra `.gitignore` trong `pawcare-clinic/` bằng `git add -n .` để đảm bảo `.env`, `backend/.gradle/`, `frontend/node_modules/` không bị theo dõi.
  - Tạo commit đầu tiên giữ nguyên trạng thái `starter-kit` chưa chỉnh sửa.
- **Kết quả kiểm chứng**:
  - Commit `42226a0` (`chore: initial starter-kit`) đã tạo thành công với 34 tệp gốc.

## Mốc 1 — Hoàn thiện Quy ước, Đặc tả & Kế hoạch
- **Thời điểm**: 2026-12-17
- **Nội dung thực hiện**:
  - Viết đầy đủ Quy ước dự án và Đặc tả (kèm trường hợp biên và phạm vi không làm) vào `pawcare-clinic/AGENT.md`.
  - Viết Kế hoạch chia bước kèm cách kiểm chứng từng bước vào `pawcare-clinic/PLAN.md`.
  - Khởi tạo tệp lịch sử làm việc `pawcare-clinic/WORK_HISTORY.md`.
- **Kết quả kiểm chứng**:
  - Đã kiểm tra cấu trúc mã nguồn thực tế (`com.pawcare.*`, `application.properties`, `database/init.sql`, `staysApi.js`) để đồng bộ tên gọi và cấu hình.
  - Commit theo tiến độ ngay sau khi lưu tệp.

## Mốc 2 — Bước 0: Kiểm tra môi trường CSDL & Backend
- **Thời điểm**: 2026-12-17
- **Nội dung thực hiện**:
  - Cập nhật quy tắc triển khai tuần tự vào `pawcare-clinic/AGENT.md`.
  - Nạp `database/init.sql` vào MySQL 8 bằng `C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe` với biến môi trường `DB_PASSWORD`.
  - Biên dịch và khởi động Backend (`.\gradlew.bat bootRun`), kiểm tra `GET /api/health`.
- **Kết quả kiểm chứng**:
  - `init.sql` nạp thành công (exit code 0).
  - `GET http://localhost:8080/api/health` trả về `{"today":"2026-12-20","ok":true}`.

## Mốc 3 — Bước 1: Lọc theo tên & Huỷ đơn (Mục 4.1)
- **Thời điểm**: 2026-12-17
- **Nội dung thực hiện**:
  - Backend (`StayService.java`, `StayController.java`): hỗ trợ lọc `petName` (trim, không phân biệt hoa/thường, kết hợp với `status`), trả `400` khi `status` lọc không hợp lệ, thêm `POST /api/stays/{id}/cancel`.
  - Frontend (`staysApi.js`, `App.jsx`): thêm ô nhập tên thú cưng và nút **Huỷ** cho đơn `BOOKED`.
- **Kết quả kiểm chứng**:
  - `GET /api/stays?petName=%20milo%20` → `200`, tìm thấy `Milo`.
  - `GET /api/stays?status=BOOKED&petName=bo` → `200`, tìm thấy `Bong` (id 2).
  - `GET /api/stays?status=UNKNOWN` → `400` (`Invalid status filter: UNKNOWN`).
  - `POST /api/stays/1/cancel` → `200` (`status=CANCELLED`), dòng vẫn còn trong DB; huỷ lại `id=1` hoặc `id=5` (`COMPLETED`) → `409`; `id=999` → `404`.
  - `npm run build` tại `frontend/` thành công (`dist/index.html`).

## Mốc 4 — Bước 2: Đổi ngày nhận chuồng & Lịch sử (Mục 4.2)
- **Thời điểm**: 2026-12-17
- **Nội dung thực hiện**:
  - Backend: tạo `StayRescheduleHistory`, `StayRescheduleHistoryRepository`, `RescheduleStayRequest`, `RescheduleStayResponse`; cài đặt `rescheduleStay` & `getRescheduleHistory` trong `StayService` và `StayController`.
  - Frontend (`staysApi.js`, `App.jsx`): thêm nút **Đổi ngày**, form đổi ngày, và nút/bảng xem **Lịch sử đổi lịch** từng đơn.
- **Kết quả kiểm chứng**:
  - Báo trước ≥ 3 ngày (`id=1`, notice=5) → `fee=0`, `200`.
  - Báo trước 1–2 ngày (`id=2`, notice=2) → `fee=90000` (15%), `200`.
  - Báo trước 0 ngày (`id=3`, `LARGE`, notice=0) sang `2026-12-26` (đã có 4 đơn `SMALL`) → `fee=150000` (30%), `200` (kiểm chứng đếm sức chứa `SMALL`/`LARGE` riêng).
  - Hết chỗ `SMALL` ngày `2026-12-26` (`id=15`) → `409`; quá 2 lần (`id=10`) → `409`; quá ngày nhận chuồng (`id=13`) → `409`; trạng thái `CANCELLED` (`id=4`) → `409`; ngày sai `2026-02-31` (`id=11`) → `400`; `id=999` → `404`.
  - `GET /api/stays/2/reschedules` trả về lịch sử đã lưu trong MySQL (`200`).
  - `npm run build` tại `frontend/` thành công (845ms).

## Mốc 5 — Bước 3: Hoàn tất đơn & Báo cáo theo ngày (Mục 4.3)
- **Thời điểm**: 2026-12-17
- **Nội dung thực hiện**:
  - Backend: tạo `CompleteStayRequest`, `DailyReportResponse`, `ReportController`; cập nhật `StayRepository`, `StayService`, `StayController` cho `POST /api/stays/{id}/complete` và `GET /api/reports/daily?date=YYYY-MM-DD`.
  - Frontend (`staysApi.js`, `App.jsx`): thêm nút **Hoàn tất** (nhập tùy chọn `loyaltyCode`), cột Giảm giá & Thực thu, và khu vực **Báo cáo theo ngày**.
- **Kết quả kiểm chứng**:
  - Hoàn tất không mã (`id=16`, `totalPrice=400000`, `totalFee=60000`) → `discount=0`, `finalAmount=460000`, `200`.
  - Hoàn tất với `PAW10` (`id=3`, 2 đêm, `500000`) → `discount=50000`, `finalAmount=450000`, `200`.
  - Hoàn tất với `PAW10` chạm trần (`id=14`, 5 đêm, `1250000`) → `discount=100000`, `finalAmount=1150000`, `200`.
  - `PAW10` cho đơn 1 đêm (`id=13`) → `400`; mã sai `VIP99` (`id=12`) → `400`; chưa tới ngày nhận chuồng (`id=1`) → `409`; đổi lịch hoặc huỷ sau `COMPLETED` (`id=3`) → `409`.
  - Báo cáo `2026-12-19` → `SMALL booked=1/available=3`, `LARGE booked=1/available=3`, `completedCount=2`, `totalPrice=650000`, `totalFee=60000`, `discount=40000`, `finalAmount=670000` (`200`).
  - Thiếu ngày hoặc ngày sai `2026-02-31` → `400`.
  - `npm run build` tại `frontend/` thành công (998ms).

## Mốc 6 — Bước 4: Nghiệm thu, Phản biện & Bàn giao
- **Thời điểm**: 2026-12-17
- **Nội dung thực hiện**:
  - Phân tích 3 lỗi nghiệp vụ trong `sample-agent.diff` và ghi bảng phản biện vào mục 5 của `submission.md`.
  - Ghi đầy đủ tài liệu chuẩn bị, bằng chứng chạy thật mục 4.1–4.3, thống kê `git log --oneline`, `git diff --stat`, `npm run build` vào `submission.md`.
  - Kiểm tra `git status` sạch, xác nhận không theo dõi `.env`, `backend/build/`, `backend/.gradle/`, `frontend/node_modules/`.
- **Kết quả kiểm chứng**:
  - `sample-agent.diff` và `database/init.sql` giữ nguyên không chỉnh sửa.
  - `git status` sạch sau commit bàn giao.

## Mốc 7 — Tách đặc tả nghiệp vụ sang SPEC.md
- **Thời điểm**: 2026-12-17
- **Nội dung thực hiện**:
  - Tách phần đặc tả nghiệp vụ, trường hợp biên và phạm vi không làm từ `AGENT.md` sang tệp riêng `pawcare-clinic/SPEC.md`.
  - Giữ `pawcare-clinic/AGENT.md` tập trung vào quy ước kỹ thuật & quy trình làm việc (có liên kết tới `SPEC.md`, `PLAN.md`, `WORK_HISTORY.md`).
  - Cập nhật đường dẫn tài liệu trong mục 1 của `submission.md`.
- **Kết quả kiểm chứng**:
  - Đủ 3 tệp độc lập theo yêu cầu mục 4.5: `AGENT.md` (quy ước), `SPEC.md` (đặc tả), `PLAN.md` (kế hoạch).
  - Commit tiến độ và `git status` sạch.

## Mốc 8 — Rà soát tài liệu theo tiêu chí chấm điểm
- **Thời điểm**: 2026-12-17
- **Nội dung thực hiện**:
  - Bổ sung mục **Stack & Lệnh chuẩn** (`Java 17`, `Spring Boot 3`, `MySQL 8`, `React + Vite`, `.\gradlew.bat bootRun`, `npm run build`) và giới hạn bảo toàn `GET /api/stays`, `POST /api/stays` vào `AGENT.md`.
  - Bổ sung ví dụ JSON response cho `GET /api/reports/daily` và làm rõ phạm vi không làm trong `SPEC.md`.
  - Bổ sung lệnh `curl.exe` và câu truy vấn MySQL kiểm chứng cụ thể vào `PLAN.md`.
  - Cập nhật `git status`, `git log --oneline`, `git diff --stat` thực tế vào mục 6 của `submission.md`.
- **Kết quả kiểm chứng**:
  - Đáp ứng đầy đủ các tiêu chí của mục 1–4 trong bảng kiểm rà soát, `git status` sạch.

## Mốc 9 — Unit Test JUnit 5 & Script API Test tự động (`curl.exe -i`)
- **Thời điểm**: 2026-12-17
- **Nội dung thực hiện**:
  - Nạp lại `database/init.sql` (UTF-8), khởi động Backend (`8080`) và Frontend (`5173`), xác minh `/api/health` trả `{"ok":true,"today":"2026-12-20"}`.
  - Viết bộ Unit Test JUnit 5 thuần `backend/src/test/java/com/pawcare/service/StayServiceTest.java` (10 test cases phủ đủ 4 nhóm biên: `daysNotice`/phí đổi, ngày hợp lệ, `PAW10`/`finalAmount`, chuyển trạng thái).
  - Tạo và chạy `pawcare-clinic/scripts/api-test.ps1` dùng `curl.exe -i -sS` ghi log nguyên văn vào `api-test-output.log` (bỏ qua bởi `.gitignore`).
  - Dán nguyên văn log đầu vào + HTTP response vào mục 2, 3, 4 của `submission.md`.
- **Kết quả kiểm chứng**:
  - `.\gradlew.bat test`: 10/10 PASSED (`BUILD SUCCESSFUL`).
  - `scripts/api-test.ps1`: toàn bộ ca thành công và ca lỗi `400`, `404`, `409` của mục 4.1–4.3 chạy đúng.
