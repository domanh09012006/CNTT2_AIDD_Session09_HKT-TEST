import { formatDateVi } from "../utils/formatters";

export default function Header({ today, stays, backendConnected }) {
  const bookedCount = stays.filter((s) => s.status === "BOOKED").length;
  const completedCount = stays.filter((s) => s.status === "COMPLETED").length;
  const cancelledCount = stays.filter((s) => s.status === "CANCELLED").length;

  return (
    <header className="clinic-header">
      <div className="header-top">
        <div>
          <div className="brand-pill">Phòng khám &amp; Lưu trú Thú cưng</div>
          <h1>PawCare Clinic Dashboard</h1>
          <p className="subtitle">
            Quản lý lịch đặt chuồng, đổi lịch tính phí, thanh toán ưu đãi và báo cáo công suất theo ngày.
          </p>
        </div>

        <div className="header-badges">
          <div className="today-card">
            <span className="today-label">Ngày hệ thống (TODAY)</span>
            <strong className="today-value">
              {today ? `${formatDateVi(today)} (${today})` : "Đang tải..."}
            </strong>
          </div>
          <div className={`status-indicator ${backendConnected ? "online" : "offline"}`}>
            <span className="dot" />
            {backendConnected ? "Backend API sẵn sàng" : "Mất kết nối API"}
          </div>
        </div>
      </div>

      <div className="summary-grid">
        <div className="summary-item">
          <span className="summary-label">Tổng đơn hiển thị</span>
          <strong className="summary-number">{stays.length}</strong>
        </div>
        <div className="summary-item booked">
          <span className="summary-label">Đang đặt (BOOKED)</span>
          <strong className="summary-number">{bookedCount}</strong>
        </div>
        <div className="summary-item completed">
          <span className="summary-label">Hoàn tất (COMPLETED)</span>
          <strong className="summary-number">{completedCount}</strong>
        </div>
        <div className="summary-item cancelled">
          <span className="summary-label">Đã huỷ (CANCELLED)</span>
          <strong className="summary-number">{cancelledCount}</strong>
        </div>
      </div>
    </header>
  );
}
