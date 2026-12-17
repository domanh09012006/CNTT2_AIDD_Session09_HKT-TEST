# PHIẾU NỘP BÀI – HACKATHON 01 (150 PHÚT)

- **Mã đề:** 01
- **Họ và tên:** *(Sinh viên tự điền trước khi nộp)*
- **Lớp:** *(Sinh viên tự điền trước khi nộp)*
- **Link repository GitHub:** *(Sinh viên tự điền trước khi nộp)*
- **Hệ điều hành:** Windows 11 (x64, PowerShell 5.1)
- **Phiên bản Java, Gradle, Node:** Java `17.0.12` (Oracle GraalVM 17.0.12+8.1), Gradle `8.10.2`, Node.js `v26.13.1`, npm `11.20.0`, MySQL Community Server `26.7.0`

---

## 1. Tóm tắt quy trình AI-Driven & Tài liệu trong repository
### Quy trình AI-Driven đã thực hiện
1. **Khởi tạo Git gốc (`dc5efa5`):** Kiểm tra thư mục, cấu hình `.git/info/exclude` bảo vệ `.env`, `build/`, `.gradle/`, `node_modules/`, `dist/`, stage đúng 18 tệp starter-kit gốc.
2. **Thiết kế trước khi code (`c474fbb`):** Thiết lập quy ước dự án (`AGENTS.md`), phân tích yêu cầu & biên lỗi (`docs/requirements.md`), lập kế hoạch phân giai đoạn (`docs/plan.md`), thiết kế API (`docs/api.md`) và thiết kế CSDL (`docs/database.md`).
3. **Triển khai từng vấn đề & commit theo chức năng:**
   - Vấn đề 1 (`9a2245b`): Mở rộng `init.sql` (giữ nguyên 9 đơn mẫu), tạo `migration.sql`, xây dựng kiến trúc Backend (`Controller -> Service -> TransactionService -> Repository -> Entity`), `CapacityLockManager`, `DateValidator`, `GlobalExceptionHandler`.
   - Vấn đề 2 (`5657553`): Cài đặt đổi lịch tính phí (0%/15%/30%) theo `PAWCARE_TODAY=2026-12-20` và lưu bền vững `reschedule_logs`.
   - Vấn đề 3 (`463b6f2`): Cài đặt hoàn tất đơn kèm mã `PAW10` và báo cáo công suất/doanh thu theo ngày.
   - Frontend React (`5e69a13`): Tách service API, helper format ngày/tiền `Intl.NumberFormat('vi-VN')` và 10 component giao diện tiếng Việt, build thành công.
   - Vấn đề 4 (`6555d91`): Đọc và phân tích 3 lỗi nghiêm trọng trong `sample-agent.diff` (không chỉnh sửa file diff).
   - Kiểm chứng thực tế (`be3372f`): Viết `PawCareMysqlIntegrationTest` (gồm test đồng thời 6 luồng), chạy `gradle build`, kiểm thử 60 tình huống API + đối chiếu MySQL 26.7.0 và chạy E2E trình duyệt Chrome thật trên 10 chức năng UI.

### Danh sách tài liệu quy ước, phân tích và kế hoạch trong repository
```text
AGENTS.md              # Quy ước kỹ thuật, API, tiền tệ, ngày, sức chứa, bảo mật .env, quy trình Git
README.md              # Hướng dẫn cài đặt, chạy DB/BE/FE, kiểm thử và đối chiếu dữ liệu mẫu
docs/requirements.md   # Phân tích yêu cầu chức năng, business rules, biên lỗi, công thức, trạng thái
docs/plan.md           # Kế hoạch chia nhỏ 9 giai đoạn (0..8), điều kiện hoàn thành & checklist tiến độ
docs/api.md            # Đặc tả hợp đồng REST API, HTTP status và JSON mẫu
docs/database.md       # Thiết kế bảng stays mở rộng, bảng reschedule_logs và nâng cấp DB
docs/evidence/         # Ảnh chụp màn hình thực tế từ phiên kiểm thử Chrome E2E
```

### Tổng hợp chức năng đã hoàn thành
- Toàn bộ 9 endpoint Backend (`GET /api/health`, `GET /api/stays`, `POST /api/stays`, `PATCH /api/stays/{id}/cancel`, `PATCH /api/stays/{id}/reschedule`, `GET /api/stays/{id}/history`, `PATCH /api/stays/{id}/complete`, `GET /api/reports/daily`) đều hoạt động trên MySQL thật.
- Toàn bộ 10 chức năng trên giao diện React (tạo đơn, xem danh sách, tìm kiếm, lọc trạng thái, huỷ đơn, đổi lịch, xem lịch sử, hoàn tất đơn, áp dụng mã `PAW10`, xem báo cáo ngày) đã ghép nối API thật, không mock, không lưu nghiệp vụ bằng `localStorage`.

---

## 2. Bằng chứng chạy thật – Vấn đề 1 (Quản lý đơn cốt lõi: Danh sách, Lọc, Tạo đơn, Huỷ đơn)
*Điều kiện trước kịch bản: Nạp `pawcare-clinic/database/init.sql` vào MySQL `127.0.0.1:3307/pawcare_db` (đúng 9 đơn mẫu), Spring Boot chạy cổng `8080` với `PAWCARE_TODAY=2026-12-20`.*

| ID | Chức năng | Dữ liệu đầu vào | Kết quả kỳ vọng | Kết quả thực tế | HTTP Status | PASS/FAIL |
|---|---|---|---|---|---|---|
| H-01 | Health check | `GET /api/health` | `{"ok":true,"today":"2026-12-20"}` | `{"today":"2026-12-20","ok":true}` | 200 | PASS |
| V1-01 | Danh sách ban đầu | `GET /api/stays` | Đúng 9 đơn mẫu | Trả về 9 bản ghi | 200 | PASS |
| V1-02 | Sắp xếp `id` tăng dần | `GET /api/stays` | `id` tăng dần `1..9` | `ids=1,2,3,4,5,6,7,8,9` | 200 | PASS |
| V1-03 | Tìm `" milo "` (có khoảng trắng) | `GET /api/stays?petName=%20milo%20` | Tìm thấy `Milo` (#1) | Trả về 1 đơn `#1 Milo` | 200 | PASS |
| V1-04 | Tìm không phân biệt hoa thường | `GET /api/stays?petName=MIL` | Tìm thấy `Milo` (#1) | Trả về 1 đơn `#1 Milo` | 200 | PASS |
| V1-05 | Lọc trạng thái `BOOKED` | `GET /api/stays?status=BOOKED` | 7 đơn `BOOKED` | Trả về 7 đơn `BOOKED` | 200 | PASS |
| V1-06 | Lọc trạng thái `CANCELLED` | `GET /api/stays?status=CANCELLED` | 1 đơn `#4 Kiki` | Trả về 1 đơn `#4 Kiki` | 200 | PASS |
| V1-07 | Lọc trạng thái `COMPLETED` | `GET /api/stays?status=COMPLETED` | 1 đơn `#5 Max` | Trả về 1 đơn `#5 Max`, `finalAmount=500000` | 200 | PASS |
| V1-08 | Kết hợp `petName` + `status` | `GET /api/stays?petName=milo&status=BOOKED` | 1 đơn `#1 Milo` | Trả về 1 đơn `#1 Milo` | 200 | PASS |
| V1-09 | Trạng thái lọc sai `INVALID` | `GET /api/stays?status=INVALID` | Từ chối `400` kèm `error` | `{"error":"Trạng thái không hợp lệ. Chỉ chấp nhận BOOKED, CANCELLED hoặc COMPLETED."}` | 400 | PASS |
| V1-10 | Tạo đơn `SMALL` 2 đêm | `POST /api/stays` (`Biscuit`, `SMALL`, `2026-12-24`, `2`) | `201`, `totalPrice=400000` | `id=10`, `totalPrice=400000`, `status=BOOKED` | 201 | PASS |
| V1-11 | Tạo đơn `LARGE` 3 đêm ngày `2026-12-26` | `POST /api/stays` (`Rex`, `LARGE`, `2026-12-26`, `3`) | `201`, `totalPrice=750000` dù `SMALL` đã đầy | `id=11`, `totalPrice=750000` | 201 | PASS |
| V1-12 | Tên thú cưng rỗng/khoảng trắng | `POST /api/stays` (`petName="   "`) | Từ chối `400` | `{"error":"Tên thú cưng không được để trống."}` | 400 | PASS |
| V1-13 | Loại chuồng không hợp lệ | `POST /api/stays` (`kennelType="MEDIUM"`) | Từ chối `400` | `{"error":"Loại chuồng không hợp lệ. Chỉ chấp nhận SMALL hoặc LARGE."}` | 400 | PASS |
| V1-14 | Ngày không tồn tại trên lịch | `POST /api/stays` (`checkInDate="2026-02-31"`) | Từ chối `400` | `{"error":"Ngày nhận chuồng không phải là ngày hợp lệ trên lịch."}` | 400 | PASS |
| V1-15 | Ngày trước `TODAY` | `POST /api/stays` (`checkInDate="2026-12-19"`) | Từ chối `400` | `{"error":"Ngày nhận chuồng không được trước ngày hệ thống (2026-12-20)."}` | 400 | PASS |
| V1-16 | Tạo đơn đúng ngày `TODAY` (`2026-12-20`), 1 đêm | `POST /api/stays` (`checkInDate="2026-12-20"`, `nights=1`) | `201`, `totalPrice=200000` | `id=12`, `totalPrice=200000` | 201 | PASS |
| V1-17 | Số đêm biên dưới `nights=0` | `POST /api/stays` (`nights=0`) | Từ chối `400` | `{"error":"Số đêm lưu trú phải là số nguyên từ 1 đến 30."}` | 400 | PASS |
| V1-18 | Số đêm biên trên `nights=31` | `POST /api/stays` (`nights=31`) | Từ chối `400` | `{"error":"Số đêm lưu trú phải là số nguyên từ 1 đến 30."}` | 400 | PASS |
| V1-19 | Số đêm thập phân `nights=1.5` | `POST /api/stays` (`nights=1.5`) | Từ chối `400` | `{"error":"Dữ liệu JSON không hợp lệ hoặc sai kiểu dữ liệu (số đêm phải là số nguyên)."}` | 400 | PASS |
| V1-20 | Số đêm biên hợp lệ `nights=30` | `POST /api/stays` (`nights=30`, `SMALL`) | `201`, `totalPrice=6000000` | `id=13`, `totalPrice=6000000` | 201 | PASS |
| V1-21 | Đầy 4 `SMALL` ngày `2026-12-26` | `POST /api/stays` (`SMALL`, `2026-12-26`) | Từ chối `409` | `{"error":"Ngày 2026-12-26 đã đầy sức chứa (4 chuồng) cho loại SMALL."}` | 409 | PASS |
| V1-22 | Huỷ đơn `BOOKED` giữ bản ghi MySQL | `PATCH /api/stays/10/cancel` | `200`, `status=CANCELLED`, còn dòng trong MySQL | `status=CANCELLED`; MySQL trả `10:CANCELLED` | 200 | PASS |
| V1-23 | Huỷ đơn đã `CANCELLED` (#4 Kiki) | `PATCH /api/stays/4/cancel` | Từ chối `409` | `{"error":"Chỉ có thể huỷ đơn đang ở trạng thái BOOKED (trạng thái hiện tại: CANCELLED)."}` | 409 | PASS |
| V1-24 | Huỷ đơn đã `COMPLETED` (#5 Max) | `PATCH /api/stays/5/cancel` | Từ chối `409` | `{"error":"Chỉ có thể huỷ đơn đang ở trạng thái BOOKED (trạng thái hiện tại: COMPLETED)."}` | 409 | PASS |
| V1-25 | Huỷ đơn không tồn tại | `PATCH /api/stays/999/cancel` | Từ chối `404` | `{"error":"Không tìm thấy đơn lưu trú #999."}` | 404 | PASS |

```json
// Ví dụ Response thực tế V1-10 (POST /api/stays -> 201 Created)
{"id":10,"petName":"Biscuit","ownerName":"Le Hoang Nam","kennelType":"SMALL","checkInDate":"2026-12-24","nights":2,"totalPrice":400000,"status":"BOOKED","rescheduleCount":0,"totalFee":0,"discount":0,"finalAmount":null}

// Ví dụ Response thực tế V1-21 (POST /api/stays đầy 4 chuồng SMALL -> 409 Conflict)
{"error":"Ngày 2026-12-26 đã đầy sức chứa (4 chuồng) cho loại SMALL."}
```

---

## 3. Bằng chứng chạy thật – Vấn đề 2 (Đổi ngày nhận chuồng & Lịch sử đổi lịch)
*Điều kiện trước kịch bản: Reset `pawcare_db` về đúng 9 đơn mẫu (`TODAY=2026-12-20`) trước khi chạy chuỗi test Vấn đề 2.*

| ID | Chức năng | Dữ liệu đầu vào | Kết quả kỳ vọng | Kết quả thực tế | HTTP Status | PASS/FAIL |
|---|---|---|---|---|---|---|
| V2-01 | Đổi #1 Milo (báo trước 5 ngày) | `PATCH /api/stays/1/reschedule` (`2026-12-25 -> 2026-12-27`) | `fee=0`, `rescheduleCount=1` | `fee=0`, `totalFee=0`, `daysNotice=5` | 200 | PASS |
| V2-02 | Đổi #2 Bong lần 1 (báo trước 2 ngày) | `PATCH /api/stays/2/reschedule` (`2026-12-22 -> 2026-12-24`) | `fee=90000` (15% × 600.000) | `fee=90000`, `totalFee=90000`, `rescheduleCount=1` | 200 | PASS |
| V2-03 | Đổi #2 Bong lần 2 (báo trước 4 ngày) | `PATCH /api/stays/2/reschedule` (`2026-12-24 -> 2026-12-25`) | `fee=0`, `totalFee=90000`, `count=2`, 2 log | `fee=0`, `totalFee=90000`, `historyCount=2` | 200 | PASS |
| V2-04 | Chặn đổi #2 Bong lần thứ 3 | `PATCH /api/stays/2/reschedule` (`2026-12-27`) | Từ chối `409` | `{"error":"Đơn lưu trú #2 đã đạt giới hạn tối đa 2 lần đổi lịch."}` | 409 | PASS |
| V2-05 | Đổi #3 Lucky (`LARGE`, 0 ngày) sang `2026-12-26` | `PATCH /api/stays/3/reschedule` (`2026-12-20 -> 2026-12-26`) | `fee=150000` (30% × 500.000), `LARGE` độc lập `SMALL` | `fee=150000`, `daysNotice=0`, `totalFee=150000` | 200 | PASS |
| V2-06 | Biên đúng 3 ngày báo trước (`2026-12-23`) | Tạo đơn `Bound3` (`2026-12-23`) -> đổi `2026-12-28` | `fee=0`, `daysNotice=3` | `fee=0`, `daysNotice=3` | 200 | PASS |
| V2-07 | Biên đúng 1 ngày báo trước (`2026-12-21`) | Tạo đơn `Bound1` (`2026-12-21`, 400.000) -> đổi `2026-12-28` | `fee=60000` (15%), `daysNotice=1` | `fee=60000`, `daysNotice=1` | 200 | PASS |
| V2-08 | Đổi `SMALL` (#1) sang `2026-12-26` đã đầy | `PATCH /api/stays/1/reschedule` (`2026-12-26`) | Từ chối `409`, không ghi log lỗi | `{"error":"Ngày 2026-12-26 đã đầy sức chứa (4 chuồng) cho loại SMALL."}` | 409 | PASS |
| V2-09 | Đổi sang ngày trùng ngày hiện tại | `PATCH /api/stays/1/reschedule` (`2026-12-27`) | Từ chối `400` | `{"error":"Ngày nhận chuồng mới phải khác ngày nhận chuồng hiện tại."}` | 400 | PASS |
| V2-10 | Đổi sang ngày trước `TODAY` | `PATCH /api/stays/1/reschedule` (`2026-12-19`) | Từ chối `400` | `{"error":"Ngày nhận chuồng mới không được trước ngày hệ thống (2026-12-20)."}` | 400 | PASS |
| V2-11 | Đổi sang ngày không tồn tại | `PATCH /api/stays/1/reschedule` (`2026-02-31`) | Từ chối `400` | `{"error":"Ngày nhận chuồng mới không phải là ngày hợp lệ trên lịch."}` | 400 | PASS |
| V2-12 | Đổi đơn đã quá ngày nhận (`< TODAY`) | Đơn `BOOKED` có `checkInDate=2026-12-19` -> đổi `2026-12-28` | Từ chối `409` | `{"error":"Không thể đổi lịch vì đơn đã quá ngày nhận chuồng (2026-12-19)."}` | 409 | PASS |
| V2-13 | Đổi đơn `CANCELLED` (#4 Kiki) | `PATCH /api/stays/4/reschedule` (`2026-12-29`) | Từ chối `409` | `{"error":"Chỉ có thể đổi lịch cho đơn đang ở trạng thái BOOKED (trạng thái hiện tại: CANCELLED)."}` | 409 | PASS |
| V2-14 | Đổi đơn `COMPLETED` (#5 Max) | `PATCH /api/stays/5/reschedule` (`2026-12-29`) | Từ chối `409` | `{"error":"Chỉ có thể đổi lịch cho đơn đang ở trạng thái BOOKED (trạng thái hiện tại: COMPLETED)."}` | 409 | PASS |
| V2-15 | Đổi đơn không tồn tại | `PATCH /api/stays/999/reschedule` (`2026-12-29`) | Từ chối `404` | `{"error":"Không tìm thấy đơn lưu trú #999."}` | 404 | PASS |
| V2-16 | Đối chiếu lịch sử API & MySQL | `GET /api/stays/2/history` + `SELECT COUNT(*) FROM reschedule_logs WHERE stay_id=2` | 2 bản ghi khớp nhau | API trả 2 bản ghi, MySQL trả `2` | 200 | PASS |

```json
// Response thực tế V2-03 (Đổi #2 Bong lần 2 -> 200 OK)
{"stay":{"id":2,"petName":"Bong","ownerName":"Tran Quoc Bao","kennelType":"SMALL","checkInDate":"2026-12-25","nights":3,"totalPrice":600000,"status":"BOOKED","rescheduleCount":2,"totalFee":90000,"discount":0,"finalAmount":null},"fee":0,"history":[{"id":2,"stayId":2,"oldCheckInDate":"2026-12-22","newCheckInDate":"2026-12-24","daysNotice":2,"fee":90000,"performedDate":"2026-12-20"},{"id":3,"stayId":2,"oldCheckInDate":"2026-12-24","newCheckInDate":"2026-12-25","daysNotice":4,"fee":0,"performedDate":"2026-12-20"}]}
```

---

## 4. Bằng chứng chạy thật – Vấn đề 3 (Hoàn tất đơn với PAW10 & Báo cáo theo ngày)
*Điều kiện trước kịch bản: Reset `pawcare_db` về đúng 9 đơn mẫu, sau đó thực hiện tuần tự: đổi lịch #2 Bong sang `2026-12-24` (phí `90000`) -> hoàn tất #2 Bong với `PAW10` -> hoàn tất #1 Milo không mã -> tạo & hoàn tất `RichPet` (6 đêm `LARGE`, `2026-12-29`) với `PAW10` -> chạy các ca lỗi biên & báo cáo ngày.*

| ID | Chức năng | Dữ liệu đầu vào | Kết quả kỳ vọng | Kết quả thực tế | HTTP Status | PASS/FAIL |
|---|---|---|---|---|---|---|
| V3-01 | Tích hợp đổi + hoàn tất #2 Bong với `PAW10` | `totalPrice=600000`, `totalFee=90000`, `loyaltyCode="PAW10"` | `discount=60000`, `finalAmount=630000`, `COMPLETED` | `discount=60000`, `finalAmount=630000`, `status=COMPLETED` | 200 | PASS |
| V3-02 | Hoàn tất #1 Milo không nhập mã | `PATCH /api/stays/1/complete` (`{}`) | `discount=0`, `finalAmount=400000` | `discount=0`, `finalAmount=400000` | 200 | PASS |
| V3-03 | Hoàn tất `PAW10` chạm trần 100.000 VND | `RichPet` (`LARGE`, 6 đêm, `1500000`, `2026-12-29`) + `PAW10` | `discount=100000`, `finalAmount=1400000` | `discount=100000`, `finalAmount=1400000` | 200 | PASS |
| V3-04 | Từ chối `PAW10` cho đơn 1 đêm (#6 Su) | `PATCH /api/stays/6/complete` (`{"loyaltyCode":"PAW10"}`) | Từ chối `400` | `{"error":"Mã ưu đãi PAW10 chỉ áp dụng cho đơn từ 2 đêm trở lên."}` | 400 | PASS |
| V3-05 | Từ chối mã ưu đãi không hợp lệ | `PATCH /api/stays/3/complete` (`{"loyaltyCode":"VIP50"}`) | Từ chối `400` | `{"error":"Mã ưu đãi không hợp lệ. Chỉ hỗ trợ mã PAW10."}` | 400 | PASS |
| V3-06 | Hoàn tất đơn `CANCELLED` (#4) | `PATCH /api/stays/4/complete` (`{}`) | Từ chối `409` | `{"error":"Chỉ có thể hoàn tất đơn đang ở trạng thái BOOKED (trạng thái hiện tại: CANCELLED)."}` | 409 | PASS |
| V3-07 | Hoàn tất lại đơn `COMPLETED` (#2) | `PATCH /api/stays/2/complete` (`{}`) | Từ chối `409` | `{"error":"Chỉ có thể hoàn tất đơn đang ở trạng thái BOOKED (trạng thái hiện tại: COMPLETED)."}` | 409 | PASS |
| V3-08 | Hoàn tất đơn không tồn tại | `PATCH /api/stays/999/complete` (`{}`) | Từ chối `404` | `{"error":"Không tìm thấy đơn lưu trú #999."}` | 404 | PASS |
| V3-09 | Huỷ đơn sau khi đã `COMPLETED` (#2) | `PATCH /api/stays/2/cancel` | Từ chối `409` | `{"error":"Chỉ có thể huỷ đơn đang ở trạng thái BOOKED (trạng thái hiện tại: COMPLETED)."}` | 409 | PASS |
| V3-10 | Đổi lịch đơn sau khi đã `COMPLETED` (#2) | `PATCH /api/stays/2/reschedule` (`2026-12-28`) | Từ chối `409` | `{"error":"Chỉ có thể đổi lịch cho đơn đang ở trạng thái BOOKED (trạng thái hiện tại: COMPLETED)."}` | 409 | PASS |
| V3-11 | Báo cáo ngày `2026-12-26` | `GET /api/reports/daily?date=2026-12-26` | `SMALL` 4/0, `LARGE` 0/4, doanh thu `0` | `SMALL`: used 4 / avail 0; `LARGE`: used 0 / avail 4; `netRevenue=0` | 200 | PASS |
| V3-12 | Báo cáo ngày `2026-12-24` (#2 Bong) | `GET /api/reports/daily?date=2026-12-24` | `completed=1`, `gross=600000`, `fee=90000`, `disc=60000`, `net=630000` | Khớp hoàn toàn 5 chỉ số (`netRevenue=630000`) | 200 | PASS |
| V3-13 | Báo cáo ngày `2026-12-15` (#5 Max) | `GET /api/reports/daily?date=2026-12-15` | `completed=1`, `netRevenue=500000` | `completedCount=1`, `netRevenue=500000` | 200 | PASS |
| V3-14 | Báo cáo ngày `2026-12-29` (`RichPet`) | `GET /api/reports/daily?date=2026-12-29` | `SMALL` 0/4, `LARGE` 0/4 (`COMPLETED` không tính công suất), `net=1400000` | `SMALL=0/4`, `LARGE=0/4`, `completedCount=1`, `netRevenue=1400000` | 200 | PASS |
| V3-15 | Báo cáo ngày trống dữ liệu (`2026-12-31`) | `GET /api/reports/daily?date=2026-12-31` | Toàn bộ chỉ số trả `0`, không `null` | `completedCount=0, grossRevenue=0, totalFee=0, totalDiscount=0, netRevenue=0` | 200 | PASS |
| V3-16 | Báo cáo thiếu tham số `date` | `GET /api/reports/daily` | Từ chối `400` | `{"error":"Ngày báo cáo không được để trống."}` | 400 | PASS |
| V3-17 | Báo cáo sai định dạng ngày | `GET /api/reports/daily?date=26-12-2026` | Từ chối `400` | `{"error":"Ngày báo cáo phải đúng định dạng YYYY-MM-DD."}` | 400 | PASS |
| V3-18 | Báo cáo ngày không tồn tại | `GET /api/reports/daily?date=2026-02-31` | Từ chối `400` | `{"error":"Ngày báo cáo không phải là ngày hợp lệ trên lịch."}` | 400 | PASS |

```text
=== ĐỐI CHIẾU TRUY VẤN MYSQL THỰC TẾ CUỐI KỊCH BẢN VẤN ĐỀ 3 ===
mysql> SELECT id, pet_name, kennel_type, check_in_date, nights, total_price, status, reschedule_count, total_fee, discount, final_amount FROM stays ORDER BY id;
+----+----------+-------------+---------------+--------+-------------+-----------+------------------+-----------+----------+--------------+
| id | pet_name | kennel_type | check_in_date | nights | total_price | status    | reschedule_count | total_fee | discount | final_amount |
+----+----------+-------------+---------------+--------+-------------+-----------+------------------+-----------+----------+--------------+
|  1 | Milo     | SMALL       | 2026-12-25    |      2 |      400000 | COMPLETED |                0 |         0 |        0 |       400000 |
|  2 | Bong     | SMALL       | 2026-12-24    |      3 |      600000 | COMPLETED |                1 |     90000 |    60000 |       630000 |
|  3 | Lucky    | LARGE       | 2026-12-20    |      2 |      500000 | BOOKED    |                0 |         0 |        0 |         NULL |
|  4 | Kiki     | SMALL       | 2026-12-28    |      1 |      200000 | CANCELLED |                0 |         0 |        0 |         NULL |
|  5 | Max      | LARGE       | 2026-12-15    |      2 |      500000 | COMPLETED |                0 |         0 |        0 |       500000 |
|  6 | Su       | SMALL       | 2026-12-26    |      1 |      200000 | BOOKED    |                0 |         0 |        0 |         NULL |
|  7 | Bi       | SMALL       | 2026-12-26    |      1 |      200000 | BOOKED    |                0 |         0 |        0 |         NULL |
|  8 | Na       | SMALL       | 2026-12-26    |      1 |      200000 | BOOKED    |                0 |         0 |        0 |         NULL |
|  9 | Xoai     | SMALL       | 2026-12-26    |      1 |      200000 | BOOKED    |                0 |         0 |        0 |         NULL |
| 10 | RichPet  | LARGE       | 2026-12-29    |      6 |     1500000 | COMPLETED |                0 |         0 |   100000 |      1400000 |
+----+----------+-------------+---------------+--------+-------------+-----------+------------------+-----------+----------+--------------+

mysql> SELECT check_in_date, COUNT(*) AS completed_count, SUM(total_price) AS gross, SUM(total_fee) AS fees, SUM(discount) AS discounts, SUM(final_amount) AS net FROM stays WHERE status = 'COMPLETED' GROUP BY check_in_date ORDER BY check_in_date;
+---------------+-----------------+---------+-------+-----------+---------+
| check_in_date | completed_count | gross   | fees  | discounts | net     |
+---------------+-----------------+---------+-------+-----------+---------+
| 2026-12-15    |               1 |  500000 |     0 |         0 |  500000 |
| 2026-12-24    |               1 |  600000 | 90000 |     60000 |  630000 |
| 2026-12-25    |               1 |  400000 |     0 |         0 |  400000 |
| 2026-12-29    |               1 | 1500000 |     0 |    100000 | 1400000 |
+---------------+-----------------+---------+-------+-----------+---------+
```

---

## 5. Phản biện mã agent – Vấn đề 4 (`sample-agent.diff`)

| STT | Vị trí / Đoạn mã lỗi | Hậu quả khi chạy thực tế | Cách sửa đúng |
|---|---|---|---|
| 1 | `StayService.cancelStay` (dòng 9–11 của `sample-agent.diff` xóa kiểm tra `stay.getStatus() != StayStatus.BOOKED`) | Cho phép huỷ lại đơn `CANCELLED` hoặc huỷ nhầm đơn đã thanh toán `COMPLETED` (làm mất doanh thu đơn #5 Max 500.000 VND khỏi báo cáo ngày `2026-12-15` thay vì trả HTTP 409) | Khôi phục kiểm tra `if (stay.getStatus() != StayStatus.BOOKED)` và ném `ApiException(HttpStatus.CONFLICT, ...)` trong transaction khóa bi quan |
| 2 | `StayService.rescheduleStay` (dòng 27–30 của `sample-agent.diff` gọi `countByCheckInDateAndStatus(newDate, StayStatus.BOOKED)` không lọc theo `kennelType`) | Gộp chung sức chứa `SMALL` và `LARGE`, chặn sai đơn `LARGE` khi `SMALL` đã đầy 4 chỗ (đơn #3 Lucky không thể đổi sang `2026-12-26` dù `LARGE` trống 4/4) | Đếm sức chứa theo đúng `(newDate, stay.getKennelType(), StayStatus.BOOKED)` kèm khóa đồng thời theo slot `(newDate, kennelType)` |
| 3 | `StayService.rescheduleStay` (dòng 32–35 của `sample-agent.diff` tính `daysBefore = ChronoUnit.DAYS.between(stay.getCheckInDate(), newDate)`) | Tính sai khoảng ngày báo trước (so ngày cũ với ngày mới thay vì `TODAY` với ngày nhận chuồng cũ), gây thất thu phí (Lucky 0 ngày bị tính 0 VND thay vì 150.000 VND) hoặc thu oan phí (Milo báo trước 5 ngày bị thu 60.000 VND thay vì 0 VND) | Tính `daysNotice = ChronoUnit.DAYS.between(clinicClock.today(), oldCheckInDate)`, chặn `daysNotice < 0` bằng HTTP 409, tính phí bằng `BigDecimal` `HALF_UP` |

### Phân tích chi tiết 3 lỗi nghiêm trọng trong `sample-agent.diff`

#### Lỗi 1: Xóa kiểm tra trạng thái `BOOKED` trong hàm huỷ đơn (`cancelStay`)
1. **Tên lỗi:** Bỏ qua kiểm tra trạng thái đơn trước khi chuyển sang `CANCELLED` (thiếu State Guard).
2. **Vị trí chính xác trong diff:** `backend/src/main/java/com/pawcare/service/StayService.java`, hàm `cancelStay(Long stayId)`, dòng 9–14 của `sample-agent.diff`.
3. **Trích đoạn code gây lỗi:**
```diff
-    if (stay.getStatus() != StayStatus.BOOKED) {
-      throw new ApiException(HttpStatus.CONFLICT, "Only BOOKED stays can be cancelled");
-    }
     stay.setStatus(StayStatus.CANCELLED);
     return stayRepository.save(stay);
```
4. **Phân tích nguyên nhân:** Patch đã xóa hoàn toàn khối `if (stay.getStatus() != StayStatus.BOOKED)` nên mọi trạng thái (`BOOKED`, `CANCELLED`, `COMPLETED`) đều bị ghi đè thành `CANCELLED` và trả về HTTP 200.
5. **Quy tắc nghiệp vụ bị vi phạm:**
   - Vấn đề 1 (Huỷ đơn lưu trú): Chỉ đơn `BOOKED` được phép huỷ; đơn `CANCELLED` hoặc `COMPLETED` phải bị từ chối bằng HTTP `409 Conflict`.
   - Vấn đề 3 (Sau khi hoàn tất): Đơn `COMPLETED` không còn được phép huỷ hay đổi lịch (HTTP `409`).
6. **Hậu quả thực tế:** Nhân viên lễ tân hoặc API gọi nhầm có thể huỷ đơn đã thu tiền hoàn tất (`COMPLETED`), làm biến mất doanh thu đã chốt khỏi báo cáo ngày và sai lệch sổ sách kế toán; đồng thời không chặn được thao tác huỷ lặp lại trên đơn đã huỷ (`CANCELLED`).
7. **Ví dụ đầu vào minh họa hậu quả:** Gọi `PATCH /api/stays/5/cancel` cho đơn mẫu #5 (`Max`, `LARGE`, `2026-12-15`, `500000`, trạng thái `COMPLETED`). Thay vì trả `409 Conflict`, mã lỗi chuyển đơn #5 thành `CANCELLED` với `200 OK`, khiến báo cáo doanh thu ngày `2026-12-15` bị tụt `netRevenue` từ `500.000 VND` xuống `0 VND`.
8. **Cách sửa đúng:** Giữ nguyên kiểm tra `stay.getStatus() != StayStatus.BOOKED` trước khi đổi trạng thái, bọc trong `@Transactional` kèm `findByIdForUpdate(id)` để chống race condition giữa huỷ và hoàn tất/đổi lịch đồng thời.
9. **Đoạn code sửa đề xuất:**
```java
@Transactional
public StayResponse cancelStayTransactional(Long id) {
  Stay stay = stayRepository.findByIdForUpdate(id)
      .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn lưu trú #" + id + "."));
  if (stay.getStatus() != StayStatus.BOOKED) {
    throw new ApiException(HttpStatus.CONFLICT, "Chỉ có thể huỷ đơn đang ở trạng thái BOOKED.");
  }
  stay.setStatus(StayStatus.CANCELLED);
  return StayResponse.from(stayRepository.save(stay));
}
```
10. **Cách kiểm thử để xác nhận đã sửa:** Gọi `PATCH /api/stays/4/cancel` (đơn `Kiki` đang `CANCELLED`) và `PATCH /api/stays/5/cancel` (đơn `Max` đang `COMPLETED`), xác nhận cả hai trả `409 Conflict` kèm JSON `{"error": "..."}` và trạng thái trong MySQL không bị thay đổi.

---

#### Lỗi 2: Kiểm tra sức chứa trong `rescheduleStay` gộp chung chuồng `SMALL` và `LARGE`
1. **Tên lỗi:** Đếm sức chứa ngày mới không phân tách theo loại chuồng (`kennelType`).
2. **Vị trí chính xác trong diff:** `backend/src/main/java/com/pawcare/service/StayService.java`, hàm `rescheduleStay(Long stayId, String rawNewDate)`, dòng 27–30 của `sample-agent.diff`.
3. **Trích đoạn code gây lỗi:**
```java
long usedCapacity = stayRepository.countByCheckInDateAndStatus(newDate, StayStatus.BOOKED);
if (usedCapacity >= MAX_CAPACITY_PER_TYPE) {
  throw new ApiException(HttpStatus.CONFLICT, "New date is at full capacity");
}
```
4. **Phân tích nguyên nhân:** Truy vấn `countByCheckInDateAndStatus(newDate, StayStatus.BOOKED)` đếm tất cả đơn `BOOKED` bất kể `SMALL` hay `LARGE`, rồi đem tổng đó so với `MAX_CAPACITY_PER_TYPE` (4). Ngoài ra còn không có cơ chế khóa slot `(newDate, kennelType)` nên dễ bị vượt ngưỡng khi nhiều request chạy song song.
5. **Quy tắc nghiệp vụ bị vi phạm:** Quy tắc sức chứa (Vấn đề 1 & Vấn đề 2): mỗi ngày tối đa 4 đơn `BOOKED` cho **cùng một loại chuồng**; `SMALL` (tối đa 4) và `LARGE` (tối đa 4) phải được tính **độc lập**.
6. **Hậu quả thực tế:** Khi 4 chuồng `SMALL` của một ngày đã kín chỗ nhưng 4 chuồng `LARGE` vẫn trống hoàn toàn, hệ thống từ chối sai toàn bộ yêu cầu đổi lịch chuồng `LARGE` sang ngày đó (gây mất khách hàng và báo đầy ảo).
7. **Ví dụ đầu vào minh họa hậu quả:** Với dữ liệu mẫu ban đầu, ngày `2026-12-26` đã có 4 đơn `SMALL` (`#6 Su`, `#7 Bi`, `#8 Na`, `#9 Xoai`) và `0` đơn `LARGE`. Khi gọi `PATCH /api/stays/3/reschedule` cho đơn #3 (`Lucky`, loại `LARGE`) sang `2026-12-26`, `countByCheckInDateAndStatus` trả về `4 >= 4` và từ chối bằng `409 Conflict` sai quy định dù chuồng `LARGE` ngày `2026-12-26` còn trống 4/4 chỗ.
8. **Cách sửa đúng:** Đếm số đơn `BOOKED` theo bộ 3 điều kiện `(newCheckInDate, stay.getKennelType(), StayStatus.BOOKED)` với khóa slot `(newCheckInDate, kennelType)` + `PESSIMISTIC_WRITE` trong `@Transactional`.
9. **Đoạn code sửa đề xuất:**
```java
int bookedCount = stayRepository
    .findBookedForUpdate(newCheckInDate, stay.getKennelType(), StayStatus.BOOKED)
    .size();
if (bookedCount >= KennelType.MAX_CAPACITY_PER_DAY) {
  throw new ApiException(HttpStatus.CONFLICT,
      "Ngày " + newCheckInDate + " đã đầy sức chứa cho loại " + stay.getKennelType() + ".");
}
```
10. **Cách kiểm thử để xác nhận đã sửa:** Trên dữ liệu mẫu (ngày `2026-12-26` có 4 `SMALL`, 0 `LARGE`), đổi lịch đơn #3 (`Lucky`, `LARGE`) sang `2026-12-26` -> phải trả `200 OK`; đổi lịch đơn #1 (`Milo`, `SMALL`) sang `2026-12-26` -> phải trả `409 Conflict`.

---

#### Lỗi 3: Tính sai mốc thời gian `daysBefore` khi tính phí đổi lịch trong `rescheduleStay`
1. **Tên lỗi:** Tính số ngày báo trước dựa trên khoảng cách giữa ngày cũ và ngày mới thay vì từ `TODAY` đến ngày nhận chuồng cũ.
2. **Vị trí chính xác trong diff:** `backend/src/main/java/com/pawcare/service/StayService.java`, hàm `rescheduleStay(Long stayId, String rawNewDate)`, dòng 32–35 của `sample-agent.diff` (cùng các thiếu sót liên quan ở dòng 16–42).
3. **Trích đoạn code gây lỗi:**
```java
long daysBefore = ChronoUnit.DAYS.between(stay.getCheckInDate(), newDate);
int fee = 0;
if (daysBefore == 0) fee = (int) Math.round(stay.getTotalPrice() * 0.30);
else if (daysBefore >= 1 && daysBefore <= 2) fee = (int) Math.round(stay.getTotalPrice() * 0.15);
```
4. **Phân tích nguyên nhân:**
   - Dùng `ChronoUnit.DAYS.between(stay.getCheckInDate(), newDate)` là sai hoàn toàn về mặt nghiệp vụ: công thức đúng phải tính từ `TODAY` (`PAWCARE_TODAY`) tới ngày nhận chuồng **cũ** (`stay.getCheckInDate()`).
   - Ngoài sai mốc tính, khi `newDate < oldCheckInDate` thì `daysBefore` âm nên rơi ra ngoài cả 2 nhánh `if` (`fee = 0`) dù khách đổi sát giờ; còn khi `newDate == oldCheckInDate` lại không bị chặn 400.
   - Bên cạnh đó, đoạn code dùng `Math.round(double)` dễ sai số dấu phẩy động thay vì `BigDecimal`, không chặn `daysNotice < 0` (HTTP 409), không chặn `newDate < TODAY` (HTTP 400), không bọc `@Transactional` và không lưu bảng `reschedule_logs` (dòng 41 trả cứng `List.of()`).
5. **Quy tắc nghiệp vụ bị vi phạm:** Vấn đề 2 (Điều kiện và Công thức tính phí đổi lịch): số ngày báo trước phải tính từ `TODAY` đến ngày nhận chuồng cũ (`>= 3` miễn phí, `1–2` ngày phí `15%`, `0` ngày phí `30%`, `< 0` ngày từ chối `409`), không tính dựa trên ngày mới, và phải lưu bền vững lịch sử đổi lịch trong cùng transaction.
6. **Hậu quả thực tế:** Hệ thống vừa gây thất thu phí đổi sát ngày, vừa thu phí oan khách hàng báo trước nhiều ngày, đồng thời mất hoàn toàn dấu vết lịch sử đổi lịch sau khi đổi.
7. **Ví dụ đầu vào minh họa hậu quả:** Với `TODAY = 2026-12-20`:
   - **Thất thu phí:** Đơn #3 (`Lucky`, `checkInDate = 2026-12-20`, `totalPrice = 500000`) đổi sang `2026-12-26`. Đúng quy tắc: `daysNotice = 2026-12-20 - 2026-12-20 = 0` ngày -> phí 30% = `150.000 VND`. Mã lỗi tính `2026-12-26 - 2026-12-20 = 6` ngày -> thu `0 VND` (thất thu `150.000 VND`).
   - **Thu phí oan:** Đơn #1 (`Milo`, `checkInDate = 2026-12-25`, `totalPrice = 400000`) đổi sang `2026-12-26`. Đúng quy tắc: `daysNotice = 2026-12-25 - 2026-12-20 = 5` ngày (`>= 3`) -> miễn phí `0 VND`. Mã lỗi tính `2026-12-26 - 2026-12-25 = 1` ngày -> thu oan 15% = `60.000 VND`.
8. **Cách sửa đúng:** Lấy `today` từ `ClinicClock` (`PAWCARE_TODAY`), kiểm tra `newCheckInDate >= today` và `!= oldCheckInDate` (400), tính `daysNotice = ChronoUnit.DAYS.between(today, oldCheckInDate)` (nếu `< 0` trả 409), tính phí bằng `BigDecimal` với `RoundingMode.HALF_UP`, lưu cập nhật `stays` và thêm bản ghi `reschedule_logs` trong cùng `@Transactional`.
9. **Đoạn code sửa đề xuất:**
```java
long daysNotice = ChronoUnit.DAYS.between(today, oldCheckInDate);
if (daysNotice < 0) {
  throw new ApiException(HttpStatus.CONFLICT, "Không thể đổi lịch vì đơn đã quá ngày nhận chuồng.");
}
int fee = 0;
if (daysNotice == 0) {
  fee = BigDecimal.valueOf(stay.getTotalPrice())
      .multiply(new BigDecimal("0.30")).setScale(0, RoundingMode.HALF_UP).intValueExact();
} else if (daysNotice <= 2) {
  fee = BigDecimal.valueOf(stay.getTotalPrice())
      .multiply(new BigDecimal("0.15")).setScale(0, RoundingMode.HALF_UP).intValueExact();
}
```
10. **Cách kiểm thử để xác nhận đã sửa:** Với `TODAY = 2026-12-20`: đổi đơn #1 (`Milo`, `2026-12-25` -> `2026-12-27`) trả `fee = 0`; đổi đơn #2 (`Bong`, `2026-12-22` -> `2026-12-24`) trả `fee = 90000`; đổi đơn #3 (`Lucky`, `2026-12-20` -> `2026-12-26`) trả `fee = 150000`, đồng thời kiểm tra `GET /api/stays/{id}/history` và bảng `reschedule_logs` trong MySQL có bản ghi khớp.

---

## 6. Rà soát thay đổi, Build React & Lịch sử Git

### 6.1. Kết quả kiểm thử tự động & Build Backend / Frontend
```text
# 1. Backend: gradle build (bao gồm Unit tests + WebMvc tests + PawCareMysqlIntegrationTest với MySQL 26.7.0 cổng 3307)
BUILD SUCCESSFUL in 42s (7 actionable tasks)
- DateValidatorTest: 3/3 PASS (0 failures, 0 errors, 0 skipped)
- StayServiceIssue1Test: 4/4 PASS
- StayServiceIssue2Test: 4/4 PASS
- StayServiceIssue3Test: 3/3 PASS
- ReportServiceTest: 2/2 PASS
- StayControllerIssue1WebMvcTest: 3/3 PASS
- StayControllerIssue2WebMvcTest: 1/1 PASS
- Issue3WebMvcTest: 1/1 PASS
- PawCareMysqlIntegrationTest: 4/4 PASS (bao gồm kiểm thử đồng thời 6 luồng -> đúng 4 HTTP 201 và 2 HTTP 409)
Tổng JUnit/Integration test: 25/25 PASS (0 FAIL, 0 SKIPPED).

# 2. Frontend: npm run build (tại pawcare-clinic/frontend)
vite v5.4.21 building for production...
✓ 43 modules transformed.
dist/index.html                   0.43 kB │ gzip:  0.32 kB
dist/assets/index-guHI5RtS.css    8.44 kB │ gzip:  2.40 kB
dist/assets/index-SFPfGqZb.js   167.59 kB │ gzip: 52.48 kB
✓ built in 605ms
```

### 6.2. Kết quả kiểm thử giao diện trực tiếp trên trình duyệt Chrome (E2E)
*Lưu ý môi trường: Do Chrome cá nhân của máy chưa bật `DevToolsActivePort`, kiểm thử giao diện được thực hiện trực tiếp qua phiên Google Chrome headless cách ly kết nối Chrome DevTools Protocol (CDP) tới `http://127.0.0.1:5173/` (Vite proxy sang Spring Boot `8080` + MySQL `3307`).*

| ID | Kịch bản kiểm thử trên trình duyệt Chrome | Kết quả thực tế | PASS/FAIL |
|---|---|---|---|
| UI-01 | Tải trang ban đầu | Hiển thị `20/12/2026 (2026-12-20)`, `Backend API sẵn sàng`, 9 dòng `#1..#9` | PASS |
| UI-02 | Tìm kiếm `" milo "` & Đặt lại | Chỉ hiển thị `#1 Milo` sau tìm kiếm; nút Đặt lại khôi phục 9 dòng | PASS |
| UI-03 | Lọc `BOOKED` / `CANCELLED` / `COMPLETED` | `BOOKED=7`, `CANCELLED=Kiki`, `COMPLETED=Max` | PASS |
| UI-04a | Tạo đơn thiếu tên thú cưng | Hiện `.banner.err`: `Tên thú cưng không được để trống.` (HTTP 400) | PASS |
| UI-04b | Tạo đơn `#10 Coco` (`SMALL`, `2026-12-24`, 2 đêm) | Hiện dòng `#10 Coco` với `400.000 ₫` (HTTP 201) | PASS |
| UI-05 | Đổi lịch `#2 Bong` sang `2026-12-24` | Modal hiện phí `90.000 ₫`, tổng phí `90.000 ₫`, lịch sử `22/12 -> 24/12` | PASS |
| UI-06 | Mở modal `Lịch sử` trên `#2 Bong` | Hiển thị `Lần 1 (#1) · 22/12/2026 · 24/12/2026 · 2 ngày · 90.000 ₫ · 20/12/2026` | PASS |
| UI-07 | Tải lại trang (F5 / `Page.reload`) | Dữ liệu MySQL còn nguyên: `#2 Bong`, `24/12/2026`, `90.000 ₫`, `1 / 2` | PASS |
| UI-08 | Hoàn tất `#2 Bong`: thử mã sai `VIP99` -> nhập `PAW10` | Báo lỗi 400 cho `VIP99`; áp dụng `PAW10` giảm `60.000 ₫` -> `COMPLETED`, thực thu `630.000 ₫` | PASS |
| UI-09 | Huỷ `#10 Coco` qua modal xác nhận | Chuyển trạng thái `CANCELLED · Đã huỷ`, vẫn giữ dòng `#10` trong bảng | PASS |
| UI-10 | Báo cáo ngày trên UI (`2026-12-26`, `2026-12-24`, `2026-12-29`) | `26`: `SMALL 4/4 (trống 0)`, `LARGE 0/4 (trống 4)`, thu `0 ₫`; `24`: `600k/90k/60k/630k`; `29`: `0` | PASS |
| UI-11 | Kiểm tra Console & Runtime JS errors | `runtimeExceptions=0`, `consoleErrors=0` | PASS |

**Ảnh chụp bằng chứng thực tế trên trình duyệt:**
- Giao diện Dashboard ban đầu (9 đơn mẫu): [01-dashboard-initial.png](docs/evidence/01-dashboard-initial.png)
- Modal đổi lịch & bảng lịch sử đơn `#2 Bong`: [02-reschedule-history.png](docs/evidence/02-reschedule-history.png)
- Hoàn tất đơn `#2 Bong` với `PAW10` & huỷ đơn `#10 Coco`: [03-completed-and-daily-report.png](docs/evidence/03-completed-and-daily-report.png)

### 6.3. Rà soát Git diff, bảo mật và lịch sử commit
```text
# Danh sách commit trước commit bàn giao cuối (sẽ cộng thêm commit finalize cuối cùng):
be3372f test: add and verify PawCare business rule coverage
6555d91 docs: analyze three critical defects in sample agent diff
5e69a13 feat: integrate React dashboard with PawCare REST APIs
463b6f2 feat: implement checkout loyalty discounts and daily reports
5657553 feat: implement rescheduling fees and persistent history
9a2245b feat: implement stay management search creation and cancellation
c474fbb docs: define agent rules requirements and implementation plan
dc5efa5 chore: initial PawCare starter kit

# Rà soát phạm vi & bảo mật (từ commit gốc dc5efa5 đến be3372f):
- 63 files changed, 5664 insertions(+), 188 deletions(-)
- git diff dc5efa5 -- sample-agent.diff -> 0 thay đổi (sample-agent.diff nguyên vẹn 100%)
- Lịch sử đường dẫn toàn bộ commit: 0 tệp .env, 0 tệp trong build/, .gradle/, node_modules/, dist/
```

### 6.4. Hạn chế và lưu ý môi trường
- Máy cục bộ đang chạy một instance MySQL trên cổng `3306` có mật khẩu riêng; để tuân thủ tuyệt đối quy tắc không đọc `.env` và không đụng dữ liệu người dùng, toàn bộ quá trình chạy thật và kiểm thử tích hợp được thực hiện trên instance MySQL Community Server `26.7.0` cách ly ở cổng `3307`. Khi chạy bằng `.env` cá nhân ở cổng `3306`, chỉ cần nạp `pawcare-clinic/database/init.sql` vào DB cấu hình của máy.
- Thông tin cá nhân sinh viên (`Họ và tên`, `Lớp`, `Link repository GitHub`) được giữ trống để người nộp bài tự điền chính xác trước khi đẩy lên GitHub.