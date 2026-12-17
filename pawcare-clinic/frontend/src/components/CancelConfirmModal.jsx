import { useState } from "react";
import { formatDateVi, formatVnd } from "../utils/formatters";

export default function CancelConfirmModal({ stay, onConfirm, onClose, submitting }) {
  const [localError, setLocalError] = useState("");

  if (!stay) {
    return null;
  }

  async function handleConfirm() {
    setLocalError("");
    try {
      await onConfirm(stay.id);
      onClose();
    } catch (err) {
      setLocalError(err.message);
    }
  }

  return (
    <div className="modal-backdrop" role="dialog" aria-modal="true">
      <div className="modal-card">
        <div className="modal-header">
          <h3>Xác nhận huỷ đơn #{stay.id}</h3>
          <button type="button" className="modal-close" onClick={onClose} aria-label="Đóng">
            ×
          </button>
        </div>

        {localError && <div className="banner err">{localError}</div>}

        <p className="confirm-text">
          Bạn có chắc muốn huỷ đơn lưu trú của thú cưng <strong>{stay.petName}</strong> (chủ nuôi:{" "}
          <strong>{stay.ownerName}</strong>, ngày nhận{" "}
          <strong>{formatDateVi(stay.checkInDate)}</strong>, giá gốc{" "}
          <strong>{formatVnd(stay.totalPrice)}</strong>)?
        </p>
        <p className="hint-text">
          Bản ghi vẫn được lưu trong MySQL với trạng thái <code>CANCELLED</code> và sẽ giải phóng chỗ trống cho ngày đó.
        </p>

        <div className="modal-actions">
          <button type="button" className="btn-secondary" onClick={onClose}>
            Giữ lại đơn
          </button>
          <button type="button" className="btn-danger" onClick={handleConfirm} disabled={submitting}>
            {submitting ? "Đang huỷ..." : "Xác nhận huỷ đơn"}
          </button>
        </div>
      </div>
    </div>
  );
}
