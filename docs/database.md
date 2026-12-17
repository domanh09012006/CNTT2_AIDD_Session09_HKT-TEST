# Thiết kế Cơ sở dữ liệu MySQL (`docs/database.md`)

Cơ sở dữ liệu sử dụng: **MySQL 8+** (`pawcare_db`), bộ ký tự `utf8mb4` (`utf8mb4_unicode_ci`).

---

## 1. Sơ đồ quan hệ

- Một đơn lưu trú (`stays`) có thể có nhiều lần đổi lịch (`reschedule_logs`) theo quan hệ `1 - N` thông qua khóa ngoại `reschedule_logs.stay_id -> stays.id`.

```text
stays (1) ────────< (N) reschedule_logs
  id (PK)               id (PK)
                        stay_id (FK -> stays.id)
```

---

## 2. Chi tiết các bảng

### 2.1. Bảng `stays`

Giữ nguyên toàn bộ cột gốc của starter-kit và mở rộng thêm 4 cột phục vụ Vấn đề 2 & 3:

| Tên cột | Kiểu SQL | Ràng buộc | Mặc định | Ý nghĩa |
|---|---|---|---|---|
| `id` | `BIGINT` | `AUTO_INCREMENT PRIMARY KEY` | - | Mã đơn lưu trú |
| `pet_name` | `VARCHAR(100)` | `NOT NULL` | - | Tên thú cưng |
| `owner_name` | `VARCHAR(100)` | `NOT NULL` | - | Tên chủ nuôi |
| `kennel_type` | `VARCHAR(10)` | `NOT NULL` | - | Loại chuồng (`SMALL` / `LARGE`) |
| `check_in_date` | `DATE` | `NOT NULL` | - | Ngày nhận chuồng hiện tại |
| `nights` | `INT` | `NOT NULL` | - | Số đêm lưu trú (`1..30`) |
| `total_price` | `INT` | `NOT NULL` | - | Giá gốc = đơn giá × số đêm (VND) |
| `status` | `VARCHAR(20)` | `NOT NULL` | `'BOOKED'` | Trạng thái (`BOOKED`, `CANCELLED`, `COMPLETED`) |
| `reschedule_count` | `INT` | `NOT NULL` | `0` | Số lần đã đổi lịch (`0..2`) |
| `total_fee` | `INT` | `NOT NULL` | `0` | Tổng phí đổi lịch tích lũy (VND) |
| `discount` | `INT` | `NOT NULL` | `0` | Số tiền giảm giá khi hoàn tất (VND) |
| `final_amount` | `INT` | `NULL` | `NULL` | Thực thu sau hoàn tất (`total_price + total_fee - discount`) |

**Chỉ mục (`INDEX`):**
- `idx_stays_date_kennel_status (check_in_date, kennel_type, status)` — tối ưu kiểm tra sức chứa và báo cáo công suất theo ngày.
- `idx_stays_status (status)` — tối ưu lọc theo trạng thái.

---

### 2.2. Bảng `reschedule_logs`

Lưu lịch sử đổi ngày nhận chuồng bền vững cho từng đơn:

| Tên cột | Kiểu SQL | Ràng buộc | Ý nghĩa |
|---|---|---|---|
| `id` | `BIGINT` | `AUTO_INCREMENT PRIMARY KEY` | Mã bản ghi lịch sử |
| `stay_id` | `BIGINT` | `NOT NULL`, `FOREIGN KEY REFERENCES stays(id)` | Mã đơn lưu trú |
| `old_check_in_date` | `DATE` | `NOT NULL` | Ngày nhận chuồng trước khi đổi |
| `new_check_in_date` | `DATE` | `NOT NULL` | Ngày nhận chuồng sau khi đổi |
| `days_notice` | `INT` | `NOT NULL` | Số ngày báo trước (`TODAY` -> ngày cũ) |
| `fee` | `INT` | `NOT NULL` | Phí phát sinh ở lần đổi này (VND) |
| `performed_date` | `DATE` | `NOT NULL` | Ngày thực hiện đổi lịch (`TODAY`) |

**Chỉ mục (`INDEX`):**
- `idx_reschedule_logs_stay_id (stay_id)` — tối ưu truy vấn lịch sử theo `stay_id`.

---

## 3. Dữ liệu mẫu gốc (9 đơn ban đầu)

File `pawcare-clinic/database/init.sql` giữ nguyên tuyệt đối 9 bản ghi mẫu:
1. `#1 Milo` (`SMALL`, `2026-12-25`, 2 đêm, `400000`, `BOOKED`)
2. `#2 Bong` (`SMALL`, `2026-12-22`, 3 đêm, `600000`, `BOOKED`)
3. `#3 Lucky` (`LARGE`, `2026-12-20`, 2 đêm, `500000`, `BOOKED`)
4. `#4 Kiki` (`SMALL`, `2026-12-28`, 1 đêm, `200000`, `CANCELLED`)
5. `#5 Max` (`LARGE`, `2026-12-15`, 2 đêm, `500000`, `COMPLETED`, `final_amount = 500000`)
6. `#6 Su` (`SMALL`, `2026-12-26`, 1 đêm, `200000`, `BOOKED`)
7. `#7 Bi` (`SMALL`, `2026-12-26`, 1 đêm, `200000`, `BOOKED`)
8. `#8 Na` (`SMALL`, `2026-12-26`, 1 đêm, `200000`, `BOOKED`)
9. `#9 Xoai` (`SMALL`, `2026-12-26`, 1 đêm, `200000`, `BOOKED`)

---

## 4. Cách khởi tạo và nâng cấp Database

### Khởi tạo mới (môi trường sạch hoặc reset mẫu)
```powershell
Get-Content pawcare-clinic\database\init.sql | mysql -u root -p
```

### Nâng cấp không làm mất dữ liệu từ schema cũ
Nếu DB `pawcare_db` đã tồn tại từ starter-kit ban đầu và đang chứa dữ liệu người dùng, chạy `pawcare-clinic/database/migration.sql` để thêm cột còn thiếu, tạo bảng `reschedule_logs` và chuẩn hóa `final_amount` cho các đơn `COMPLETED`.
Ngoài ra, khi Backend khởi động, `DataIntegrityInitializer` cũng tự động điền `final_amount` cho mọi đơn `COMPLETED` có `final_amount IS NULL`.
