import { formatDateVi, formatVnd } from "../utils/formatters";

export default function DailyReportPanel({
  reportDate,
  onDateChange,
  onLoadReport,
  report,
  loading,
  error,
}) {
  const smallCap = report?.capacity?.SMALL || { total: 4, used: 0, available: 4 };
  const largeCap = report?.capacity?.LARGE || { total: 4, used: 0, available: 4 };
  const revenue = report?.revenue || {
    completedCount: 0,
    grossRevenue: 0,
    totalFee: 0,
    totalDiscount: 0,
    netRevenue: 0,
  };

  function handleSubmit(event) {
    event.preventDefault();
    onLoadReport(reportDate);
  }

  return (
    <section className="card">
      <div className="card-header">
        <div>
          <h2>Báo cáo công suất và doanh thu theo ngày</h2>
          <p className="card-desc">
            Công suất đếm đơn BOOKED theo ngày nhận chuồng (tối đa 4/loại). Doanh thu thống kê các đơn COMPLETED có ngày nhận chuồng trùng ngày báo cáo.
          </p>
        </div>
      </div>

      <form className="filter-row" onSubmit={handleSubmit}>
        <input
          type="date"
          aria-label="Ngày báo cáo"
          value={reportDate}
          onChange={(e) => onDateChange(e.target.value)}
        />
        <button type="submit" className="btn-primary" disabled={loading}>
          {loading ? "Đang tải..." : "Xem báo cáo"}
        </button>
      </form>

      {error && <div className="banner err">{error}</div>}

      {report && (
        <div className="report-grid">
          <div className="report-panel">
            <h3>Công suất chuồng ngày {formatDateVi(report.date)}</h3>
            <div className="capacity-list">
              <div className="capacity-card">
                <div className="capacity-top">
                  <strong>Chuồng SMALL</strong>
                  <span>
                    {smallCap.used} / {smallCap.total} đã đặt · Còn trống{" "}
                    <strong>{smallCap.available}</strong>
                  </span>
                </div>
                <div className="progress-track">
                  <div
                    className="progress-fill"
                    style={{ width: `${Math.min(100, (smallCap.used / smallCap.total) * 100)}%` }}
                  />
                </div>
              </div>

              <div className="capacity-card">
                <div className="capacity-top">
                  <strong>Chuồng LARGE</strong>
                  <span>
                    {largeCap.used} / {largeCap.total} đã đặt · Còn trống{" "}
                    <strong>{largeCap.available}</strong>
                  </span>
                </div>
                <div className="progress-track">
                  <div
                    className="progress-fill large"
                    style={{ width: `${Math.min(100, (largeCap.used / largeCap.total) * 100)}%` }}
                  />
                </div>
              </div>
            </div>
          </div>

          <div className="report-panel">
            <h3>Doanh thu hoàn tất ngày {formatDateVi(report.date)}</h3>
            <div className="metrics-grid">
              <div className="metric-box">
                <span>Số đơn hoàn tất</span>
                <strong>{revenue.completedCount}</strong>
              </div>
              <div className="metric-box">
                <span>Doanh thu gốc</span>
                <strong>{formatVnd(revenue.grossRevenue)}</strong>
              </div>
              <div className="metric-box">
                <span>Tổng phí đổi lịch</span>
                <strong>{formatVnd(revenue.totalFee)}</strong>
              </div>
              <div className="metric-box">
                <span>Tổng giảm giá</span>
                <strong>{formatVnd(revenue.totalDiscount)}</strong>
              </div>
              <div className="metric-box highlight">
                <span>Doanh thu thực thu</span>
                <strong>{formatVnd(revenue.netRevenue)}</strong>
              </div>
            </div>
          </div>
        </div>
      )}
    </section>
  );
}
