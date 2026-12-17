# SPEC.md — Đặc tả nghiệp vụ & kỹ thuật (`pawcare-clinic`)

## 1. Bối cảnh & Quy ước nền hệ thống
- Ngày hiện tại của hệ thống: `TODAY = 2026-12-20` (đọc từ `PAWCARE_TODAY` trong `.env`, không sửa giá trị này).
- Giá chuồng: `SMALL = 200.000 VND/đêm`, `LARGE = 250.000 VND/đêm`.
- Sức chứa tối đa mỗi ngày theo từng loại chuồng: `4` đơn `BOOKED` (`SMALL` và `LARGE` đếm riêng).
- Định dạng phản hồi lỗi: `{ "error": "..." }` với mã `400` (dữ liệu sai), `404` (không tìm thấy), `409` (vi phạm trạng thái hoặc quy tắc nghiệp vụ).

---

## 2. Thiết kế CSDL bổ sung
Bảng `stays` đã có đủ các cột: `reschedule_count`, `total_fee`, `discount`, `final_amount`, `completed_date`.

Tạo thêm bảng `stay_reschedule_history` (Entity `StayRescheduleHistory`):
- `id`: `BIGINT AUTO_INCREMENT PRIMARY KEY`
- `stay_id`: `BIGINT NOT NULL` (liên kết tới `stays.id`)
- `old_check_in_date`: `DATE NOT NULL`
- `new_check_in_date`: `DATE NOT NULL`
- `notice_days`: `INT NOT NULL`
- `fee`: `INT NOT NULL`
- `rescheduled_date`: `DATE NOT NULL` (lưu giá trị `TODAY`)

---

## 3. Đặc tả chức năng & Trường hợp biên

### 3.1. Mục 4.1 — Lọc theo tên và huỷ đơn
- **`GET /api/stays?status={status}&petName={petName}`**
  - Trả về danh sách đơn sắp xếp tăng dần theo `id`, hỗ trợ lọc theo `status` kết hợp `petName`.
  - *Trường hợp biên*:
    - `petName` có khoảng trắng thừa hai đầu (VD: `" milo "`) → `trim()` trước khi tìm gần đúng (`contains`), không phân biệt chữ hoa/thường.
    - `petName` chỉ gồm khoảng trắng (`"   "`) → bỏ qua bộ lọc tên.
    - `status` khác rỗng và không thuộc `BOOKED | CANCELLED | COMPLETED` (VD: `UNKNOWN`) → trả `400`.
    - Không có đơn khớp → trả `200` với `stays: []`.
- **`POST /api/stays/{id}/cancel`**
  - Chỉ huỷ được đơn có `status = BOOKED`. Không xoá dòng trong MySQL, chỉ cập nhật `status = CANCELLED`, trả về `200` kèm `{ "stay": ... }`.
  - *Trường hợp biên*:
    - `id` không tồn tại → trả `404`.
    - Đơn đang `CANCELLED` hoặc `COMPLETED` → trả `409`.
- **Giao diện React**:
  - Thêm ô nhập tên thú cưng cạnh ô lọc trạng thái.
  - Thêm nút **Huỷ** cho từng đơn `BOOKED`.

### 3.2. Mục 4.2 — Đổi ngày nhận chuồng có tính phí và lưu lịch sử
- **`POST /api/stays/{id}/reschedule`** với body `{ "newDate": "YYYY-MM-DD" }`
- **`GET /api/stays/{id}/reschedules`** trả về `{ "history": [...] }` theo `id` tăng dần.
  - *Thứ tự kiểm tra & trường hợp biên*:
    1. Không tìm thấy `id` → `404`.
    2. `newDate` thiếu, rỗng, sai định dạng `YYYY-MM-DD`, ngày không tồn tại trên lịch (`2026-02-31`), trùng `checkInDate` hiện tại, hoặc trước `TODAY` → `400`.
    3. `status != BOOKED` (`CANCELLED` hoặc `COMPLETED`) → `409`.
    4. `noticeDays = ChronoUnit.DAYS.between(TODAY, oldCheckInDate) < 0` (đã qua ngày nhận chuồng) → `409`.
    5. `rescheduleCount >= 2` (đã đổi tối đa 2 lần) → `409`.
    6. Số đơn `BOOKED` tại `newDate` có cùng `kennelType` (`SMALL` và `LARGE` đếm riêng) `>= 4` → `409`.
  - *Quy tắc tính phí*:
    - `noticeDays >= 3`: `fee = 0`.
    - `noticeDays == 1 || noticeDays == 2`: `fee = Math.round(totalPrice * 0.15)`.
    - `noticeDays == 0` (đổi đúng ngày nhận chuồng): `fee = Math.round(totalPrice * 0.30)`.
  - *Cập nhật & phản hồi*:
    - Cập nhật `checkInDate = newDate`, `rescheduleCount += 1`, `totalFee += fee`.
    - Lưu bản ghi vào `stay_reschedule_history` (`oldCheckInDate`, `newCheckInDate`, `noticeDays`, `fee`, `rescheduledDate = TODAY`).
    - Trả `200` gồm `{ "stay": ..., "fee": ..., "history": [...] }`.
- **Giao diện React**:
  - Thêm nút **Đổi ngày** cho đơn `BOOKED` và khu vực xem **Lịch sử đổi lịch** từng đơn (tải lại trang vẫn còn dữ liệu từ MySQL).

### 3.3. Mục 4.3 — Hoàn tất đơn (có mã ưu đãi) và báo cáo theo ngày
- **`POST /api/stays/{id}/complete`** với body `{ "loyaltyCode": "..." }` (tùy chọn)
  - *Thứ tự kiểm tra & trường hợp biên*:
    1. Không tìm thấy `id` → `404`.
    2. `status != BOOKED` (`CANCELLED` hoặc `COMPLETED`) → `409`.
    3. `checkInDate.isAfter(TODAY)` (chưa tới ngày nhận chuồng) → `409`.
    4. `loyaltyCode`:
       - Không nhập / rỗng sau `trim()` → `discount = 0`.
       - Khác `"PAW10"` → `400`.
       - Bằng `"PAW10"` nhưng `nights < 2` → `400`.
       - Bằng `"PAW10"` và `nights >= 2` → `discount = Math.min(100000, Math.round(totalPrice * 0.10))`.
  - *Cập nhật & phản hồi*:
    - `finalAmount = totalPrice + totalFee - discount`, lưu `discount`, `finalAmount`, đổi `status = COMPLETED`, `completedDate = TODAY`.
    - Trả `200` gồm `{ "stay": ... }`.
    - Sau khi `COMPLETED`, mọi yêu cầu đổi lịch hoặc huỷ đơn đó đều trả `409`.
- **`GET /api/reports/daily?date=YYYY-MM-DD`**
  - *Trường hợp biên*:
    - Thiếu `date`, rỗng, sai định dạng `YYYY-MM-DD`, hoặc ngày không có thật (`2026-02-31`) → `400`.
    - Ngày hợp lệ nhưng không có đơn nào → trả `200` với các số đếm/tổng bằng `0` và số chỗ còn trống bằng `4`.
  - *Nội dung trả về* (`200 OK`):
    ```json
    {
      "date": "2026-12-19",
      "capacity": {
        "small": { "booked": 1, "available": 3, "total": 4 },
        "large": { "booked": 1, "available": 3, "total": 4 }
      },
      "revenue": {
        "completedCount": 2,
        "totalPrice": 650000,
        "totalFee": 60000,
        "discount": 40000,
        "finalAmount": 670000
      }
    }
    ```
    - `capacity`: công suất ngày `date` tách riêng `SMALL` và `LARGE` (số đơn `BOOKED` có `checkInDate == date` và số chỗ còn trống `4 - booked`).
    - `revenue`: tổng hợp các đơn `COMPLETED` có `completedDate == date`, gồm `completedCount`, `totalPrice`, `totalFee`, `discount`, `finalAmount`.
- **Giao diện React**:
  - Thêm nút **Hoàn tất** cho đơn `BOOKED` (cho phép nhập tùy chọn `loyaltyCode`) và khu vực **Báo cáo theo ngày**.

---

## 4. Phạm vi không làm (Out of Scope)
- Không xây dựng đăng nhập, xác thực hay phân quyền người dùng.
- Không thay đổi `PAWCARE_TODAY` (`2026-12-20`), không thay đổi hành vi `GET /api/health` và `POST /api/stays` đã có sẵn.
- Không sửa tệp `sample-agent.diff` và không chỉnh sửa cấu trúc/dữ liệu mẫu gốc trong `database/init.sql`.
- Không hỗ trợ xoá cứng (hard delete) đơn, không hoàn tác trạng thái `CANCELLED` hoặc `COMPLETED`, không hỗ trợ mã giảm giá ngoài `PAW10`.
- Không làm thêm chức năng ngoài mục 4.1–4.3, không chỉnh giao diện ngoài phần cần thiết, không xuất tệp báo cáo (CSV/PDF/Excel) hoặc vẽ biểu đồ nâng cao.
