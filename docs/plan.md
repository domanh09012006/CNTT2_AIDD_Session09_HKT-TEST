# Kế hoạch Triển khai Dự án PawCare Clinic (`docs/plan.md`)

Kế hoạch chia nhỏ từng giai đoạn độc lập, có tệp thay đổi dự kiến, cách kiểm chứng và điều kiện hoàn thành rõ ràng.

---

## Giai đoạn 0 — Thiết lập Git ban đầu
- **Mục tiêu:** Khởi tạo kho Git sạch, bảo vệ tệp `.env` và thư mục build/dependency trước khi sửa bất kỳ mã nguồn nào.
- **File dự kiến thay đổi:** `.git/info/exclude` (nội bộ Git) + commit 18 tệp gốc của starter-kit.
- **Công việc cụ thể:**
  1. Kiểm tra `git status`, `git log`, `git remote -v`.
  2. Chạy `git init` tại thư mục gốc.
  3. Cấu hình `.git/info/exclude` loại trừ `.env`, `build/`, `.gradle/`, `node_modules/`, `dist/`.
  4. Stage tường minh 18 tệp starter-kit và xác minh `git diff --cached --name-only`.
  5. Tạo commit `chore: initial PawCare starter kit`.
- **Cách kiểm chứng:** `git log --oneline`, `git ls-files` không chứa `.env`.
- **Điều kiện hoàn thành:** Có commit gốc chứa đúng bộ starter-kit nguyên bản.
- **Tiến độ:**
  - [x] Khởi tạo Git và cấu hình loại trừ an toàn
  - [x] Tạo commit gốc `chore: initial PawCare starter kit`

---

## Giai đoạn 1 — Tài liệu quy ước, phân tích và kế hoạch
- **Mục tiêu:** Chuẩn hóa quy ước kỹ thuật (`AGENTS.md`), đặc tả yêu cầu (`docs/requirements.md`), kế hoạch (`docs/plan.md`), hợp đồng API (`docs/api.md`), thiết kế DB (`docs/database.md`) trước khi viết code nghiệp vụ.
- **File dự kiến thay đổi:** `.gitignore`, `AGENTS.md`, `docs/requirements.md`, `docs/plan.md`, `docs/api.md`, `docs/database.md`.
- **Công việc cụ thể:**
  1. Tạo `.gitignore` tại root workspace.
  2. Viết đầy đủ 13 mục quy ước trong `AGENTS.md`.
  3. Phân tích đầy đủ bài toán, công thức, biên lỗi, trạng thái trong `docs/requirements.md`.
  4. Thiết kế hợp đồng 9 API trong `docs/api.md` và lược đồ DB trong `docs/database.md`.
  5. Kiểm tra `git diff` và commit `docs: define agent rules requirements and implementation plan`.
- **Cách kiểm chứng:** Đọc đối chiếu từng đầu mục yêu cầu của đề bài và `git status`.
- **Điều kiện hoàn thành:** Đủ 5 tài liệu + `.gitignore`, đã commit sạch.
- **Tiến độ:**
  - [x] Tạo `.gitignore` gốc và `AGENTS.md`
  - [x] Tạo `docs/requirements.md`, `docs/plan.md`, `docs/api.md`, `docs/database.md`
  - [x] Commit tài liệu giai đoạn 1

---

## Giai đoạn 2 — Cơ sở dữ liệu & Vấn đề 1 (Quản lý đơn lưu trú cốt lõi)
- **Mục tiêu:** Mở rộng schema MySQL giữ nguyên 9 đơn mẫu; xây dựng nền tảng Backend (Entity, Repository, Validation, Exception Handler, Lock) và các API danh sách/tìm kiếm/lọc, tạo đơn, huỷ đơn.
- **File dự kiến thay đổi:**
  - `pawcare-clinic/database/init.sql`, `pawcare-clinic/database/migration.sql`
  - `pawcare-clinic/backend/src/main/resources/application.properties`
  - `pawcare-clinic/backend/src/main/java/com/pawcare/config/*`
  - `pawcare-clinic/backend/src/main/java/com/pawcare/entity/*`
  - `pawcare-clinic/backend/src/main/java/com/pawcare/repository/*`
  - `pawcare-clinic/backend/src/main/java/com/pawcare/validation/*`
  - `pawcare-clinic/backend/src/main/java/com/pawcare/exception/*`
  - `pawcare-clinic/backend/src/main/java/com/pawcare/dto/*`
  - `pawcare-clinic/backend/src/main/java/com/pawcare/service/*`
  - `pawcare-clinic/backend/src/main/java/com/pawcare/controller/*`
  - `pawcare-clinic/backend/src/test/java/com/pawcare/*`
- **Công việc cụ thể:**
  1. Cập nhật `init.sql` (thêm cột mở rộng, bảng `reschedule_logs`, giữ 9 đơn mẫu) và tạo `migration.sql`.
  2. Cấu hình `accept-float-as-int=false`, `ClinicClock`, `CorsConfig` (thêm `PATCH`), `GlobalExceptionHandler`.
  3. Cài đặt `GET /api/stays`, `POST /api/stays`, `PATCH /api/stays/{id}/cancel` kèm `CapacityLockManager`.
  4. Viết unit test & WebMvc test Vấn đề 1, chạy `gradle test`.
- **Cách kiểm chứng:** `gradle test` pass 100%, kiểm tra định dạng lỗi `{"error": "..."}`.
- **Điều kiện hoàn thành:** Toàn bộ test Vấn đề 1 pass và đã commit `feat: implement stay management search creation and cancellation`.
- **Tiến độ:**
  - [x] Cập nhật `init.sql` và tạo `migration.sql`
  - [x] Xây dựng nền tảng Backend + Vấn đề 1
  - [x] Chạy test Vấn đề 1 và commit

---

## Giai đoạn 3 — Vấn đề 2 (Đổi lịch có tính phí & Lịch sử đổi lịch)
- **Mục tiêu:** Cài đặt nghiệp vụ đổi ngày nhận chuồng, tính phí theo `daysNotice` từ `TODAY` đến ngày cũ, giới hạn tối đa 2 lần, kiểm tra sức chứa riêng từng loại chuồng và lưu bền vững `reschedule_logs`.
- **File dự kiến thay đổi:**
  - `entity/RescheduleLog.java`, `repository/RescheduleLogRepository.java`
  - `dto/RescheduleRequest.java`, `dto/RescheduleResponse.java`, `dto/RescheduleHistoryResponse.java`
  - `service/StayService.java`, `service/StayTransactionService.java`, `controller/StayController.java`
  - Tests tương ứng
- **Công việc cụ thể:**
  1. Cài đặt `PATCH /api/stays/{id}/reschedule` và `GET /api/stays/{id}/history`.
  2. Đảm bảo cập nhật `stays` và thêm `reschedule_logs` trong cùng `@Transactional`.
  3. Bổ sung unit test & WebMvc test cho mọi ca biên (0%, 15%, 30%, 3 ngày, 1 ngày, lần 3 -> 409, đầy chỗ cùng loại -> 409, tách biệt SMALL/LARGE, quá ngày nhận -> 409).
- **Cách kiểm chứng:** `gradle test` pass 100%.
- **Điều kiện hoàn thành:** Pass toàn bộ test Vấn đề 1 + 2 và commit `feat: implement rescheduling fees and persistent history`.
- **Tiến độ:**
  - [ ] Cài đặt API đổi lịch và lịch sử đổi lịch
  - [ ] Chạy test Vấn đề 2 và commit

---

## Giai đoạn 4 — Vấn đề 3 (Hoàn tất đơn với PAW10 & Báo cáo ngày)
- **Mục tiêu:** Cài đặt hoàn tất thanh toán kèm mã ưu đãi `PAW10` và API báo cáo công suất/doanh thu theo ngày.
- **File dự kiến thay đổi:**
  - `dto/CompleteStayRequest.java`, `dto/DailyReportResponse.java`, `dto/KennelCapacityResponse.java`, `dto/DailyRevenueResponse.java`
  - `service/StayTransactionService.java`, `service/StayService.java`, `service/ReportService.java`
  - `controller/StayController.java`, `controller/ReportController.java`
  - Tests tương ứng
- **Công việc cụ thể:**
  1. Cài đặt `PATCH /api/stays/{id}/complete` tính `discount`, `finalAmount`, chuyển `COMPLETED`.
  2. Cài đặt `GET /api/reports/daily?date=...` đếm `BOOKED` tách riêng `SMALL`/`LARGE` và thống kê `COMPLETED`.
  3. Viết test đầy đủ cho Vấn đề 3 và chạy `gradle test`.
- **Cách kiểm chứng:** `gradle test` pass 100%.
- **Điều kiện hoàn thành:** Pass test Vấn đề 1–3 và commit `feat: implement checkout loyalty discounts and daily reports`.
- **Tiến độ:**
  - [ ] Cài đặt API hoàn tất đơn và mã `PAW10`
  - [ ] Cài đặt API báo cáo ngày
  - [ ] Chạy test Vấn đề 3 và commit

---

## Giai đoạn 5 — Giao diện React Dashboard
- **Mục tiêu:** Nâng cấp React UI chuyên nghiệp tiếng Việt có dấu, tông xanh teal/xanh lá sáng, ghép nối 100% API thật cho toàn bộ 10 chức năng.
- **File dự kiến thay đổi:** `pawcare-clinic/frontend/index.html`, `pawcare-clinic/frontend/src/**`.
- **Công việc cụ thể:**
  1. Chạy `npm ci`.
  2. Tạo tầng API (`src/api/pawcareApi.js`) và helper format (`src/utils/formatters.js`).
  3. Tách các component rõ ràng (`Header`, `ToastBanner`, `CreateStayForm`, `StayFilterBar`, `StayTable`, `RescheduleModal`, `HistoryModal`, `CompleteStayModal`, `CancelConfirmModal`, `DailyReportPanel`).
  4. Thiết kế `styles.css` responsive desktop/mobile, có loading/empty/error state.
  5. Chạy `npm run build` kiểm tra không lỗi.
- **Cách kiểm chứng:** `npm run build` thành công không cảnh báo/lỗi.
- **Điều kiện hoàn thành:** Build Frontend thành công và commit `feat: integrate React dashboard with PawCare REST APIs`.
- **Tiến độ:**
  - [ ] Cài đặt dependency và xây dựng component React
  - [ ] Build kiểm tra `npm run build` và commit

---

## Giai đoạn 6 — Phản biện `sample-agent.diff` (Vấn đề 4)
- **Mục tiêu:** Phân tích chính xác 3 lỗi nghiêm trọng trong `sample-agent.diff` và ghi chi tiết 10 mục cho mỗi lỗi vào `submission.md`.
- **File dự kiến thay đổi:** `submission.md` (tuyệt đối không sửa `sample-agent.diff`).
- **Công việc cụ thể:**
  1. Đối chiếu dòng mã trong `sample-agent.diff` với quy tắc nghiệp vụ của đề.
  2. Ghi đầy đủ vào `submission.md` và commit `docs: analyze three critical defects in sample agent diff`.
- **Cách kiểm chứng:** Kiểm tra `git diff <root> -- sample-agent.diff` rỗng.
- **Điều kiện hoàn thành:** Có đủ 3 lỗi chuẩn xác và đã commit.
- **Tiến độ:**
  - [ ] Phân tích chi tiết 3 lỗi vào `submission.md`
  - [ ] Commit phân tích Vấn đề 4

---

## Giai đoạn 7 — Kiểm thử toàn diện (JUnit, MySQL thật, API và Trình duyệt)
- **Mục tiêu:** Kiểm chứng toàn bộ hệ thống chạy thật End-to-End trên MySQL 8+, Backend Spring Boot, Frontend Vite và trình duyệt Chrome.
- **File dự kiến thay đổi:** `pawcare-clinic/backend/src/test/java/com/pawcare/PawCareMysqlIntegrationTest.java`.
- **Công việc cụ thể:**
  1. Chạy `gradle test` và `PawCareMysqlIntegrationTest` trên DB `pawcare_test_db` thật (bao gồm test đồng thời 6 luồng).
  2. Chạy `gradle build` và khởi động Backend + Frontend kết nối MySQL `pawcare_db` với đúng 9 đơn mẫu.
  3. Chạy kịch bản kiểm thử API toàn diện phủ mọi tình huống mục 13A, 13B, 13C và đối chiếu trực tiếp bằng truy vấn `mysql.exe`.
  4. Kiểm thử 10 chức năng trực tiếp trên trình duyệt, kiểm tra console và network, chụp ảnh bằng chứng vào `docs/evidence/` nếu có.
  5. Commit `test: add and verify PawCare business rule coverage`.
- **Cách kiểm chứng:** 100% test case thực tế PASS và có log thực tế lưu lại.
- **Điều kiện hoàn thành:** Toàn bộ automated test, build, API test và browser test PASS.
- **Tiến độ:**
  - [ ] Viết và chạy MySQL Integration Test + `gradle build`
  - [ ] Chạy kiểm thử API toàn diện + đối chiếu MySQL
  - [ ] Kiểm thử giao diện trực tiếp trên trình duyệt
  - [ ] Commit test suite

---

## Giai đoạn 8 — Hoàn thiện `README.md`, `submission.md`, rà soát Git và bàn giao
- **Mục tiêu:** Đồng bộ tài liệu cuối, hoàn thiện `README.md` và `submission.md` với bằng chứng chạy thật 100%, rà soát toàn bộ lịch sử Git và báo cáo.
- **File dự kiến thay đổi:** `README.md`, `submission.md`, `docs/api.md`, `docs/plan.md`, `docs/evidence/*`.
- **Công việc cụ thể:**
  1. Cập nhật `docs/api.md` và checklist `docs/plan.md`.
  2. Tạo `README.md` đầy đủ hướng dẫn bằng tiếng Việt.
  3. Điền đầy đủ bằng chứng thật vào `submission.md` (giữ trống phần thông tin cá nhân sinh viên chưa cung cấp).
  4. Kiểm tra `git diff --stat`, `sample-agent.diff`, lịch sử commit không chứa `.env` hoặc thư mục build/node_modules.
  5. Commit cuối `docs: finalize README submission and verification evidence`.
- **Cách kiểm chứng:** `git status` sạch, `git diff --check` không lỗi, `git log --oneline` đầy đủ.
- **Điều kiện hoàn thành:** Sẵn sàng chấm điểm theo toàn bộ rubric 100 điểm.
- **Tiến độ:**
  - [ ] Cập nhật `docs/api.md` và `docs/plan.md`
  - [ ] Tạo `README.md` và hoàn thiện `submission.md`
  - [ ] Rà soát Git cuối và commit bàn giao
