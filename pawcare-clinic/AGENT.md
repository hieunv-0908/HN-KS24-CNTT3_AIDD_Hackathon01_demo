# AGENT.md — Quy ước dự án & Đặc tả kỹ thuật (`pawcare-clinic`)

## 1. Quy ước dự án (Conventions)

1. **Đặt tên & ngôn ngữ mã nguồn**
   - Mọi tệp, lớp, hàm, biến, bảng, cột và đường dẫn API mới đặt bằng tiếng Anh có nghĩa (VD: `StayRescheduleHistory`, `stay_reschedule_history`, `rescheduleStay`, `completeStay`, `DailyReportResponse`).
2. **Kiến trúc phân lớp Backend (`backend/src/main/java/com/pawcare/`)**
   - `controller/`: chỉ tiếp nhận HTTP request, gọi `service` và trả về response; không viết logic nghiệp vụ hay truy vấn DB trực tiếp.
   - `service/`: chứa toàn bộ logic kiểm tra quy tắc, tính phí/giảm giá, ném `ApiException(HttpStatus, message)`; dùng `@Transactional` cho các thao tác ghi nhiều bảng (như đổi lịch).
   - `repository/`: sử dụng Spring Data JPA (`JpaRepository` / `@Query`), không ghép chuỗi SQL thủ công.
   - `model/` & `dto/`: tách biệt Entity ánh xạ MySQL và DTO request/response.
3. **Ngày hệ thống & định dạng ngày**
   - Mọi phép tính/so sánh theo ngày hiện tại phải đọc từ cấu hình `pawcare.today` (`PAWCARE_TODAY` trong `.env`, mặc định `2026-12-20`). **Không** dùng `LocalDate.now()` hoặc `CURDATE()`.
   - Ngày truyền qua API theo chuẩn `YYYY-MM-DD`, parse nghiêm ngặt bằng `DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT)` để chặn ngày không có thật (VD: `2026-02-31`).
4. **Tiền tệ & làm tròn**
   - Đơn vị tiền là VND (số nguyên `int` / `INT`). Giá chuồng: `SMALL = 200000`, `LARGE = 250000`.
   - Làm tròn đến đồng bằng `Math.round(...)`.
5. **Chuẩn mã lỗi HTTP**
   - Mọi lỗi trả JSON `{ "error": "..." }` thông qua `ApiException` và `GlobalExceptionHandler`:
     - `400 Bad Request`: dữ liệu đầu vào sai/thiếu, ngày không hợp lệ, `status` lọc không hợp lệ, `loyaltyCode` sai hoặc không đủ điều kiện.
     - `404 Not Found`: không tìm thấy đơn theo `id`.
     - `409 Conflict`: vi phạm trạng thái (`CANCELLED`/`COMPLETED`), quá 2 lần đổi lịch, đã qua ngày nhận chuồng, hết sức chứa (`>= 4`), chưa tới ngày nhận chuồng khi hoàn tất.
6. **CSDL & Frontend**
   - Bảng mới tạo qua JPA Entity (`spring.jpa.hibernate.ddl-auto=update`); không sửa bảng/dữ liệu mẫu trong `database/init.sql` để đảm bảo Backend chạy được ngay với `init.sql` gốc.
   - Mọi lời gọi API Frontend tập trung trong `frontend/src/api/staysApi.js`, xử lý lỗi qua `parseResponse`, hiển thị lỗi lên UI, không để lỗi đỏ trên Console, `npm run build` không lỗi.
7. **Git & an toàn kho mã**
   - Không commit `.env`, `backend/build/`, `backend/.gradle/`, `frontend/node_modules/`.
   - Commit theo tiến độ sau mỗi bước hoàn thành; giữ `git status` sạch.
8. **Quy trình triển khai tuần tự**
   - Triển khai `PLAN.md` tuần tự từng bước: chỉ chuyển sang bước tiếp theo khi bước hiện tại đã chạy kiểm chứng thành công.
   - Nếu một bước không thành công hoặc gặp vấn đề môi trường/nghiệp vụ cần hỗ trợ, dừng lại và báo cáo ngay cho người dùng trước khi tiếp tục.
   - Sau mỗi bước hoàn thành, cập nhật `WORK_HISTORY.md` và commit theo tiến độ.

---

## 2. Đặc tả nghiệp vụ & kỹ thuật (Specification)

### 2.1. Bảng CSDL bổ sung
Tạo bảng `stay_reschedule_history` (Entity `StayRescheduleHistory`):
- `id`: `BIGINT AUTO_INCREMENT PRIMARY KEY`
- `stay_id`: `BIGINT NOT NULL` (khóa ngoại tới `stays.id`)
- `old_check_in_date`: `DATE NOT NULL`
- `new_check_in_date`: `DATE NOT NULL`
- `notice_days`: `INT NOT NULL`
- `fee`: `INT NOT NULL`
- `rescheduled_date`: `DATE NOT NULL` (lưu giá trị `TODAY`)

### 2.2. Mục 4.1 — Lọc theo tên & Huỷ đơn
- **`GET /api/stays?status={status}&petName={petName}`**
  - Lọc theo `status` (nếu có) kết hợp `petName` (nếu có), sắp xếp `id` tăng dần.
  - *Trường hợp biên*:
    - `petName` có khoảng trắng hai đầu (VD `" milo "`) → `trim()` trước khi tìm gần đúng, không phân biệt hoa/thường.
    - `petName` chỉ có khoảng trắng (`"   "`) → coi như không lọc tên.
    - `status` khác rỗng và không thuộc `BOOKED | CANCELLED | COMPLETED` (VD `UNKNOWN`) → trả `400`.
    - Không có đơn khớp → trả `200` với `stays: []`.
- **`POST /api/stays/{id}/cancel`**
  - Chỉ huỷ đơn `BOOKED`, đổi `status = CANCELLED` (không xoá dòng trong MySQL), trả `200` kèm `{ "stay": ... }`.
  - *Trường hợp biên*: `id` không tồn tại → `404`; đơn đang `CANCELLED` hoặc `COMPLETED` → `409`.
- **Giao diện**: thêm ô nhập tên thú cưng cạnh bộ lọc trạng thái và nút **Huỷ** trên từng dòng đơn `BOOKED`.

### 2.3. Mục 4.2 — Đổi ngày nhận chuồng & Lịch sử
- **`POST /api/stays/{id}/reschedule`** với body `{ "newDate": "YYYY-MM-DD" }`
- **`GET /api/stays/{id}/reschedules`** (lấy danh sách lịch sử đổi lịch theo đơn)
  - *Thứ tự kiểm tra & trường hợp biên*:
    1. Không tìm thấy `id` → `404`.
    2. `newDate` thiếu, rỗng, sai định dạng `YYYY-MM-DD`, ngày không có thật (`2026-02-31`), trùng `checkInDate` hiện tại, hoặc `< TODAY` → `400`.
    3. `status != BOOKED` (`CANCELLED`/`COMPLETED`) → `409`.
    4. `noticeDays = ChronoUnit.DAYS.between(TODAY, oldCheckInDate) < 0` (đã qua ngày nhận chuồng) → `409`.
    5. `rescheduleCount >= 2` → `409`.
    6. Số đơn `BOOKED` tại `newDate` có cùng `kennelType` (`SMALL` và `LARGE` đếm riêng) `>= 4` → `409`.
  - *Tính phí*:
    - `noticeDays >= 3` → `fee = 0`.
    - `noticeDays == 1 || noticeDays == 2` → `fee = Math.round(totalPrice * 0.15)`.
    - `noticeDays == 0` → `fee = Math.round(totalPrice * 0.30)`.
  - *Cập nhật & phản hồi*: cập nhật `checkInDate = newDate`, `rescheduleCount += 1`, `totalFee += fee`; lưu 1 dòng vào `stay_reschedule_history`; trả `200` gồm `{ "stay": ..., "fee": ..., "history": [...] }`.
- **Giao diện**: nút **Đổi ngày** và chỗ xem **Lịch sử đổi lịch** của từng đơn (tải lại trang vẫn còn).

### 2.4. Mục 4.3 — Hoàn tất đơn & Báo cáo theo ngày
- **`POST /api/stays/{id}/complete`** với body `{ "loyaltyCode": "..." }` (tùy chọn)
  - *Thứ tự kiểm tra & trường hợp biên*:
    1. Không tìm thấy `id` → `404`.
    2. `status != BOOKED` (`CANCELLED`/`COMPLETED`) → `409`.
    3. `checkInDate.isAfter(TODAY)` (chưa tới ngày nhận chuồng) → `409`.
    4. `loyaltyCode`: nếu `null` hoặc rỗng sau `trim()` → `discount = 0`. Nếu có giá trị:
       - Khác `"PAW10"` → `400`.
       - Bằng `"PAW10"` nhưng `nights < 2` → `400`.
       - Bằng `"PAW10"` và `nights >= 2` → `discount = Math.min(100000, Math.round(totalPrice * 0.10))`.
  - *Cập nhật & phản hồi*: `finalAmount = totalPrice + totalFee - discount`, `status = COMPLETED`, `completedDate = TODAY`; trả `200` kèm `{ "stay": ... }`. Sau khi `COMPLETED`, đổi lịch hoặc huỷ đơn đó đều trả `409`.
- **`GET /api/reports/daily?date=YYYY-MM-DD`**
  - *Trường hợp biên*: thiếu `date`, rỗng, hoặc ngày sai định dạng/không tồn tại → `400`. Ngày hợp lệ nhưng không có đơn nào → trả `200` với các số đếm/tổng bằng `0` và chỗ trống `4`.
  - *Nội dung trả về*:
    - `capacity`: theo `SMALL` và `LARGE` (đếm đơn `BOOKED` có `checkInDate == date`, kèm `available = 4 - booked`).
    - `revenue`: từ các đơn `COMPLETED` có `completedDate == date`, gồm `completedCount`, `totalPrice`, `totalFee`, `discount`, `finalAmount`.
- **Giao diện**: nút **Hoàn tất** (nhập tùy chọn `loyaltyCode`) và khu vực **Báo cáo theo ngày**.

### 2.5. Phạm vi không làm (Out of Scope)
- Không làm đăng nhập, phân quyền người dùng.
- Không sửa `PAWCARE_TODAY` hoặc sửa hành vi `POST /api/stays` và `GET /api/health` đã có sẵn.
- Không sửa `sample-agent.diff` và không sửa cấu trúc/dữ liệu mẫu gốc trong `database/init.sql`.
- Không làm xoá cứng (hard delete) đơn, không hoàn tác `CANCELLED`/`COMPLETED`, không thêm mã ưu đãi ngoài `PAW10`.
- Không xuất tệp báo cáo (CSV/PDF/Excel) hay vẽ biểu đồ nâng cao.
