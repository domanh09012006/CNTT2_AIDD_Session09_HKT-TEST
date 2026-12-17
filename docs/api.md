# Đặc tả API Hệ thống PawCare Clinic (`docs/api.md`)

Base URL phát triển: `http://localhost:8080/api` (qua Vite proxy tại `http://localhost:5173/api`).

Định dạng lỗi chuẩn cho tất cả API (`400`, `404`, `409`, `405`, `500`):
```json
{
  "error": "Thông báo lỗi rõ ràng bằng tiếng Việt"
}
```

---

## 1. Kiểm tra sức khỏe hệ thống

### `GET /api/health`
- **Mô tả:** Kiểm tra trạng thái Backend và ngày hệ thống `TODAY` cấu hình từ `PAWCARE_TODAY`.
- **Response `200 OK`:**
```json
{
  "ok": true,
  "today": "2026-12-20"
}
```

---

## 2. Danh sách, tìm kiếm và lọc đơn lưu trú

### `GET /api/stays`
- **Query parameters (tùy chọn):**
  - `petName`: chuỗi tìm kiếm gần đúng theo tên thú cưng (tự động cắt khoảng trắng hai đầu, không phân biệt hoa/thường).
  - `status`: `BOOKED` | `CANCELLED` | `COMPLETED` (chuỗi rỗng tương đương không lọc).
- **Sắp xếp:** Mặc định tăng dần theo `id`.
- **Response `200 OK`:**
```json
[
  {
    "id": 1,
    "petName": "Milo",
    "ownerName": "Nguyen Minh Anh",
    "kennelType": "SMALL",
    "checkInDate": "2026-12-25",
    "nights": 2,
    "totalPrice": 400000,
    "status": "BOOKED",
    "rescheduleCount": 0,
    "totalFee": 0,
    "discount": 0,
    "finalAmount": null
  }
]
```
- **Response `400 Bad Request`:** Khi `status` không thuộc `{BOOKED, CANCELLED, COMPLETED}`.
```json
{
  "error": "Trạng thái không hợp lệ. Chỉ chấp nhận BOOKED, CANCELLED hoặc COMPLETED."
}
```

---

## 3. Tạo đơn lưu trú mới

### `POST /api/stays`
- **Request Body:**
```json
{
  "petName": "Biscuit",
  "ownerName": "Le Hoang Nam",
  "kennelType": "SMALL",
  "checkInDate": "2026-12-24",
  "nights": 2
}
```
*(Ghi chú: hỗ trợ alias `"cageType"` thay cho `"kennelType"`.)*
- **Response `201 Created`:**
```json
{
  "id": 10,
  "petName": "Biscuit",
  "ownerName": "Le Hoang Nam",
  "kennelType": "SMALL",
  "checkInDate": "2026-12-24",
  "nights": 2,
  "totalPrice": 400000,
  "status": "BOOKED",
  "rescheduleCount": 0,
  "totalFee": 0,
  "discount": 0,
  "finalAmount": null
}
```
- **Lỗi biên:**
  - `400 Bad Request`: tên thú cưng/chủ nuôi rỗng, `kennelType` sai, `checkInDate` sai định dạng / không tồn tại (`2026-02-31`) / nhỏ hơn `TODAY`, `nights` ngoài `1..30` hoặc là số thập phân (`1.5`).
  - `409 Conflict`: ngày `checkInDate` đã có đủ 4 đơn `BOOKED` cho cùng `kennelType`.

---

## 4. Huỷ đơn lưu trú

### `PATCH /api/stays/{id}/cancel`
- **Path variable:** `id` (số nguyên dương).
- **Response `200 OK`:** Trả đối tượng đơn lưu trú với `"status": "CANCELLED"` (bản ghi vẫn giữ nguyên trong MySQL).
- **Lỗi biên:**
  - `404 Not Found`: Không tìm thấy đơn theo `id`.
  - `409 Conflict`: Đơn đang ở trạng thái `CANCELLED` hoặc `COMPLETED`.

---

## 5. Đổi ngày nhận chuồng

### `PATCH /api/stays/{id}/reschedule`
- **Request Body:**
```json
{
  "newCheckInDate": "2026-12-24"
}
```
*(Ghi chú: hỗ trợ alias `"newDate"` hoặc `"checkInDate"`.)*
- **Response `200 OK`:**
```json
{
  "stay": {
    "id": 2,
    "petName": "Bong",
    "ownerName": "Tran Quoc Bao",
    "kennelType": "SMALL",
    "checkInDate": "2026-12-24",
    "nights": 3,
    "totalPrice": 600000,
    "status": "BOOKED",
    "rescheduleCount": 1,
    "totalFee": 90000,
    "discount": 0,
    "finalAmount": null
  },
  "fee": 90000,
  "history": [
    {
      "id": 1,
      "stayId": 2,
      "oldCheckInDate": "2026-12-22",
      "newCheckInDate": "2026-12-24",
      "daysNotice": 2,
      "fee": 90000,
      "performedDate": "2026-12-20"
    }
  ]
}
```
- **Lỗi biên:**
  - `400 Bad Request`: Ngày mới sai định dạng, không tồn tại trên lịch, `< TODAY`, hoặc trùng với ngày nhận chuồng hiện tại của đơn.
  - `404 Not Found`: Không tìm thấy đơn theo `id`.
  - `409 Conflict`: Đơn không ở trạng thái `BOOKED`, đã đổi đủ 2 lần, đơn đã quá ngày nhận chuồng cũ (`daysNotice < 0`), hoặc ngày mới đã đầy 4 đơn `BOOKED` cùng loại chuồng.

---

## 6. Xem lịch sử đổi lịch của một đơn

### `GET /api/stays/{id}/history`
- **Response `200 OK`:** Danh sách lịch sử đổi lịch sắp xếp tăng dần theo `id`.
```json
[
  {
    "id": 1,
    "stayId": 2,
    "oldCheckInDate": "2026-12-22",
    "newCheckInDate": "2026-12-24",
    "daysNotice": 2,
    "fee": 90000,
    "performedDate": "2026-12-20"
  }
]
```
- **Response `404 Not Found`:** Không tìm thấy đơn theo `id`.

---

## 7. Hoàn tất đơn và áp dụng mã ưu đãi

### `PATCH /api/stays/{id}/complete`
- **Request Body (tùy chọn):**
```json
{
  "loyaltyCode": "PAW10"
}
```
*(Nếu không nhập mã, có thể gửi `{}` hoặc `{"loyaltyCode": ""}` hoặc bỏ trống body.)*
- **Response `200 OK`:**
```json
{
  "id": 2,
  "petName": "Bong",
  "ownerName": "Tran Quoc Bao",
  "kennelType": "SMALL",
  "checkInDate": "2026-12-24",
  "nights": 3,
  "totalPrice": 600000,
  "status": "COMPLETED",
  "rescheduleCount": 1,
  "totalFee": 90000,
  "discount": 60000,
  "finalAmount": 630000
}
```
- **Lỗi biên:**
  - `400 Bad Request`: Mã ưu đãi không hợp lệ hoặc dùng `PAW10` cho đơn có `nights < 2`.
  - `404 Not Found`: Không tìm thấy đơn theo `id`.
  - `409 Conflict`: Đơn không ở trạng thái `BOOKED`.

---

## 8. Báo cáo công suất và doanh thu theo ngày

### `GET /api/reports/daily?date=2026-12-26`
- **Query parameter (bắt buộc):** `date` theo định dạng `YYYY-MM-DD`.
- **Response `200 OK`:**
```json
{
  "date": "2026-12-26",
  "capacity": {
    "SMALL": {
      "total": 4,
      "used": 4,
      "available": 0
    },
    "LARGE": {
      "total": 4,
      "used": 0,
      "available": 4
    }
  },
  "revenue": {
    "completedCount": 0,
    "grossRevenue": 0,
    "totalFee": 0,
    "totalDiscount": 0,
    "netRevenue": 0
  }
}
```
- **Response `400 Bad Request`:** Thiếu `date`, sai định dạng `YYYY-MM-DD`, hoặc ngày không tồn tại trên lịch.
