import { formatDateVi, formatVnd, STATUS_LABELS } from "../utils/formatters";

export default function StayTable({
  stays,
  loading,
  error,
  onRetry,
  onOpenReschedule,
  onOpenHistory,
  onOpenComplete,
  onOpenCancel,
}) {
  if (loading && stays.length === 0) {
    return <div className="state-box">Đang tải danh sách đơn lưu trú từ MySQL...</div>;
  }

  if (error) {
    return (
      <div className="state-box error">
        <p>{error}</p>
        <button type="button" className="btn-secondary" onClick={onRetry}>
          Thử tải lại
        </button>
      </div>
    );
  }

  if (stays.length === 0) {
    return (
      <div className="state-box">
        Không tìm thấy đơn lưu trú phù hợp với điều kiện lọc hiện tại.
      </div>
    );
  }

  return (
    <div className="table-wrap">
      <table>
        <thead>
          <tr>
            <th>ID</th>
            <th>Thú cưng</th>
            <th>Chủ nuôi</th>
            <th>Chuồng</th>
            <th>Ngày nhận</th>
            <th>Đêm</th>
            <th>Giá gốc</th>
            <th>Phí đổi</th>
            <th>Số lần đổi</th>
            <th>Giảm giá</th>
            <th>Thực thu</th>
            <th>Trạng thái</th>
            <th>Thao tác</th>
          </tr>
        </thead>
        <tbody>
          {stays.map((stay) => {
            const isBooked = stay.status === "BOOKED";
            return (
              <tr key={stay.id}>
                <td className="mono">#{stay.id}</td>
                <td>
                  <strong>{stay.petName}</strong>
                </td>
                <td>{stay.ownerName}</td>
                <td>
                  <span className={`kennel-badge ${stay.kennelType.toLowerCase()}`}>
                    {stay.kennelType}
                  </span>
                </td>
                <td>{formatDateVi(stay.checkInDate)}</td>
                <td>{stay.nights}</td>
                <td>{formatVnd(stay.totalPrice)}</td>
                <td>{formatVnd(stay.totalFee || 0)}</td>
                <td>{stay.rescheduleCount || 0} / 2</td>
                <td>{formatVnd(stay.discount || 0)}</td>
                <td>
                  {stay.finalAmount !== null && stay.finalAmount !== undefined
                    ? formatVnd(stay.finalAmount)
                    : "—"}
                </td>
                <td>
                  <span className={`status-badge ${stay.status.toLowerCase()}`}>
                    {stay.status} · {STATUS_LABELS[stay.status] || stay.status}
                  </span>
                </td>
                <td>
                  <div className="action-group">
                    <button
                      type="button"
                      className="btn-sm btn-outline"
                      disabled={!isBooked}
                      onClick={() => onOpenReschedule(stay)}
                    >
                      Đổi lịch
                    </button>
                    <button
                      type="button"
                      className="btn-sm btn-teal"
                      disabled={!isBooked}
                      onClick={() => onOpenComplete(stay)}
                    >
                      Hoàn tất
                    </button>
                    <button
                      type="button"
                      className="btn-sm btn-danger"
                      disabled={!isBooked}
                      onClick={() => onOpenCancel(stay)}
                    >
                      Huỷ đơn
                    </button>
                    <button
                      type="button"
                      className="btn-sm btn-secondary"
                      onClick={() => onOpenHistory(stay)}
                    >
                      Lịch sử
                    </button>
                  </div>
                </td>
              </tr>
            );
          })}
        </tbody>
      </table>
    </div>
  );
}
