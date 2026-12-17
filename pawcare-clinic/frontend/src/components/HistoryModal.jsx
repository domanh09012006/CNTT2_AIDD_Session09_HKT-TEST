import { useEffect, useState } from "react";
import { fetchStayHistory } from "../api/pawcareApi";
import { formatDateVi, formatVnd } from "../utils/formatters";

export default function HistoryModal({ stay, onClose }) {
  const [history, setHistory] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    if (!stay) {
      return;
    }
    let cancelled = false;
    setLoading(true);
    setError("");
    fetchStayHistory(stay.id)
      .then((data) => {
        if (!cancelled) {
          setHistory(Array.isArray(data) ? data : []);
        }
      })
      .catch((err) => {
        if (!cancelled) {
          setError(err.message);
        }
      })
      .finally(() => {
        if (!cancelled) {
          setLoading(false);
        }
      });

    return () => {
      cancelled = true;
    };
  }, [stay]);

  if (!stay) {
    return null;
  }

  return (
    <div className="modal-backdrop" role="dialog" aria-modal="true">
      <div className="modal-card modal-wide">
        <div className="modal-header">
          <div>
            <h3>Lịch sử đổi lịch — Đơn #{stay.id} ({stay.petName})</h3>
            <p className="card-desc">
              Số lần đã đổi: <strong>{stay.rescheduleCount} / 2</strong> · Tổng phí tích lũy:{" "}
              <strong>{formatVnd(stay.totalFee || 0)}</strong>
            </p>
          </div>
          <button type="button" className="modal-close" onClick={onClose} aria-label="Đóng">
            ×
          </button>
        </div>

        {loading && <div className="state-box">Đang tải lịch sử đổi lịch...</div>}
        {error && <div className="banner err">{error}</div>}

        {!loading && !error && history.length === 0 && (
          <div className="state-box">Đơn lưu trú này chưa có lần đổi lịch nào.</div>
        )}

        {!loading && !error && history.length > 0 && (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Lần / ID</th>
                  <th>Ngày cũ</th>
                  <th>Ngày mới</th>
                  <th>Số ngày báo trước</th>
                  <th>Phí phát sinh</th>
                  <th>Ngày thực hiện</th>
                </tr>
              </thead>
              <tbody>
                {history.map((item, idx) => (
                  <tr key={item.id}>
                    <td>Lần {idx + 1} (#{item.id})</td>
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
        )}

        <div className="modal-actions">
          <button type="button" className="btn-primary" onClick={onClose}>
            Đóng
          </button>
        </div>
      </div>
    </div>
  );
}
