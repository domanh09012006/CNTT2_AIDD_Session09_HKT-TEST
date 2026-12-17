import { useEffect, useState } from "react";
import { estimateLoyaltyDiscount, formatDateVi, formatVnd } from "../utils/formatters";

export default function CompleteStayModal({ stay, onSubmit, onClose, submitting }) {
  const [loyaltyCode, setLoyaltyCode] = useState("");
  const [localError, setLocalError] = useState("");

  useEffect(() => {
    if (stay) {
      setLoyaltyCode("");
      setLocalError("");
    }
  }, [stay]);

  if (!stay) {
    return null;
  }

  const preview = estimateLoyaltyDiscount(stay.totalPrice, stay.nights, loyaltyCode);
  const previewFinalAmount = stay.totalPrice + (stay.totalFee || 0) - preview.discount;

  async function handleSubmit(event) {
    event.preventDefault();
    setLocalError("");
    try {
      await onSubmit(stay.id, loyaltyCode);
      onClose();
    } catch (err) {
      setLocalError(err.message);
    }
  }

  return (
    <div className="modal-backdrop" role="dialog" aria-modal="true">
      <div className="modal-card">
        <div className="modal-header">
          <div>
            <h3>Hoàn tất thanh toán — Đơn #{stay.id} ({stay.petName})</h3>
            <p className="card-desc">
              Chủ nuôi: <strong>{stay.ownerName}</strong> · Nhận chuồng:{" "}
              <strong>{formatDateVi(stay.checkInDate)}</strong> · {stay.nights} đêm
            </p>
          </div>
          <button type="button" className="modal-close" onClick={onClose} aria-label="Đóng">
            ×
          </button>
        </div>

        {localError && <div className="banner err">{localError}</div>}

        <form onSubmit={handleSubmit} className="modal-form">
          <label className="field">
            <span>Mã ưu đãi (tùy chọn)</span>
            <input
              type="text"
              placeholder="Nhập PAW10 hoặc để trống"
              value={loyaltyCode}
              onChange={(e) => setLoyaltyCode(e.target.value)}
            />
          </label>
          <p className={`hint-text ${!preview.valid ? "text-err" : ""}`}>
            {preview.message ||
              "Mã PAW10 giảm 10% giá gốc (tối đa 100.000 ₫) cho đơn từ 2 đêm trở lên."}
          </p>

          <div className="receipt-box">
            <div className="receipt-row">
              <span>Giá gốc ({stay.nights} đêm):</span>
              <strong>{formatVnd(stay.totalPrice)}</strong>
            </div>
            <div className="receipt-row">
              <span>Tổng phí đổi lịch:</span>
              <strong>{formatVnd(stay.totalFee || 0)}</strong>
            </div>
            <div className="receipt-row">
              <span>Giảm giá ưu đãi:</span>
              <strong className="text-teal">- {formatVnd(preview.discount)}</strong>
            </div>
            <div className="receipt-row total">
              <span>Thực thu dự kiến:</span>
              <strong>{formatVnd(previewFinalAmount)}</strong>
            </div>
          </div>

          <div className="modal-actions">
            <button type="button" className="btn-secondary" onClick={onClose}>
              Huỷ bỏ
            </button>
            <button type="submit" className="btn-teal" disabled={submitting}>
              {submitting ? "Đang hoàn tất..." : "Xác nhận hoàn tất thanh toán"}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
