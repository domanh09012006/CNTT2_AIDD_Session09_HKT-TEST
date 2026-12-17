import { useEffect, useState } from "react";
import { diffDaysIso, estimateRescheduleFee, formatDateVi, formatVnd } from "../utils/formatters";

export default function RescheduleModal({ stay, today, onSubmit, onClose, submitting }) {
  const [newCheckInDate, setNewCheckInDate] = useState("");
  const [localError, setLocalError] = useState("");
  const [result, setResult] = useState(null);

  useEffect(() => {
    if (stay) {
      setNewCheckInDate(stay.checkInDate);
      setLocalError("");
      setResult(null);
    }
  }, [stay]);

  if (!stay) {
    return null;
  }

  const activeStay = result ? result.stay : stay;
  const daysNotice = diffDaysIso(today, stay.checkInDate);
  const estimatedFee = estimateRescheduleFee(stay.totalPrice, daysNotice);

  async function handleSubmit(event) {
    event.preventDefault();
    setLocalError("");
    try {
      const response = await onSubmit(stay.id, newCheckInDate);
      setResult(response);
    } catch (err) {
      setLocalError(err.message);
    }
  }

  return (
    <div className="modal-backdrop" role="dialog" aria-modal="true">
      <div className="modal-card modal-wide">
        <div className="modal-header">
          <div>
            <h3>Đổi ngày nhận chuồng — Đơn #{activeStay.id} ({activeStay.petName})</h3>
            <p className="card-desc">
              Loại chuồng: <strong>{activeStay.kennelType}</strong> · Giá gốc:{" "}
              <strong>{formatVnd(activeStay.totalPrice)}</strong>
            </p>
          </div>
          <button type="button" className="modal-close" onClick={onClose} aria-label="Đóng">
            ×
          </button>
        </div>

        <div className="info-grid">
          <div className="info-pill">
            <span>Ngày nhận hiện tại</span>
            <strong>{formatDateVi(activeStay.checkInDate)}</strong>
          </div>
          <div className="info-pill">
            <span>Số lần đã đổi</span>
            <strong>{activeStay.rescheduleCount} / 2</strong>
          </div>
          <div className="info-pill">
            <span>Tổng phí tích lũy</span>
            <strong>{formatVnd(activeStay.totalFee)}</strong>
          </div>
          <div className="info-pill">
            <span>{result ? "Phí vừa phát sinh" : "Ước tính phí lần này"}</span>
            <strong>
              {result
                ? formatVnd(result.fee)
                : estimatedFee === null
                  ? "Không hợp lệ (< TODAY)"
                  : `${formatVnd(estimatedFee)} (báo trước ${daysNotice} ngày)`}
            </strong>
          </div>
        </div>

        {localError && <div className="banner err">{localError}</div>}

        {result && (
          <div className="banner ok">
            Đổi lịch thành công sang {formatDateVi(result.stay.checkInDate)}. Phí lần này:{" "}
            <strong>{formatVnd(result.fee)}</strong> · Tổng phí tích lũy:{" "}
            <strong>{formatVnd(result.stay.totalFee)}</strong>.
          </div>
        )}

        {!result ? (
          <form onSubmit={handleSubmit} className="modal-form">
            <label className="field">
              <span>Chọn ngày nhận chuồng mới</span>
              <input
                type="date"
                min={today || "2026-12-20"}
                value={newCheckInDate}
                onChange={(e) => setNewCheckInDate(e.target.value)}
              />
            </label>
            <p className="hint-text">
              Quy tắc phí (tính từ {formatDateVi(today)} đến ngày nhận cũ {formatDateVi(stay.checkInDate)}):
              ≥ 3 ngày miễn phí; 1–2 ngày phí 15%; cùng ngày (0 ngày) phí 30%.
            </p>
            <div className="modal-actions">
              <button type="button" className="btn-secondary" onClick={onClose}>
                Huỷ bỏ
              </button>
              <button type="submit" className="btn-primary" disabled={submitting}>
                {submitting ? "Đang xử lý..." : "Xác nhận đổi lịch"}
              </button>
            </div>
          </form>
        ) : (
          <div className="modal-section">
            <h4>Lịch sử đổi lịch sau cập nhật</h4>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>#</th>
                    <th>Ngày cũ</th>
                    <th>Ngày mới</th>
                    <th>Báo trước</th>
                    <th>Phí đổi</th>
                    <th>Ngày thực hiện</th>
                  </tr>
                </thead>
                <tbody>
                  {result.history.map((item) => (
                    <tr key={item.id}>
                      <td>#{item.id}</td>
                      <td>{formatDateVi(item.oldCheckInDate)}</td>
                      <td>{formatDateVi(item.newCheckInDate)}</td>
                      <td>{item.daysNotice} ngày</td>
                      <td>{formatVnd(item.fee)}</td>
                      <td>{formatDateVi(item.performedDate)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <div className="modal-actions">
              <button type="button" className="btn-primary" onClick={onClose}>
                Đóng
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
