# PHIẾU NỘP BÀI – HACKATHON 01 (150 PHÚT)

- **Mã đề:** 01
- **Họ và tên:**
- **Lớp:**
- **Link repository GitHub:**
- **Hệ điều hành:** (Windows / macOS)
- **Phiên bản Java, Gradle, Node:**

---

## 1. Tóm tắt quy trình AI-Driven & Tài liệu trong repository
Liệt kê đường dẫn các tệp quy ước, phân tích/đặc tả và kế hoạch bạn đã tạo trong repository:

```text
(Ghi ngắn gọn tại đây)
```

---

## 2. Bằng chứng chạy thật – Vấn đề 1 (Quản lý đơn cốt lõi: Danh sách, Lọc, Tạo đơn, Huỷ đơn)
Dán đầu vào và kết quả chạy thực tế (cả ca thành công lẫn ca lỗi biên như tìm `" milo "`, trạng thái sai, đầy 4 chuồng, huỷ đơn đã huỷ):

```text
(Dán kết quả tại đây)
```

---

## 3. Bằng chứng chạy thật – Vấn đề 2 (Đổi ngày nhận chuồng & Lịch sử đổi lịch)
Dán đầu vào và kết quả chạy thực tế (phí 0%, phí 15%, phí 30%, chặn lần 3, chặn đầy 4 chỗ cùng loại, lịch sử đổi):

```text
(Dán kết quả tại đây)
```

---

## 4. Bằng chứng chạy thật – Vấn đề 3 (Hoàn tất đơn với PAW10 & Báo cáo theo ngày)
Dán đầu vào và kết quả chạy thực tế (hoàn tất đơn #2 có PAW10, từ chối mã sai/đơn 1 đêm, báo cáo ngày 2026-12-29 & 2026-12-26):

```text
(Dán kết quả tại đây)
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
Dán kết quả `git log --oneline`, `git diff --stat` (hoặc `git log --stat -n 3`), `git status` và kết quả `npm run build` ở `frontend/`:

```text
(Dán kết quả tại đây)
```