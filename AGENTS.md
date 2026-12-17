# AGENTS.md — Quy ước dự án PawCare Clinic

Tài liệu này quy định các nguyên tắc kỹ thuật, nghiệp vụ, kiểm chứng và kỷ luật Git bắt buộc cho dự án **PawCare Clinic** (AIDD Hackathon 01 – Đề 01).

---

## 1. Công nghệ và phiên bản

- **Backend:** Java 17 (GraalVM JDK 17.0.12), Spring Boot 3.3.5, Spring Web, Spring Data JPA, Jackson, Gradle 8.10.2.
- **Cơ sở dữ liệu:** MySQL 8+ (môi trường thực thi: MySQL Community Server 26.7.0, cổng mặc định `3306`, schema `pawcare_db`, charset `utf8mb4`).
- **Frontend:** React 18.3.1, Vite 5.4.10, Node.js (yêu cầu 18+, môi trường hiện tại `v26.13.1`), npm `11.20.0`.
- **Cổng dịch vụ:** Backend `8080`, Frontend `5173` (proxy `/api` sang `http://localhost:8080`).

---

## 2. Cấu trúc thư mục

```text
.
├── AGENTS.md
├── README.md
├── submission.md
├── sample-agent.diff              # KHÔNG ĐƯỢC CHỈNH SỬA
├── docs/
│   ├── requirements.md
│   ├── plan.md
│   ├── api.md
│   ├── database.md
│   └── evidence/
└── pawcare-clinic/
    ├── .env                       # KHÔNG MỞ, KHÔNG ĐỌC, KHÔNG COMMIT
    ├── .env.example
    ├── .gitignore
    ├── database/
    │   ├── init.sql
    │   └── migration.sql
    ├── backend/
    │   ├── build.gradle
    │   ├── settings.gradle
    │   └── src/
    │       ├── main/java/com/pawcare/
    │       │   ├── PawCareApplication.java
    │       │   ├── config/
    │       │   ├── controller/
    │       │   ├── dto/
    │       │   ├── entity/
    │       │   ├── exception/
    │       │   ├── repository/
    │       │   ├── service/
    │       │   └── validation/
    │       ├── main/resources/application.properties
    │       └── test/java/com/pawcare/
    └── frontend/
        ├── index.html
        ├── package.json
        ├── vite.config.js
        └── src/
            ├── api/
            ├── components/
            ├── utils/
            ├── App.jsx
            ├── main.jsx
            └── styles.css
```

---

## 3. Kiến trúc Backend

- Tách lớp rõ ràng: **Controller -> Service -> TransactionService -> Repository -> Entity**.
- **Controller:** Chỉ tiếp nhận HTTP request, gọi Service, trả HTTP status và DTO response. Không chứa logic tính toán nghiệp vụ hay truy vấn DB trực tiếp.
- **Service / TransactionService:** Xử lý nghiệp vụ, kiểm tra dữ liệu đầu vào, quản lý khóa đồng thời theo slot `(checkInDate, kennelType)`, bọc thao tác ghi trong `@Transactional`. Tách `StayTransactionService` thành bean riêng để Spring AOP proxy áp dụng `@Transactional` chính xác.
- **Repository:** Spring Data JPA (`StayRepository`, `RescheduleLogRepository`), hỗ trợ khóa bi quan (`PESSIMISTIC_WRITE`) khi kiểm tra và cập nhật sức chứa hoặc trạng thái đơn.
- **Exception & GlobalExceptionHandler:** Mọi lỗi nghiệp vụ ném `ApiException(HttpStatus, message)` và được `GlobalExceptionHandler` chuẩn hóa thành JSON `{"error": "..."}`. Không trả stack trace hay chi tiết nội bộ ra client.

---

## 4. Quy tắc đặt tên

- Toàn bộ tên tệp mã nguồn, class, enum, interface, biến, hàm, bảng, cột SQL mới phải dùng **tiếng Anh có ý nghĩa** (`camelCase` cho Java/JS, `PascalCase` cho class/component React, `snake_case` cho bảng/cột SQL).
- Toàn bộ tài liệu (`AGENTS.md`, `README.md`, `docs/*.md`, `submission.md`), giao diện người dùng React và thông báo lỗi API phải dùng **tiếng Việt có dấu** rõ ràng, nhất quán.

---

## 5. Quy tắc API và HTTP Status

- Tiền tố chung: `/api`.
- Giữ nguyên `/api/health` trả `200 OK` với `{"ok":true,"today":"2026-12-20"}` (theo `PAWCARE_TODAY`).
- Quy ước mã trạng thái HTTP:
  - `200 OK`: Truy vấn, cập nhật (huỷ, đổi lịch, hoàn tất), báo cáo thành công.
  - `201 Created`: Tạo đơn lưu trú mới thành công.
  - `400 Bad Request`: Đầu vào thiếu, rỗng, sai kiểu/định dạng (kể cả số đêm thập phân `1.5`), ngày không tồn tại trên lịch (`2026-02-31`), ngày trước `TODAY`, ngày mới trùng ngày cũ khi đổi lịch, `status` lọc không hợp lệ, `loyaltyCode` sai hoặc `PAW10` cho đơn `< 2` đêm.
  - `404 Not Found`: Không tìm thấy đơn lưu trú theo `id`.
  - `409 Conflict`: Vi phạm trạng thái đơn (huỷ/đổi lịch/hoàn tất đơn `CANCELLED` hoặc `COMPLETED`), đầy sức chứa 4 chuồng `BOOKED` cùng ngày và cùng loại chuồng, vượt quá 2 lần đổi lịch, hoặc đổi đơn có `checkInDate < TODAY` (`daysNotice < 0`).
- Định dạng body lỗi bắt buộc:
  ```json
  { "error": "Thông báo lỗi rõ ràng" }
  ```
- Phải cấu hình `spring.jackson.deserialization.accept-float-as-int=false` để từ chối số thập phân cho trường số nguyên `nights` bằng HTTP `400`.
- `CorsConfig` phải cho phép các method `GET`, `POST`, `PUT`, `PATCH`, `DELETE`, `OPTIONS` từ `http://localhost:5173`.

---

## 6. Quy tắc xử lý tiền

- Đơn vị tiền tệ: **VND**, lưu trữ và trả về dưới dạng **số nguyên** (`int` / `long` trong Java và `INT` trong MySQL), tuyệt đối **không** dùng `float` hay `double`.
- Giá niêm yết: `SMALL = 200000` VND/đêm; `LARGE = 250000` VND/đêm.
- Mọi phép tính phần trăm (phí đổi lịch 15%, 30%; giảm giá 10%) phải tính bằng `BigDecimal` với `RoundingMode.HALF_UP` rồi chuyển về số nguyên:
  - `totalPrice = pricePerNight * nights`
  - `fee` đổi lịch:
    - `daysNotice >= 3`: `0`
    - `daysNotice == 1 || daysNotice == 2`: `round(totalPrice * 0.15)`
    - `daysNotice == 0`: `round(totalPrice * 0.30)`
  - `discount`: `PAW10` (khi `nights >= 2`) = `min(round(totalPrice * 0.10), 100000)`
  - `finalAmount = totalPrice + totalFee - discount`
- Trên Frontend React, luôn định dạng tiền bằng `Intl.NumberFormat("vi-VN")`.

---

## 7. Quy tắc xử lý ngày

- Mốc ngày hệ thống mặc định là `TODAY = 2026-12-20`, đọc từ biến môi trường `PAWCARE_TODAY` (fallback `2026-12-20` trong `application.properties`). Tuyệt đối **không** dùng `LocalDate.now()` hay `new Date()` thay thế mốc `TODAY` trong nghiệp vụ.
- Parse ngày ở Backend bắt buộc dùng regex `^\d{4}-\d{2}-\d{2}$` kết hợp `DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT)` (dùng `uuuu`, không dùng `yyyy`). Từ chối `2026-02-31`, `2026-02-29` bằng HTTP `400`.
- Trên Frontend, hiển thị ngày bằng cách tách chuỗi `YYYY-MM-DD` sang `DD/MM/YYYY`, tuyệt đối không chuyển qua `new Date(isoString)` để tránh lệch ngày theo múi giờ.

---

## 8. Quy tắc sức chứa chuồng

- Sức chứa tối đa: **4 đơn `BOOKED`** cho cùng `check_in_date` và cùng `kennel_type`.
- `SMALL` (tối đa 4) và `LARGE` (tối đa 4) được tính **độc lập**.
- Đơn `CANCELLED` và `COMPLETED` **không** chiếm chỗ trong sức chứa.
- Cả nghiệp vụ tạo đơn (`POST /api/stays`) và đổi lịch (`PATCH /api/stays/{id}/reschedule`) đều phải khóa slot `(checkInDate, kennelType)` bằng `CapacityLockManager` kết hợp khóa ghi DB (`PESSIMISTIC_WRITE`) trong `@Transactional` để không vượt ngưỡng 4 khi có các request đồng thời.

---

## 9. Quy tắc bảo mật `.env`

- **TUYỆT ĐỐI KHÔNG** mở, đọc, in, tìm kiếm đệ quy hay commit bất kỳ file `.env` nào (`pawcare-clinic/.env`).
- Chỉ được phép đọc `.env.example`.
- Không in mật khẩu, chuỗi kết nối chứa mật khẩu hay thông tin nhạy cảm vào log, tài liệu, `README.md`, `submission.md` hoặc mã nguồn.
- Luôn kiểm tra `git diff --cached --name-only` và `git status --short` trước khi commit.

---

## 10. Phạm vi được phép sửa và không được sửa

- **Được phép sửa/tạo:** Tài liệu (`AGENTS.md`, `README.md`, `docs/*`, `submission.md`), `.gitignore`, `pawcare-clinic/database/*`, `pawcare-clinic/backend/**`, `pawcare-clinic/frontend/**`.
- **Tuyệt đối KHÔNG sửa:**
  - `sample-agent.diff`
  - `pawcare-clinic/.env`
  - 9 đơn mẫu ban đầu trong `pawcare-clinic/database/init.sql` (chỉ mở rộng cột/bảng mới và chuẩn hóa `final_amount` cho đơn `COMPLETED` nếu cần)
  - Giá trị mặc định `PAWCARE_TODAY=2026-12-20`
- **Không commit:** `backend/build/`, `backend/.gradle/`, `frontend/node_modules/`, `frontend/dist/`, `*.log`.

---

## 11. Các lệnh kiểm thử và build

```powershell
# Kiểm thử Backend (Unit + WebMvc tests)
cd pawcare-clinic\backend
gradle test

# Kiểm thử tích hợp MySQL thật (cần DB test riêng đã nạp schema)
$env:PAWCARE_RUN_MYSQL_TESTS="true"
$env:DB_URL="jdbc:mysql://localhost:3307/pawcare_test_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DB_USERNAME="root"
$env:DB_PASSWORD=""
gradle test

# Build Backend
gradle build

# Cài đặt và build Frontend
cd ..\frontend
npm ci
npm run build
```

---

## 12. Quy định kiểm tra `git diff` và commit theo chức năng

- Trước **mỗi** commit bắt buộc chạy:
  - `git status --short`
  - `git diff --stat`
  - `git diff --cached --stat`
  - `git diff --cached --name-only`
  - `git diff --cached --check`
- Chỉ stage tường minh từng đường dẫn hợp lệ, **tuyệt đối không dùng `git add .` mù quáng**.
- Chia commit rõ ràng theo từng giai đoạn/chức năng:
  1. `chore: initial PawCare starter kit`
  2. `docs: define agent rules requirements and implementation plan`
  3. `feat: implement stay management search creation and cancellation`
  4. `feat: implement rescheduling fees and persistent history`
  5. `feat: implement checkout loyalty discounts and daily reports`
  6. `feat: integrate React dashboard with PawCare REST APIs`
  7. `docs: analyze three critical defects in sample agent diff`
  8. `test: add and verify PawCare business rule coverage`
  9. `docs: finalize README submission and verification evidence`

---

## 13. Điều kiện để được báo cáo hoàn thành

Chỉ được kết luận hoàn thành khi đồng thời thỏa mãn:
1. Toàn bộ unit test, WebMvc test và MySQL integration test chạy thực tế đều **PASS** 100%.
2. `gradle build` và `npm run build` thành công không lỗi.
3. Đã chạy thực tế Backend + MySQL + Frontend và kiểm thử toàn bộ 10 chức năng trên trình duyệt, không có lỗi console runtime.
4. `sample-agent.diff` nguyên vẹn, không có `.env` hay thư mục build/node_modules trong Git.
5. `submission.md` phản ánh trung thực 100% kết quả, request/response, truy vấn SQL và lịch sử commit đã chạy.
