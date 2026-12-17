# PHIẾU NỘP BÀI – HACKATHON 01

- **Mã đề:** 01
- **Họ và tên:** (Điền họ và tên)
- **Lớp:** (Điền tên lớp)
- **Link repository GitHub:** (Điền link repository)
- **Hệ điều hành:** Windows
- **Phiên bản Java, Node.js:** Java 17 (runtime `17.0.18` / JDK `21.0.11`), Node.js `v22.18.0`

---

## 1. Tài liệu chuẩn bị trước khi giao việc cho agent (mục 4.5)

Ghi đường dẫn các tệp quy ước dự án, đặc tả và kế hoạch trong repository (giảng viên chấm trực tiếp trên các tệp này):

```text
- Quy ước dự án cho agent: pawcare-clinic/AGENT.md
- Tài liệu đặc tả (nghiệp vụ, trường hợp biên, phạm vi không làm): pawcare-clinic/SPEC.md
- Kế hoạch triển khai theo từng bước có cách kiểm chứng: pawcare-clinic/PLAN.md
- Lịch sử làm việc theo từng mốc tiến độ: pawcare-clinic/WORK_HISTORY.md
```

---

## 2. Bằng chứng chạy thật – mục 4.1 (Lọc theo tên, huỷ đơn)

Ghi đầu vào và kết quả chạy thật: ca thành công và ca lỗi (VD: lọc `" milo "`, trạng thái `UNKNOWN`, huỷ đơn đã huỷ, huỷ đơn không tồn tại).

```shell
# Nạp lại database/init.sql rồi chạy Backend (PAWCARE_TODAY=2026-12-20)
curl.exe -s "http://localhost:8080/api/stays?petName=%20milo%20"
curl.exe -s "http://localhost:8080/api/stays?status=BOOKED&petName=bo"
curl.exe -s -w "\nHTTP:%{http_code}" "http://localhost:8080/api/stays?status=UNKNOWN"
curl.exe -s -w "\nHTTP:%{http_code}" -X POST "http://localhost:8080/api/stays/1/cancel"
curl.exe -s -w "\nHTTP:%{http_code}" -X POST "http://localhost:8080/api/stays/1/cancel"
curl.exe -s -w "\nHTTP:%{http_code}" -X POST "http://localhost:8080/api/stays/5/cancel"
curl.exe -s -w "\nHTTP:%{http_code}" -X POST "http://localhost:8080/api/stays/999/cancel"
```

```text
=== 1. Filter petName=' milo ' ===
{"stays":[{"id":1,"petName":"Milo","ownerName":"Nguyen Minh Anh","kennelType":"SMALL","checkInDate":"2026-12-25","nights":2,"totalPrice":400000,"status":"BOOKED","rescheduleCount":0,"totalFee":0,"discount":0,"finalAmount":0,"completedDate":null}]}

=== 2. Filter status=BOOKED&petName=bo ===
{"stays":[{"id":2,"petName":"Bong","ownerName":"Tran Quoc Bao","kennelType":"SMALL","checkInDate":"2026-12-22","nights":3,"totalPrice":600000,"status":"BOOKED","rescheduleCount":0,"totalFee":0,"discount":0,"finalAmount":0,"completedDate":null}]}

=== 3. Filter status=UNKNOWN (expect 400) ===
{"error":"Invalid status filter: UNKNOWN"}
HTTP:400

=== 4. Cancel BOOKED id=1 (expect 200) ===
{"stay":{"id":1,"petName":"Milo","ownerName":"Nguyen Minh Anh","kennelType":"SMALL","checkInDate":"2026-12-25","nights":2,"totalPrice":400000,"status":"CANCELLED","rescheduleCount":0,"totalFee":0,"discount":0,"finalAmount":0,"completedDate":null}}
HTTP:200

=== 5. Cancel CANCELLED id=1 (expect 409) ===
{"error":"Only BOOKED stays can be cancelled"}
HTTP:409

=== 6. Cancel COMPLETED id=5 (expect 409) ===
{"error":"Only BOOKED stays can be cancelled"}
HTTP:409

=== 7. Cancel not found id=999 (expect 404) ===
{"error":"Stay not found: 999"}
HTTP:404
```

---

## 3. Bằng chứng chạy thật – mục 4.2 (Đổi lịch và lịch sử)

Ghi các ca: phí 0, phí 15%, phí 30%, đổi quá 2 lần, ngày mới đủ chỗ, ngày mới sai, đơn đã qua ngày nhận chuồng, xem lịch sử.

```shell
# Nạp lại database/init.sql rồi chạy Backend (PAWCARE_TODAY=2026-12-20)
curl.exe -s -w "\nHTTP:%{http_code}" -X POST "http://localhost:8080/api/stays/1/reschedule" -H "Content-Type: application/json" -d '{\"newDate\":\"2026-12-27\"}'
curl.exe -s -w "\nHTTP:%{http_code}" -X POST "http://localhost:8080/api/stays/2/reschedule" -H "Content-Type: application/json" -d '{\"newDate\":\"2026-12-27\"}'
curl.exe -s -w "\nHTTP:%{http_code}" -X POST "http://localhost:8080/api/stays/3/reschedule" -H "Content-Type: application/json" -d '{\"newDate\":\"2026-12-26\"}'
curl.exe -s -w "\nHTTP:%{http_code}" -X POST "http://localhost:8080/api/stays/15/reschedule" -H "Content-Type: application/json" -d '{\"newDate\":\"2026-12-26\"}'
curl.exe -s -w "\nHTTP:%{http_code}" -X POST "http://localhost:8080/api/stays/10/reschedule" -H "Content-Type: application/json" -d '{\"newDate\":\"2026-12-27\"}'
curl.exe -s -w "\nHTTP:%{http_code}" -X POST "http://localhost:8080/api/stays/13/reschedule" -H "Content-Type: application/json" -d '{\"newDate\":\"2026-12-27\"}'
curl.exe -s -w "\nHTTP:%{http_code}" -X POST "http://localhost:8080/api/stays/11/reschedule" -H "Content-Type: application/json" -d '{\"newDate\":\"2026-02-31\"}'
curl.exe -s -w "\nHTTP:%{http_code}" -X POST "http://localhost:8080/api/stays/4/reschedule" -H "Content-Type: application/json" -d '{\"newDate\":\"2026-12-27\"}'
curl.exe -s -w "\nHTTP:%{http_code}" -X POST "http://localhost:8080/api/stays/999/reschedule" -H "Content-Type: application/json" -d '{\"newDate\":\"2026-12-27\"}'
curl.exe -s -w "\nHTTP:%{http_code}" "http://localhost:8080/api/stays/2/reschedules"
```

```text
=== 1. Fee 0 (id=1, notice=5) ===
{"stay":{"id":1,"petName":"Milo","ownerName":"Nguyen Minh Anh","kennelType":"SMALL","checkInDate":"2026-12-27","nights":2,"totalPrice":400000,"status":"BOOKED","rescheduleCount":1,"totalFee":0,"discount":0,"finalAmount":0,"completedDate":null},"fee":0,"history":[{"id":1,"stayId":1,"oldCheckInDate":"2026-12-25","newCheckInDate":"2026-12-27","noticeDays":5,"fee":0,"rescheduledDate":"2026-12-20"}]}
HTTP:200

=== 2. Fee 15% (id=2, notice=2) ===
{"stay":{"id":2,"petName":"Bong","ownerName":"Tran Quoc Bao","kennelType":"SMALL","checkInDate":"2026-12-27","nights":3,"totalPrice":600000,"status":"BOOKED","rescheduleCount":1,"totalFee":90000,"discount":0,"finalAmount":0,"completedDate":null},"fee":90000,"history":[{"id":2,"stayId":2,"oldCheckInDate":"2026-12-22","newCheckInDate":"2026-12-27","noticeDays":2,"fee":90000,"rescheduledDate":"2026-12-20"}]}
HTTP:200

=== 3. Fee 30% + LARGE on 2026-12-26 (id=3, notice=0) ===
{"stay":{"id":3,"petName":"Lucky","ownerName":"Le Thu Ha","kennelType":"LARGE","checkInDate":"2026-12-26","nights":2,"totalPrice":500000,"status":"BOOKED","rescheduleCount":1,"totalFee":150000,"discount":0,"finalAmount":0,"completedDate":null},"fee":150000,"history":[{"id":3,"stayId":3,"oldCheckInDate":"2026-12-20","newCheckInDate":"2026-12-26","noticeDays":0,"fee":150000,"rescheduledDate":"2026-12-20"}]}
HTTP:200

=== 4. Capacity full SMALL on 2026-12-26 (id=15 -> 409) ===
{"error":"No available kennels for the new date"}
HTTP:409

=== 5. Max reschedule 2 reached (id=10 -> 409) ===
{"error":"Maximum reschedule limit (2) reached"}
HTTP:409

=== 6. Past check-in date (id=13 -> 409) ===
{"error":"Cannot reschedule a stay whose check-in date has passed"}
HTTP:409

=== 7. Invalid date 2026-02-31 (id=11 -> 400) ===
{"error":"newDate is not a valid calendar date"}
HTTP:400

=== 8. CANCELLED status (id=4 -> 409) ===
{"error":"Only BOOKED stays can be rescheduled"}
HTTP:409

=== 9. Not found (id=999 -> 404) ===
{"error":"Stay not found: 999"}
HTTP:404

=== 10. Get reschedules for id=2 ===
{"history":[{"id":2,"stayId":2,"oldCheckInDate":"2026-12-22","newCheckInDate":"2026-12-27","noticeDays":2,"fee":90000,"rescheduledDate":"2026-12-20"}]}
HTTP:200
```

---

## 4. Bằng chứng chạy thật – mục 4.3 (Hoàn tất đơn và báo cáo)

Ghi các ca: hoàn tất có `PAW10`, giảm chạm mức 100.000, không nhập mã, mã sai hoặc đơn 1 đêm, đơn chưa tới ngày nhận chuồng, đổi/huỷ sau khi hoàn tất, báo cáo một ngày, báo cáo thiếu ngày.

```shell
# Nạp lại database/init.sql rồi chạy Backend (PAWCARE_TODAY=2026-12-20)
curl.exe -s -w "\nHTTP:%{http_code}" -X POST "http://localhost:8080/api/stays/16/complete" -H "Content-Type: application/json" -d '{}'
curl.exe -s -w "\nHTTP:%{http_code}" -X POST "http://localhost:8080/api/stays/3/complete" -H "Content-Type: application/json" -d '{\"loyaltyCode\":\"PAW10\"}'
curl.exe -s -w "\nHTTP:%{http_code}" -X POST "http://localhost:8080/api/stays/14/complete" -H "Content-Type: application/json" -d '{\"loyaltyCode\":\"PAW10\"}'
curl.exe -s -w "\nHTTP:%{http_code}" -X POST "http://localhost:8080/api/stays/13/complete" -H "Content-Type: application/json" -d '{\"loyaltyCode\":\"PAW10\"}'
curl.exe -s -w "\nHTTP:%{http_code}" -X POST "http://localhost:8080/api/stays/12/complete" -H "Content-Type: application/json" -d '{\"loyaltyCode\":\"VIP99\"}'
curl.exe -s -w "\nHTTP:%{http_code}" -X POST "http://localhost:8080/api/stays/1/complete" -H "Content-Type: application/json" -d '{}'
curl.exe -s -w "\nHTTP:%{http_code}" -X POST "http://localhost:8080/api/stays/3/reschedule" -H "Content-Type: application/json" -d '{\"newDate\":\"2026-12-27\"}'
curl.exe -s -w "\nHTTP:%{http_code}" -X POST "http://localhost:8080/api/stays/3/cancel"
curl.exe -s -w "\nHTTP:%{http_code}" "http://localhost:8080/api/reports/daily?date=2026-12-19"
curl.exe -s -w "\nHTTP:%{http_code}" "http://localhost:8080/api/reports/daily?date=2026-12-20"
curl.exe -s -w "\nHTTP:%{http_code}" "http://localhost:8080/api/reports/daily"
curl.exe -s -w "\nHTTP:%{http_code}" "http://localhost:8080/api/reports/daily?date=2026-02-31"
```

```text
=== 1. Complete no code (id=16, price=400k, fee=60k -> 460k) ===
{"stay":{"id":16,"petName":"Pi","ownerName":"Duong Thu Trang","kennelType":"SMALL","checkInDate":"2026-12-17","nights":2,"totalPrice":400000,"status":"COMPLETED","rescheduleCount":1,"totalFee":60000,"discount":0,"finalAmount":460000,"completedDate":"2026-12-20"}}
HTTP:200

=== 2. Complete PAW10 normal (id=3, 2 nights, 500k -> discount 50k, final 450k) ===
{"stay":{"id":3,"petName":"Lucky","ownerName":"Le Thu Ha","kennelType":"LARGE","checkInDate":"2026-12-20","nights":2,"totalPrice":500000,"status":"COMPLETED","rescheduleCount":0,"totalFee":0,"discount":50000,"finalAmount":450000,"completedDate":"2026-12-20"}}
HTTP:200

=== 3. Complete PAW10 cap 100k (id=14, 5 nights, 1250k -> discount 100k, final 1150k) ===
{"stay":{"id":14,"petName":"Rex","ownerName":"Cao Minh Tri","kennelType":"LARGE","checkInDate":"2026-12-16","nights":5,"totalPrice":1250000,"status":"COMPLETED","rescheduleCount":0,"totalFee":0,"discount":100000,"finalAmount":1150000,"completedDate":"2026-12-20"}}
HTTP:200

=== 4. Complete PAW10 1 night (id=13 -> 400) ===
{"error":"PAW10 requires at least 2 nights"}
HTTP:400

=== 5. Complete invalid code (id=12 -> 400) ===
{"error":"Invalid loyalty code: VIP99"}
HTTP:400

=== 6. Complete before check-in (id=1 -> 409) ===
{"error":"Cannot complete a stay before its check-in date"}
HTTP:409

=== 7. Reschedule after COMPLETED (id=3 -> 409) ===
{"error":"Only BOOKED stays can be rescheduled"}
HTTP:409

=== 8. Cancel after COMPLETED (id=3 -> 409) ===
{"error":"Only BOOKED stays can be cancelled"}
HTTP:409

=== 9. Daily report 2026-12-19 ===
{"date":"2026-12-19","capacity":{"small":{"booked":1,"available":3,"total":4},"large":{"booked":1,"available":3,"total":4}},"revenue":{"completedCount":2,"totalPrice":650000,"totalFee":60000,"discount":40000,"finalAmount":670000}}
HTTP:200

=== 10. Daily report 2026-12-20 ===
{"date":"2026-12-20","capacity":{"small":{"booked":0,"available":4,"total":4},"large":{"booked":0,"available":4,"total":4}},"revenue":{"completedCount":3,"totalPrice":2150000,"totalFee":60000,"discount":150000,"finalAmount":2060000}}
HTTP:200

=== 11. Daily report missing/invalid date (400) ===
{"error":"date must be a valid YYYY-MM-DD date"}
HTTP:400
{"error":"date is not a valid calendar date"}
HTTP:400
```

---

## 5. Phản biện mã agent – mục 4.4 (`sample-agent.diff`)

| STT | Đoạn mã lỗi | Hậu quả khi chạy thật (ví dụ bằng dữ liệu mẫu) | Cách sửa đúng |
|---|---|---|---|
| 1 | `cancelStay` (dòng 15–23): xoá kiểm tra `if (stay.getStatus() != StayStatus.BOOKED)` | Cho phép huỷ cả đơn `COMPLETED` hoặc `CANCELLED` thay vì trả `409`. VD: gọi huỷ đơn `id=5` (Max, `COMPLETED`, thực thu 500.000) hoặc `id=4` (Kiki, `CANCELLED`) vẫn trả `200` và ghi đè trạng thái thành `CANCELLED`. | Khôi phục kiểm tra: `if (stay.getStatus() != StayStatus.BOOKED) { throw new ApiException(HttpStatus.CONFLICT, "Only BOOKED stays can be cancelled"); }` |
| 2 | `rescheduleStay` (dòng 45–48): `long daysBefore = ChronoUnit.DAYS.between(stay.getCheckInDate(), newDate);` | Tính số ngày báo trước từ ngày cũ sang ngày mới thay vì từ `TODAY` (`2026-12-20`) tới ngày cũ. Hậu quả: (1) sai mức phí — VD `id=3` (Lucky, nhận `2026-12-20` = `TODAY`, đáng lẽ phí 30% = 150.000) nếu đổi sang `2026-12-25` bị tính `daysBefore=5` → phí 0; (2) không chặn đơn đã quá hạn — VD `id=13` (Coco, nhận `2026-12-18` < `TODAY`) đổi sang `2026-12-25` ra `daysBefore=7` nên vẫn đổi được thay vì `409`. | Sửa thành `long daysBefore = ChronoUnit.DAYS.between(today, stay.getCheckInDate());` |
| 3 | `StayRepository` & `rescheduleStay` (dòng 8, 50–53): dùng `countByCheckInDateAndStatus(newDate, StayStatus.BOOKED)` | Đếm gộp cả `SMALL` và `LARGE` vào giới hạn 4 chỗ thay vì tách riêng theo `kennelType`. VD: ngày `2026-12-26` đã có 4 đơn `SMALL` (`id=6..9`) và 0 đơn `LARGE`; khi đổi đơn `id=3` (Lucky, `LARGE`) sang `2026-12-26`, code lỗi đếm ra `4 >= 4` và chặn trả `409` dù chuồng `LARGE` vẫn trống 4/4. | Dùng `stayRepository.countByCheckInDateAndKennelTypeAndStatus(newDate, stay.getKennelType(), StayStatus.BOOKED)` |

---

## 6. Git, phạm vi sửa và build (mục 4.5)

Dán kết quả `git log --oneline`, `git diff --stat <commit đầu> HEAD`, `git status` và `npm run build` (trong `frontend/`). Ghi 1–2 câu nhận xét: có tệp nào bị sửa ngoài phạm vi không.

```text
$ git log --oneline
ddd2a41 docs: refine AGENT.md, SPEC.md, and PLAN.md against rubric
168a7d6 docs: separate business spec into SPEC.md and update submission
cbc6d47 docs: complete submission evidence, diff review, and work history
5c2662c feat(step-3): implement complete stay with PAW10 discount and daily report
e7aa95e feat(step-2): implement reschedule stay with fee rules and history
51e0ae6 feat(step-1): implement petName filter, 400 status validation, and cancel stay
ddc8766 docs: complete step 0 verification and sequential rule
49a143b docs: add conventions, spec, plan and work history
42226a0 chore: initial starter-kit

$ git diff --stat 42226a0 HEAD
 pawcare-clinic/AGENT.md                            |  59 ++++-
 pawcare-clinic/PLAN.md                             |  52 +++++
 pawcare-clinic/SPEC.md                             | 113 ++++++++++
 pawcare-clinic/WORK_HISTORY.md                     |  93 ++++++++
 .../com/pawcare/controller/ReportController.java   |  23 ++
 .../com/pawcare/controller/StayController.java     |  34 ++-
 .../java/com/pawcare/dto/CompleteStayRequest.java  |   8 +
 .../java/com/pawcare/dto/DailyReportResponse.java  |  75 +++++++
 .../java/com/pawcare/dto/RescheduleStayRequest.java  |   8 +
 .../java/com/pawcare/dto/RescheduleStayResponse.java |  21 ++
 .../com/pawcare/model/StayRescheduleHistory.java   |  51 +++++
 .../com/pawcare/repository/StayRepository.java     |   1 +
 .../StayRescheduleHistoryRepository.java           |   9 +
 .../main/java/com/pawcare/service/StayService.java | 183 ++++++++++++++-
 pawcare-clinic/frontend/src/App.jsx                | 245 ++++++++++++++++++++-
 pawcare-clinic/frontend/src/api/staysApi.js        |  44 +++-
 submission.md                                      | 203 +++++++++++++++--
 17 files changed, 1185 insertions(+), 37 deletions(-)

$ git status
On branch master
nothing to commit, working tree clean

$ npm run build (trong pawcare-clinic/frontend)
✓ 32 modules transformed.
dist/index.html                   0.42 kB │ gzip:  0.28 kB
dist/assets/index-CpeTF0i0.css    0.97 kB │ gzip:  0.47 kB
dist/assets/index-vexZU4yQ.js   151.65 kB │ gzip: 48.47 kB
✓ built in 998ms

Nhận xét phạm vi sửa: Chỉ chỉnh sửa đúng các tệp tài liệu quy ước/đặc tả/kế hoạch/lịch sử/nộp bài và mã nguồn Backend/Frontend phục vụ mục 4.1–4.3; không sửa database/init.sql, không sửa sample-agent.diff, không commit .env, backend/build/, backend/.gradle/ hay frontend/node_modules/.
```
