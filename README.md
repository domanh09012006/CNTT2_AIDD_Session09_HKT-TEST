# PawCare Clinic — Hệ thống Quản lý Lưu trú Thú cưng

Ứng dụng nội bộ **PawCare Clinic** (`pawcare-clinic`) hỗ trợ lễ tân và quản lý phòng khám thú y theo dõi lịch đặt chuồng, đổi ngày nhận chuồng có tính phí và lưu lịch sử, hoàn tất thanh toán kèm mã ưu đãi, cũng như báo cáo công suất và doanh thu theo ngày trên nền tảng Java Spring Boot, React và MySQL.

---

## 1. Công nghệ sử dụng

- **Backend:** Java 17 (GraalVM JDK 17.0.12), Spring Boot 3.3.5, Spring Web, Spring Data JPA, Jackson, Gradle 8.10.2
- **Cơ sở dữ liệu:** MySQL 8+ (đã kiểm chứng trên MySQL Community Server 26.7.0, bảng mã `utf8mb4`)
- **Frontend:** React 18.3.1, Vite 5.4.10, Node.js 18+ (đã kiểm chứng trên `v26.13.1`, npm `11.20.0`)

---

## 2. Chức năng chính

1. **Quản lý đơn lưu trú (Vấn đề 1):**
   - Xem danh sách đơn từ MySQL sắp xếp tăng dần theo `id`.
   - Tìm kiếm gần đúng theo tên thú cưng (không phân biệt hoa/thường, tự cắt khoảng trắng hai đầu) và lọc theo trạng thái (`BOOKED`, `CANCELLED`, `COMPLETED`).
   - Tạo đơn mới (`SMALL`: 200.000 ₫/đêm; `LARGE`: 250.000 ₫/đêm), kiểm tra nghiêm ngặt ngày lịch (`YYYY-MM-DD`), ngày nhận >= `TODAY`, số đêm nguyên `1..30`, và giới hạn 4 đơn `BOOKED` cho mỗi loại chuồng/ngày (kể cả khi request đồng thời).
   - Huỷ đơn `BOOKED` không xóa bản ghi MySQL (chuyển `status = CANCELLED`), chặn huỷ đơn `CANCELLED` hoặc `COMPLETED` bằng HTTP `409`.
2. **Đổi lịch và lịch sử đổi lịch (Vấn đề 2):**
   - Đổi ngày nhận chuồng cho đơn `BOOKED`, giới hạn tối đa 2 lần, kiểm tra sức chứa riêng theo loại chuồng ở ngày mới.
   - Tính phí dựa trên `daysNotice` từ `TODAY` đến ngày nhận chuồng cũ: `>= 3` ngày miễn phí (`0`), `1–2` ngày `15%`, `0` ngày `30%`, `< 0` ngày từ chối `409`.
   - Lưu bền vững vào bảng `reschedule_logs` trong cùng `@Transactional` và hiển thị chi tiết lịch sử trên React UI.
3. **Hoàn tất thanh toán và báo cáo ngày (Vấn đề 3):**
   - Hoàn tất đơn `BOOKED`, hỗ trợ mã ưu đãi `PAW10` giảm `10%` giá gốc (tối đa `100.000 ₫`) cho đơn `>= 2` đêm, tính `finalAmount = totalPrice + totalFee - discount`.
   - Chặn huỷ/đổi lịch/hoàn tất lại sau khi `COMPLETED` (`409`).
   - Báo cáo công suất tách riêng `SMALL`/`LARGE` (`total = 4`, `used`, `available`) và 5 chỉ số doanh thu từ các đơn `COMPLETED` trùng ngày nhận chuồng.

---

## 3. Cấu trúc thư mục

```text
.
├── AGENTS.md                        # Quy ước dự án cho quá trình phát triển AI-Driven
├── README.md                        # Hướng dẫn cài đặt, vận hành và kiểm thử
├── submission.md                    # Phiếu nộp bài & bằng chứng kiểm chứng thực tế
├── sample-agent.diff                # Bản vá mẫu dùng cho phân tích Vấn đề 4 (nguyên bản)
├── docs/
│   ├── requirements.md              # Phân tích yêu cầu & quy tắc nghiệp vụ
│   ├── plan.md                      # Kế hoạch chia giai đoạn & tiến độ
│   ├── api.md                       # Đặc tả hợp đồng REST API
│   ├── database.md                  # Thiết kế lược đồ MySQL
│   └── evidence/                    # Ảnh chụp kiểm thử giao diện thực tế
└── pawcare-clinic/
    ├── .env.example                 # Mẫu cấu hình biến môi trường
    ├── database/
    │   ├── init.sql                 # Khởi tạo database + 9 đơn mẫu + schema mở rộng
    │   └── migration.sql            # Script nâng cấp an toàn cho DB có sẵn
    ├── backend/                     # Mã nguồn Java Spring Boot + JUnit/Integration tests
    └── frontend/                    # Mã nguồn React + Vite Dashboard
```

---

## 4. Điều kiện môi trường

- Đã cài đặt **Java 17+**, **Gradle 8+**, **MySQL 8+**, **Node.js 18+** và **npm**.
- Cổng `8080` (Backend), `5173` (Frontend) và `3306` (hoặc cổng MySQL cấu hình trong `DB_URL`) sẵn sàng.

---

## 5. Khởi tạo MySQL và Cấu hình biến môi trường an toàn

1. Nạp cơ sở dữ liệu mẫu (`pawcare_db` cùng 9 đơn mẫu):
```powershell
Get-Content pawcare-clinic\database\init.sql | mysql -u root -p
```
*(Nếu đã có database từ starter-kit ban đầu và muốn nâng cấp không mất dữ liệu, chạy `pawcare-clinic\database\migration.sql`.)*

2. Cấu hình biến môi trường dựa trên `pawcare-clinic/.env.example` (không đưa thông tin thật vào Git):
```powershell
$env:DB_URL = "jdbc:mysql://localhost:3306/pawcare_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "<mat_khau_mysql_cua_ban>"
$env:PAWCARE_TODAY = "2026-12-20"
```

---

## 6. Chạy ứng dụng

### Chạy Backend (cổng `8080`)
```powershell
cd pawcare-clinic\backend
$env:PAWCARE_TODAY = "2026-12-20"
gradle bootRun
```
Kiểm tra endpoint sức khỏe: `GET http://localhost:8080/api/health` -> `{"ok":true,"today":"2026-12-20"}`.

### Chạy Frontend (cổng `5173`)
```powershell
cd pawcare-clinic\frontend
npm ci
npm run dev
```
Mở trình duyệt tại `http://localhost:5173`.

---

## 7. Kiểm thử và Build

```powershell
# 1. Unit test & WebMvc test (không cần DB ngoài)
cd pawcare-clinic\backend
gradle test

# 2. Kiểm thử tích hợp MySQL thật (trỏ tới database test riêng)
$env:PAWCARE_RUN_MYSQL_TESTS = "true"
$env:DB_URL = "jdbc:mysql://localhost:3307/pawcare_test_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = ""
gradle test

# 3. Build Backend
gradle build

# 4. Build Frontend
cd ..\frontend
npm run build
```

---

## 8. Danh sách API chính

| Phương thức | Endpoint | Mô tả |
|---|---|---|
| `GET` | `/api/health` | Kiểm tra hệ thống và giá trị `TODAY` |
| `GET` | `/api/stays` | Danh sách đơn (hỗ trợ `?petName=...&status=...`) |
| `POST` | `/api/stays` | Tạo đơn lưu trú mới (`201 Created`) |
| `PATCH` | `/api/stays/{id}/cancel` | Huỷ đơn `BOOKED` sang `CANCELLED` |
| `PATCH` | `/api/stays/{id}/reschedule` | Đổi ngày nhận chuồng, tính phí & lưu lịch sử |
| `GET` | `/api/stays/{id}/history` | Xem lịch sử đổi lịch của đơn |
| `PATCH` | `/api/stays/{id}/complete` | Hoàn tất đơn (hỗ trợ mã `PAW10`) |
| `GET` | `/api/reports/daily?date=YYYY-MM-DD` | Báo cáo công suất chuồng & doanh thu ngày |

---

## 9. Quy tắc nghiệp vụ cốt lõi & Kiểm tra dữ liệu mẫu

- **Mốc ngày hệ thống:** `TODAY = 2026-12-20` (đọc từ `PAWCARE_TODAY`).
- **Đơn giá:** `SMALL = 200.000 ₫/đêm`, `LARGE = 250.000 ₫/đêm`.
- **Sức chứa:** Tối đa 4 đơn `BOOKED` mỗi ngày cho từng loại chuồng (`SMALL` và `LARGE` tách biệt).
- **Dữ liệu mẫu khởi tạo (9 đơn):**
  - `#1 Milo` (`SMALL`, `2026-12-25`, 2 đêm, `400.000 ₫`, `BOOKED`) — đổi lịch từ `2026-12-20` báo trước 5 ngày -> phí `0 ₫`.
  - `#2 Bong` (`SMALL`, `2026-12-22`, 3 đêm, `600.000 ₫`, `BOOKED`) — đổi sang `2026-12-24` báo trước 2 ngày -> phí `90.000 ₫`; hoàn tất với `PAW10` -> giảm `60.000 ₫`, thực thu `630.000 ₫`.
  - `#3 Lucky` (`LARGE`, `2026-12-20`, 2 đêm, `500.000 ₫`, `BOOKED`) — đổi sang `2026-12-26` (0 ngày) vẫn thành công dù `SMALL` đã đầy 4/4, phí `150.000 ₫`.
  - `#4 Kiki` (`CANCELLED`), `#5 Max` (`COMPLETED`, `2026-12-15`, `500.000 ₫`), `#6..#9` (4 đơn `SMALL` ngày `2026-12-26`).

---

## 10. Tài liệu liên quan

- Quy ước dự án: [AGENTS.md](AGENTS.md)
- Đặc tả yêu cầu: [docs/requirements.md](docs/requirements.md)
- Kế hoạch triển khai: [docs/plan.md](docs/plan.md)
- Hợp đồng API: [docs/api.md](docs/api.md)
- Thiết kế cơ sở dữ liệu: [docs/database.md](docs/database.md)
- Phiếu nộp bài & bằng chứng kiểm chứng: [submission.md](submission.md)
