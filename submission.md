# PHIẾU NỘP BÀI – HACKATHON 01

- **Mã đề:** 01
- **Họ và tên:** Nguyễn Văn Hiếu
- **Lớp:** CNTT3
- **Link repository GitHub:** https://github.com/hieunv-0908/HN-KS24-CNTT3_AIDD_Hackathon01_demo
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
# Chạy từ thư mục pawcare-clinic/ (sau khi nạp sạch database/init.sql và bật Backend cổng 8080):
powershell -ExecutionPolicy Bypass -File .\scripts\api-test.ps1
```

```text
=== [4.1] Filter petName=' milo ' (trim + case-insensitive) ===
INPUT: GET http://localhost:8080/api/stays?petName=%20milo%20
HTTP/1.1 200 
Vary: Origin
Vary: Access-Control-Request-Method
Vary: Access-Control-Request-Headers
Content-Type: application/json
Transfer-Encoding: chunked
Date: Thu, 17 Dec 2026 06:13:46 GMT

{"stays":[{"id":1,"petName":"Milo","ownerName":"Nguyen Minh Anh","kennelType":"SMALL","checkInDate":"2026-12-25","nights":2,"totalPrice":400000,"status":"BOOKED","rescheduleCount":0,"totalFee":0,"discount":0,"finalAmount":0,"completedDate":null}]}

=== [4.1] Filter status=BOOKED & petName=bo ===
INPUT: GET http://localhost:8080/api/stays?status=BOOKED&petName=bo
HTTP/1.1 200 
Vary: Origin
Vary: Access-Control-Request-Method
Vary: Access-Control-Request-Headers
Content-Type: application/json
Transfer-Encoding: chunked
Date: Thu, 17 Dec 2026 06:13:46 GMT

{"stays":[{"id":2,"petName":"Bong","ownerName":"Tran Quoc Bao","kennelType":"SMALL","checkInDate":"2026-12-22","nights":3,"totalPrice":600000,"status":"BOOKED","rescheduleCount":0,"totalFee":0,"discount":0,"finalAmount":0,"completedDate":null}]}

=== [4.1] Filter invalid status=UNKNOWN (400) ===
INPUT: GET http://localhost:8080/api/stays?status=UNKNOWN
HTTP/1.1 400 
Vary: Origin
Vary: Access-Control-Request-Method
Vary: Access-Control-Request-Headers
Content-Type: application/json
Transfer-Encoding: chunked
Date: Thu, 17 Dec 2026 06:13:46 GMT
Connection: close

{"error":"Invalid status filter: UNKNOWN"}

=== [4.1] Cancel CANCELLED stay id=4 (409) ===
INPUT: POST http://localhost:8080/api/stays/4/cancel
HTTP/1.1 409 
Vary: Origin
Vary: Access-Control-Request-Method
Vary: Access-Control-Request-Headers
Content-Type: application/json
Transfer-Encoding: chunked
Date: Thu, 17 Dec 2026 06:13:46 GMT

{"error":"Only BOOKED stays can be cancelled"}

=== [4.1] Cancel COMPLETED stay id=5 (409) ===
INPUT: POST http://localhost:8080/api/stays/5/cancel
HTTP/1.1 409 
Vary: Origin
Vary: Access-Control-Request-Method
Vary: Access-Control-Request-Headers
Content-Type: application/json
Transfer-Encoding: chunked
Date: Thu, 17 Dec 2026 06:13:46 GMT

{"error":"Only BOOKED stays can be cancelled"}

=== [4.1] Cancel non-existent stay id=999 (404) ===
INPUT: POST http://localhost:8080/api/stays/999/cancel
HTTP/1.1 404 
Vary: Origin
Vary: Access-Control-Request-Method
Vary: Access-Control-Request-Headers
Content-Type: application/json
Transfer-Encoding: chunked
Date: Thu, 17 Dec 2026 06:13:46 GMT

{"error":"Stay not found: 999"}

=== [4.1] Cancel BOOKED stay id=17 (200) ===
INPUT: POST http://localhost:8080/api/stays/17/cancel
HTTP/1.1 200 
Vary: Origin
Vary: Access-Control-Request-Method
Vary: Access-Control-Request-Headers
Content-Type: application/json
Transfer-Encoding: chunked
Date: Thu, 17 Dec 2026 06:13:46 GMT

{"stay":{"id":17,"petName":"Ben","ownerName":"Kieu Anh Tuan","kennelType":"SMALL","checkInDate":"2026-12-30","nights":1,"totalPrice":200000,"status":"CANCELLED","rescheduleCount":0,"totalFee":0,"discount":0,"finalAmount":0,"completedDate":null}}

=== [4.1] Cancel already CANCELLED stay id=17 (409) ===
INPUT: POST http://localhost:8080/api/stays/17/cancel
HTTP/1.1 409 
Vary: Origin
Vary: Access-Control-Request-Method
Vary: Access-Control-Request-Headers
Content-Type: application/json
Transfer-Encoding: chunked
Date: Thu, 17 Dec 2026 06:13:46 GMT

{"error":"Only BOOKED stays can be cancelled"}
```

---

## 3. Bằng chứng chạy thật – mục 4.2 (Đổi lịch và lịch sử)

Ghi các ca: phí 0, phí 15%, phí 30%, đổi quá 2 lần, ngày mới đủ chỗ, ngày mới sai, đơn đã qua ngày nhận chuồng, xem lịch sử.

```shell
# Trích nguyên văn phần [4.2] từ pawcare-clinic/scripts/api-test-output.log
powershell -ExecutionPolicy Bypass -File .\scripts\api-test.ps1
```

```text
=== [4.2] Reschedule id=1 notice>=3 days -> fee 0 (200) ===
INPUT: POST http://localhost:8080/api/stays/1/reschedule | BODY: {"newDate":"2026-12-27"}
HTTP/1.1 200 
Vary: Origin
Vary: Access-Control-Request-Method
Vary: Access-Control-Request-Headers
Content-Type: application/json
Transfer-Encoding: chunked
Date: Thu, 17 Dec 2026 06:13:46 GMT

{"stay":{"id":1,"petName":"Milo","ownerName":"Nguyen Minh Anh","kennelType":"SMALL","checkInDate":"2026-12-27","nights":2,"totalPrice":400000,"status":"BOOKED","rescheduleCount":1,"totalFee":0,"discount":0,"finalAmount":0,"completedDate":null},"fee":0,"history":[{"id":1,"stayId":1,"oldCheckInDate":"2026-12-25","newCheckInDate":"2026-12-27","noticeDays":5,"fee":0,"rescheduledDate":"2026-12-20"}]}

=== [4.2] Reschedule id=2 notice=2 days -> fee 15% (200) ===
INPUT: POST http://localhost:8080/api/stays/2/reschedule | BODY: {"newDate":"2026-12-27"}
HTTP/1.1 200 
Vary: Origin
Vary: Access-Control-Request-Method
Vary: Access-Control-Request-Headers
Content-Type: application/json
Transfer-Encoding: chunked
Date: Thu, 17 Dec 2026 06:13:46 GMT

{"stay":{"id":2,"petName":"Bong","ownerName":"Tran Quoc Bao","kennelType":"SMALL","checkInDate":"2026-12-27","nights":3,"totalPrice":600000,"status":"BOOKED","rescheduleCount":1,"totalFee":90000,"discount":0,"finalAmount":0,"completedDate":null},"fee":90000,"history":[{"id":2,"stayId":2,"oldCheckInDate":"2026-12-22","newCheckInDate":"2026-12-27","noticeDays":2,"fee":90000,"rescheduledDate":"2026-12-20"}]}

=== [4.2] Reschedule id=3 LARGE notice=0 days -> fee 30% (200) ===
INPUT: POST http://localhost:8080/api/stays/3/reschedule | BODY: {"newDate":"2026-12-26"}
HTTP/1.1 200 
Vary: Origin
Vary: Access-Control-Request-Method
Vary: Access-Control-Request-Headers
Content-Type: application/json
Transfer-Encoding: chunked
Date: Thu, 17 Dec 2026 06:13:47 GMT

{"stay":{"id":3,"petName":"Lucky","ownerName":"Le Thu Ha","kennelType":"LARGE","checkInDate":"2026-12-26","nights":2,"totalPrice":500000,"status":"BOOKED","rescheduleCount":1,"totalFee":150000,"discount":0,"finalAmount":0,"completedDate":null},"fee":150000,"history":[{"id":3,"stayId":3,"oldCheckInDate":"2026-12-20","newCheckInDate":"2026-12-26","noticeDays":0,"fee":150000,"rescheduledDate":"2026-12-20"}]}

=== [4.2] Reschedule id=15 SMALL to full 2026-12-26 (409) ===
INPUT: POST http://localhost:8080/api/stays/15/reschedule | BODY: {"newDate":"2026-12-26"}
HTTP/1.1 409 
Vary: Origin
Vary: Access-Control-Request-Method
Vary: Access-Control-Request-Headers
Content-Type: application/json
Transfer-Encoding: chunked
Date: Thu, 17 Dec 2026 06:13:47 GMT

{"error":"No available kennels for the new date"}

=== [4.2] Reschedule id=10 max 2 times reached (409) ===
INPUT: POST http://localhost:8080/api/stays/10/reschedule | BODY: {"newDate":"2026-12-27"}
HTTP/1.1 409 
Vary: Origin
Vary: Access-Control-Request-Method
Vary: Access-Control-Request-Headers
Content-Type: application/json
Transfer-Encoding: chunked
Date: Thu, 17 Dec 2026 06:13:47 GMT

{"error":"Maximum reschedule limit (2) reached"}

=== [4.2] Reschedule id=13 past checkInDate (409) ===
INPUT: POST http://localhost:8080/api/stays/13/reschedule | BODY: {"newDate":"2026-12-27"}
HTTP/1.1 409 
Vary: Origin
Vary: Access-Control-Request-Method
Vary: Access-Control-Request-Headers
Content-Type: application/json
Transfer-Encoding: chunked
Date: Thu, 17 Dec 2026 06:13:47 GMT

{"error":"Cannot reschedule a stay whose check-in date has passed"}

=== [4.2] Reschedule id=11 invalid date 2026-02-31 (400) ===
INPUT: POST http://localhost:8080/api/stays/11/reschedule | BODY: {"newDate":"2026-02-31"}
HTTP/1.1 400 
Vary: Origin
Vary: Access-Control-Request-Method
Vary: Access-Control-Request-Headers
Content-Type: application/json
Transfer-Encoding: chunked
Date: Thu, 17 Dec 2026 06:13:47 GMT
Connection: close

{"error":"newDate is not a valid calendar date"}

=== [4.2] Reschedule id=11 before TODAY 2026-12-19 (400) ===
INPUT: POST http://localhost:8080/api/stays/11/reschedule | BODY: {"newDate":"2026-12-19"}
HTTP/1.1 400 
Vary: Origin
Vary: Access-Control-Request-Method
Vary: Access-Control-Request-Headers
Content-Type: application/json
Transfer-Encoding: chunked
Date: Thu, 17 Dec 2026 06:13:47 GMT
Connection: close

{"error":"newDate cannot be before today"}

=== [4.2] Reschedule id=4 CANCELLED (409) ===
INPUT: POST http://localhost:8080/api/stays/4/reschedule | BODY: {"newDate":"2026-12-27"}
HTTP/1.1 409 
Vary: Origin
Vary: Access-Control-Request-Method
Vary: Access-Control-Request-Headers
Content-Type: application/json
Transfer-Encoding: chunked
Date: Thu, 17 Dec 2026 06:13:47 GMT

{"error":"Only BOOKED stays can be rescheduled"}

=== [4.2] Reschedule id=999 not found (404) ===
INPUT: POST http://localhost:8080/api/stays/999/reschedule | BODY: {"newDate":"2026-12-27"}
HTTP/1.1 404 
Vary: Origin
Vary: Access-Control-Request-Method
Vary: Access-Control-Request-Headers
Content-Type: application/json
Transfer-Encoding: chunked
Date: Thu, 17 Dec 2026 06:13:47 GMT

{"error":"Stay not found: 999"}

=== [4.2] Get reschedule history id=2 (200) ===
INPUT: GET http://localhost:8080/api/stays/2/reschedules
HTTP/1.1 200 
Vary: Origin
Vary: Access-Control-Request-Method
Vary: Access-Control-Request-Headers
Content-Type: application/json
Transfer-Encoding: chunked
Date: Thu, 17 Dec 2026 06:13:47 GMT

{"history":[{"id":2,"stayId":2,"oldCheckInDate":"2026-12-22","newCheckInDate":"2026-12-27","noticeDays":2,"fee":90000,"rescheduledDate":"2026-12-20"}]}
```

---

## 4. Bằng chứng chạy thật – mục 4.3 (Hoàn tất đơn và báo cáo)

Ghi các ca: hoàn tất có `PAW10`, giảm chạm mức 100.000, không nhập mã, mã sai hoặc đơn 1 đêm, đơn chưa tới ngày nhận chuồng, đổi/huỷ sau khi hoàn tất, báo cáo một ngày, báo cáo thiếu ngày.

```shell
# Trích nguyên văn phần [4.3] từ pawcare-clinic/scripts/api-test-output.log
powershell -ExecutionPolicy Bypass -File .\scripts\api-test.ps1
```

```text
=== [4.3] Complete id=16 without loyaltyCode (200) ===
INPUT: POST http://localhost:8080/api/stays/16/complete | BODY: {}
HTTP/1.1 200 
Vary: Origin
Vary: Access-Control-Request-Method
Vary: Access-Control-Request-Headers
Content-Type: application/json
Transfer-Encoding: chunked
Date: Thu, 17 Dec 2026 06:13:47 GMT

{"stay":{"id":16,"petName":"Pi","ownerName":"Duong Thu Trang","kennelType":"SMALL","checkInDate":"2026-12-17","nights":2,"totalPrice":400000,"status":"COMPLETED","rescheduleCount":1,"totalFee":60000,"discount":0,"finalAmount":460000,"completedDate":"2026-12-20"}}

=== [4.3] Complete id=22 with PAW10 2 nights (200) ===
INPUT: POST http://localhost:8080/api/stays/22/complete | BODY: {"loyaltyCode":"PAW10"}
HTTP/1.1 200 
Vary: Origin
Vary: Access-Control-Request-Method
Vary: Access-Control-Request-Headers
Content-Type: application/json
Transfer-Encoding: chunked
Date: Thu, 17 Dec 2026 06:13:47 GMT

{"stay":{"id":22,"petName":"Sam","ownerName":"Chu Bich Ngoc","kennelType":"LARGE","checkInDate":"2026-12-19","nights":2,"totalPrice":500000,"status":"COMPLETED","rescheduleCount":0,"totalFee":0,"discount":50000,"finalAmount":450000,"completedDate":"2026-12-20"}}

=== [4.3] Complete id=14 with PAW10 cap 100k (200) ===
INPUT: POST http://localhost:8080/api/stays/14/complete | BODY: {"loyaltyCode":"PAW10"}
HTTP/1.1 200 
Vary: Origin
Vary: Access-Control-Request-Method
Vary: Access-Control-Request-Headers
Content-Type: application/json
Transfer-Encoding: chunked
Date: Thu, 17 Dec 2026 06:13:47 GMT

{"stay":{"id":14,"petName":"Rex","ownerName":"Cao Minh Tri","kennelType":"LARGE","checkInDate":"2026-12-16","nights":5,"totalPrice":1250000,"status":"COMPLETED","rescheduleCount":0,"totalFee":0,"discount":100000,"finalAmount":1150000,"completedDate":"2026-12-20"}}

=== [4.3] Complete id=13 with PAW10 1 night (400) ===
INPUT: POST http://localhost:8080/api/stays/13/complete | BODY: {"loyaltyCode":"PAW10"}
HTTP/1.1 400 
Vary: Origin
Vary: Access-Control-Request-Method
Vary: Access-Control-Request-Headers
Content-Type: application/json
Transfer-Encoding: chunked
Date: Thu, 17 Dec 2026 06:13:47 GMT
Connection: close

{"error":"PAW10 requires at least 2 nights"}

=== [4.3] Complete id=12 with invalid code VIP99 (400) ===
INPUT: POST http://localhost:8080/api/stays/12/complete | BODY: {"loyaltyCode":"VIP99"}
HTTP/1.1 400 
Vary: Origin
Vary: Access-Control-Request-Method
Vary: Access-Control-Request-Headers
Content-Type: application/json
Transfer-Encoding: chunked
Date: Thu, 17 Dec 2026 06:13:47 GMT
Connection: close

{"error":"Invalid loyalty code: VIP99"}

=== [4.3] Complete id=1 before checkInDate (409) ===
INPUT: POST http://localhost:8080/api/stays/1/complete | BODY: {}
HTTP/1.1 409 
Vary: Origin
Vary: Access-Control-Request-Method
Vary: Access-Control-Request-Headers
Content-Type: application/json
Transfer-Encoding: chunked
Date: Thu, 17 Dec 2026 06:13:47 GMT

{"error":"Cannot complete a stay before its check-in date"}

=== [4.3] Reschedule after COMPLETED id=16 (409) ===
INPUT: POST http://localhost:8080/api/stays/16/reschedule | BODY: {"newDate":"2026-12-27"}
HTTP/1.1 409 
Vary: Origin
Vary: Access-Control-Request-Method
Vary: Access-Control-Request-Headers
Content-Type: application/json
Transfer-Encoding: chunked
Date: Thu, 17 Dec 2026 06:13:47 GMT

{"error":"Only BOOKED stays can be rescheduled"}

=== [4.3] Cancel after COMPLETED id=16 (409) ===
INPUT: POST http://localhost:8080/api/stays/16/cancel
HTTP/1.1 409 
Vary: Origin
Vary: Access-Control-Request-Method
Vary: Access-Control-Request-Headers
Content-Type: application/json
Transfer-Encoding: chunked
Date: Thu, 17 Dec 2026 06:13:47 GMT

{"error":"Only BOOKED stays can be cancelled"}

=== [4.3] Daily report 2026-12-19 (200) ===
INPUT: GET http://localhost:8080/api/reports/daily?date=2026-12-19
HTTP/1.1 200 
Vary: Origin
Vary: Access-Control-Request-Method
Vary: Access-Control-Request-Headers
Content-Type: application/json
Transfer-Encoding: chunked
Date: Thu, 17 Dec 2026 06:13:47 GMT

{"date":"2026-12-19","capacity":{"small":{"booked":1,"available":3,"total":4},"large":{"booked":0,"available":4,"total":4}},"revenue":{"completedCount":2,"totalPrice":650000,"totalFee":60000,"discount":40000,"finalAmount":670000}}

=== [4.3] Daily report 2026-12-20 (200) ===
INPUT: GET http://localhost:8080/api/reports/daily?date=2026-12-20
HTTP/1.1 200 
Vary: Origin
Vary: Access-Control-Request-Method
Vary: Access-Control-Request-Headers
Content-Type: application/json
Transfer-Encoding: chunked
Date: Thu, 17 Dec 2026 06:13:47 GMT

{"date":"2026-12-20","capacity":{"small":{"booked":0,"available":4,"total":4},"large":{"booked":0,"available":4,"total":4}},"revenue":{"completedCount":3,"totalPrice":2150000,"totalFee":60000,"discount":150000,"finalAmount":2060000}}

=== [4.3] Daily report missing date (400) ===
INPUT: GET http://localhost:8080/api/reports/daily
HTTP/1.1 400 
Vary: Origin
Vary: Access-Control-Request-Method
Vary: Access-Control-Request-Headers
Content-Type: application/json
Transfer-Encoding: chunked
Date: Thu, 17 Dec 2026 06:13:47 GMT
Connection: close

{"error":"date must be a valid YYYY-MM-DD date"}

=== [4.3] Daily report invalid date 2026-02-31 (400) ===
INPUT: GET http://localhost:8080/api/reports/daily?date=2026-02-31
HTTP/1.1 400 
Vary: Origin
Vary: Access-Control-Request-Method
Vary: Access-Control-Request-Headers
Content-Type: application/json
Transfer-Encoding: chunked
Date: Thu, 17 Dec 2026 06:13:47 GMT
Connection: close

{"error":"date is not a valid calendar date"}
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
162b57e test: add JUnit 5 unit tests, api-test.ps1 script, and verbatim logs
03b339c docs: update submission git summary and work history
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
 pawcare-clinic/AGENT.md                            |  59 ++-
 pawcare-clinic/PLAN.md                             |  52 +++
 pawcare-clinic/SPEC.md                             | 113 +++++
 pawcare-clinic/WORK_HISTORY.md                     | 114 ++++++
 .../com/pawcare/controller/ReportController.java   |  23 ++
 .../com/pawcare/controller/StayController.java     |  34 +-
 .../java/com/pawcare/dto/CompleteStayRequest.java  |   8 +
 .../java/com/pawcare/dto/DailyReportResponse.java  |  75 ++++
 .../java/com/pawcare/dto/RescheduleStayRequest.java  |   8 +
 .../java/com/pawcare/dto/RescheduleStayResponse.java |  21 +
 .../com/pawcare/model/StayRescheduleHistory.java   |  51 +++
 .../com/pawcare/repository/StayRepository.java     |   1 +
 .../StayRescheduleHistoryRepository.java           |   9 +
 .../main/java/com/pawcare/service/StayService.java | 183 ++++++++-
 .../java/com/pawcare/service/StayServiceTest.java  | 239 +++++++++++
 pawcare-clinic/frontend/src/App.jsx                | 245 ++++++++++-
 pawcare-clinic/frontend/src/api/staysApi.js        |  44 +-
 pawcare-clinic/scripts/api-test.ps1                |  75 ++++
 submission.md                                      | 453 ++++++++++++++++++++-
 19 files changed, 1770 insertions(+), 37 deletions(-)

$ git status
On branch master
nothing to commit, working tree clean

$ npm run build (trong pawcare-clinic/frontend)
✓ 32 modules transformed.
dist/index.html                   0.42 kB │ gzip:  0.28 kB
dist/assets/index-CpeTF0i0.css    0.97 kB │ gzip:  0.47 kB
dist/assets/index-vexZU4yQ.js   151.65 kB │ gzip: 48.47 kB
✓ built in 998ms

Nhận xét phạm vi sửa: Chỉ chỉnh sửa đúng các tệp tài liệu quy ước/đặc tả/kế hoạch/lịch sử/nộp bài, bộ test JUnit 5/script kiểm thử và mã nguồn Backend/Frontend phục vụ mục 4.1–4.3; không sửa database/init.sql, không sửa sample-agent.diff, không commit .env, backend/build/, backend/.gradle/ hay frontend/node_modules/.
```
