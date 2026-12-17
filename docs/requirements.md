# Đặc tả Yêu cầu Hệ thống PawCare Clinic (`docs/requirements.md`)

## 1. Bối cảnh bài toán

Trung tâm Thú y và Lưu trú Thú cưng **PawCare Clinic** cần xây dựng ứng dụng nội bộ `pawcare-clinic` quản lý lịch lưu trú thú cưng trên nền tảng:
- **Backend:** Java 17 + Spring Boot 3 + Gradle (`localhost:8080`)
- **Database:** MySQL 8+ (`pawcare_db`, khởi tạo từ `database/init.sql` với 9 đơn mẫu)
- **Frontend:** React + Vite (`localhost:5173`)
- **Mốc ngày hệ thống mặc định:** `TODAY = 2026-12-20` (đọc từ `PAWCARE_TODAY`).

---

## 2. Yêu cầu chức năng & Quy tắc nghiệp vụ

### Vấn đề 1 — Quản lý đơn lưu trú cốt lõi
1. **Xem danh sách, tìm kiếm và lọc đơn (`GET /api/stays`)**:
   - Lấy toàn bộ đơn từ MySQL, sắp xếp tăng dần theo `id`.
   - Hỗ trợ query `petName`: cắt khoảng trắng thừa hai đầu (`trim()`), tìm gần đúng (`substring`), không phân biệt hoa/thường (ví dụ `" milo "` và `"MIL"` phải trả về đơn `Milo`).
   - Hỗ trợ query `status`: lọc chính xác theo `BOOKED`, `CANCELLED`, `COMPLETED`. Nếu rỗng/không truyền thì lấy mọi trạng thái.
   - Cho phép kết hợp đồng thời `petName` và `status`.
   - Nếu `status` không thuộc `{BOOKED, CANCELLED, COMPLETED}` -> trả **HTTP 400** `{"error": "..."}`.

2. **Tạo đơn lưu trú mới (`POST /api/stays`)**:
   - Đầu vào: `petName`, `ownerName`, `kennelType` (hỗ trợ alias `cageType`), `checkInDate`, `nights`.
   - Giá phòng: `SMALL = 200000` VND/đêm; `LARGE = 250000` VND/đêm.
   - Validation (vi phạm trả **HTTP 400**):
     - `petName`, `ownerName`: không `null`, không rỗng, không chỉ chứa khoảng trắng; độ dài sau `trim` tối đa 100 ký tự.
     - `kennelType`: chỉ nhận `SMALL` hoặc `LARGE` (không phân biệt khoảng trắng hai đầu, chuẩn hóa chữ hoa).
     - `checkInDate`: đúng định dạng `YYYY-MM-DD`, ngày tồn tại trên lịch Gregorian (từ chối `2026-02-31`, `2026-02-29`), và `checkInDate >= TODAY`.
     - `nights`: số nguyên từ `1` đến `30`. Từ chối `null`, `0`, số âm, `> 30` hoặc số thập phân (ví dụ `1.5`).
   - Sức chứa (vi phạm trả **HTTP 409**):
     - Mỗi ngày `checkInDate` tối đa **4 đơn `BOOKED`** cho mỗi loại chuồng (`SMALL` riêng, `LARGE` riêng).
     - Không tính đơn `CANCELLED` hoặc `COMPLETED`.
   - Tự tính và lưu:
     - `totalPrice = pricePerNight * nights`
     - `status = BOOKED`, `rescheduleCount = 0`, `totalFee = 0`, `discount = 0`, `finalAmount = null`.
   - Trả **HTTP 201 Created** kèm thông tin đơn vừa tạo.

3. **Huỷ đơn lưu trú (`PATCH /api/stays/{id}/cancel`)**:
   - Không tìm thấy `id` -> **HTTP 404**.
   - Chỉ đơn `BOOKED` được huỷ; `CANCELLED` hoặc `COMPLETED` -> **HTTP 409**.
   - **Không xóa** bản ghi khỏi MySQL, chỉ chuyển `status = CANCELLED`.
   - Trả **HTTP 200 OK** kèm đơn đã cập nhật.

---

### Vấn đề 2 — Đổi ngày nhận chuồng có tính phí & Lưu lịch sử đổi lịch
1. **Điều kiện đổi lịch (`PATCH /api/stays/{id}/reschedule`)**:
   - Không tìm thấy `id` -> **HTTP 404**.
   - `newCheckInDate` (alias `newDate` / `checkInDate`): đúng `YYYY-MM-DD`, tồn tại trên lịch, `>= TODAY`, và khác ngày nhận chuồng hiện tại của đơn -> vi phạm trả **HTTP 400**.
   - Chỉ đổi đơn có `status == BOOKED`; `CANCELLED` hoặc `COMPLETED` -> **HTTP 409**.
   - Tối đa **2 lần đổi** (`rescheduleCount < 2`); lần thứ 3 trả **HTTP 409**.
   - Kiểm tra `daysNotice = ChronoUnit.DAYS.between(TODAY, oldCheckInDate)`: nếu `daysNotice < 0` (đơn đã quá ngày nhận chuồng cũ) -> **HTTP 409**.
   - Kiểm tra sức chứa của `newCheckInDate` theo đúng `kennelType` của đơn: nếu đã có `>= 4` đơn `BOOKED` cùng loại -> **HTTP 409**.

2. **Công thức phí đổi lịch**:
   - Tính `daysNotice` từ `TODAY` đến **ngày nhận chuồng CŨ** (trước khi cập nhật):
     - `daysNotice >= 3`: `fee = 0`
     - `daysNotice == 1` hoặc `daysNotice == 2`: `fee = round(totalPrice * 15%)`
     - `daysNotice == 0`: `fee = round(totalPrice * 30%)`
   - Làm tròn số nguyên theo chuẩn `HALF_UP`. Không tính phí trên `newCheckInDate` và không tính phần trăm trên `totalFee` tích lũy.

3. **Cập nhật bền vững & Phản hồi**:
   - Thực hiện trong cùng một `@Transactional`: cập nhật `checkInDate = newCheckInDate`, `rescheduleCount += 1`, `totalFee += fee` (giữ nguyên `totalPrice`), và thêm 1 dòng vào bảng `reschedule_logs` (`stay_id`, `old_check_in_date`, `new_check_in_date`, `days_notice`, `fee`, `performed_date = TODAY`).
   - Nếu có bất kỳ lỗi nào, toàn bộ transaction phải rollback, không làm thay đổi `stays` hay `reschedule_logs`.
   - Response `200 OK` gồm: `{"stay": {...}, "fee": <int>, "history": [...]}`.
   - Có API riêng `GET /api/stays/{id}/history` trả danh sách lịch sử đổi lịch theo thứ tự thực hiện tăng dần (**HTTP 404** nếu không tồn tại đơn).

---

### Vấn đề 3 — Hoàn tất đơn (mã ưu đãi) & Báo cáo ngày
1. **Hoàn tất đơn (`PATCH /api/stays/{id}/complete`)**:
   - Không tìm thấy `id` -> **HTTP 404**.
   - Chỉ hoàn tất đơn `BOOKED`; `CANCELLED` hoặc `COMPLETED` -> **HTTP 409**.
   - Không tự thêm điều kiện chặn theo ngày trả chuồng.
   - Nhận `loyaltyCode` tùy chọn:
     - Không nhập / rỗng: `discount = 0`.
     - `"PAW10"` (sau khi `trim()`): yêu cầu `nights >= 2`, giảm `min(round(totalPrice * 10%), 100000)`. Nếu `nights < 2` -> **HTTP 400**.
     - Mã khác không hợp lệ -> **HTTP 400**.
   - Tính `finalAmount = totalPrice + totalFee - discount`.
   - Lưu bền vững `discount`, `finalAmount`, `status = COMPLETED` và trả **HTTP 200 OK**.
   - Sau khi `COMPLETED`, mọi thao tác huỷ/đổi lịch/hoàn tất lại đều trả **HTTP 409**.

2. **Báo cáo công suất và doanh thu theo ngày (`GET /api/reports/daily?date=YYYY-MM-DD`)**:
   - Thiếu `date`, sai định dạng `YYYY-MM-DD` hoặc ngày không tồn tại -> **HTTP 400**.
   - Công suất (đếm đơn `BOOKED` có `checkInDate == date`):
     - `SMALL`: `total = 4`, `used`, `available = 4 - used`.
     - `LARGE`: `total = 4`, `used`, `available = 4 - used`.
   - Doanh thu (tính trên các đơn `COMPLETED` có `checkInDate == date`):
     - `completedCount`
     - `grossRevenue`: tổng `totalPrice`
     - `totalFee`: tổng `totalFee`
     - `totalDiscount`: tổng `discount`
     - `netRevenue`: tổng `finalAmount`
   - Nếu ngày đó không có đơn phù hợp, trả đầy đủ các chỉ số bằng `0` (không trả `null`).

---

### Vấn đề 4 — Phản biện `sample-agent.diff`
- Đọc trực tiếp tệp `sample-agent.diff` (tuyệt đối không sửa và không áp dụng vào source).
- Xác định chính xác 3 lỗi nghiêm trọng về nghiệp vụ, nêu vị trí, trích đoạn mã, nguyên nhân, quy tắc vi phạm, hậu quả, ví dụ minh họa, cách sửa, đoạn mã sửa và cách kiểm thử vào `submission.md`.

---

## 3. Ma trận chuyển trạng thái đơn

| Trạng thái hiện tại | Tạo mới | Huỷ đơn (`cancel`) | Đổi lịch (`reschedule`) | Hoàn tất (`complete`) |
|---|---|---|---|---|
| (Chưa có) | -> `BOOKED` (201) | - | - | - |
| `BOOKED` | - | -> `CANCELLED` (200) | -> `BOOKED` (200, tối đa 2 lần) | -> `COMPLETED` (200) |
| `CANCELLED` | - | Lỗi 409 | Lỗi 409 | Lỗi 409 |
| `COMPLETED` | - | Lỗi 409 | Lỗi 409 | Lỗi 409 |

---

## 4. Bảng mã lỗi HTTP

| HTTP Status | Ý nghĩa | Tình huống áp dụng |
|---|---|---|
| `200 OK` | Thành công | Danh sách đơn, huỷ đơn, đổi lịch, lịch sử đổi lịch, hoàn tất đơn, báo cáo ngày, `/api/health` |
| `201 Created` | Tạo thành công | `POST /api/stays` |
| `400 Bad Request` | Dữ liệu không hợp lệ | Tên rỗng/chỉ khoảng trắng, loại chuồng sai, `nights` <= 0 / > 30 / thập phân, ngày sai định dạng / không tồn tại (`2026-02-31`) / trước `TODAY`, ngày đổi lịch trùng ngày cũ, `status` filter sai, thiếu/sai `date` báo cáo, `loyaltyCode` sai hoặc `PAW10` cho đơn 1 đêm |
| `404 Not Found` | Không tìm thấy | `id` đơn không tồn tại khi huỷ, đổi lịch, xem lịch sử, hoàn tất |
| `409 Conflict` | Xung đột trạng thái / giới hạn | Đầy 4 chỗ `BOOKED` cùng ngày & loại chuồng, huỷ/đổi lịch/hoàn tất đơn `CANCELLED` hoặc `COMPLETED`, đổi lịch lần thứ 3, đổi lịch đơn đã quá `TODAY` (`daysNotice < 0`) |

---

## 5. Acceptance Criteria (Tiêu chí nghiệm thu)

- Toàn bộ dữ liệu nghiệp vụ đọc/ghi bền vững qua MySQL, không mock hay lưu `localStorage`.
- 9 đơn mẫu gốc được giữ nguyên vẹn khi khởi tạo DB.
- Mọi ca thành công và lỗi biên của Vấn đề 1, 2, 3 hoạt động đúng qua API và trực tiếp trên giao diện React (tiếng Việt có dấu, responsive, không lỗi console).
- Xử lý đồng thời khi đặt/đổi vào cùng ngày và loại chuồng không cho phép vượt quá 4 đơn `BOOKED`.
- `npm run build` và `gradle test` / `gradle build` đều thành công.

---

## 6. Phạm vi thực hiện & Không thực hiện

- **Trong phạm vi:** Toàn bộ 10 chức năng UI + REST API + MySQL cho Vấn đề 1, 2, 3; phản biện 3 lỗi `sample-agent.diff` (Vấn đề 4); tài liệu quy trình AI-Driven, kiểm thử tự động & thực tế, hoàn thiện `submission.md` và `README.md`.
- **Ngoài phạm vi:** Xác thực đăng nhập/phân quyền người dùng, thanh toán cổng trực tuyến, quản lý nhiều chi nhánh, sửa `sample-agent.diff`, thêm tính năng dư thừa không nằm trong đề thi.

---

## 7. Giả định kỹ thuật cần thiết

1. **Đơn mẫu #5 (`Max`, `LARGE`, `2026-12-15`, `2` đêm, `500000`, `COMPLETED`):** Khi mở rộng schema bổ sung `final_amount`, `init.sql`, `migration.sql` và `DataIntegrityInitializer` tự động gán `final_amount = total_price + total_fee - discount` (`500000`) cho đơn `COMPLETED` có `final_amount IS NULL`, đảm bảo báo cáo ngày `2026-12-15` cho `netRevenue = 500000` nhất quán.
2. **Định dạng `loyaltyCode`:** Khoảng trắng thừa hai đầu được cắt (`trim()`), chấp nhận chính xác `"PAW10"` (case-sensitive đúng theo đặc tả đề bài; các chuỗi khác như `"INVALID"` hoặc rỗng không phải `"PAW10"` khi có truyền sẽ bị từ chối với HTTP 400 nếu không rỗng).
3. **Alias đầu vào JSON:** Để tương thích linh hoạt với client/script kiểm thử, `CreateStayRequest` chấp nhận `kennelType` (và alias `cageType`), `RescheduleRequest` chấp nhận `newCheckInDate` (và alias `newDate`, `checkInDate`).
