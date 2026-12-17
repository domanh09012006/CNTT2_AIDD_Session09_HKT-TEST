export default function StayFilterBar({
  petNameFilter,
  statusFilter,
  onPetNameChange,
  onStatusChange,
  onSearch,
  onReset,
  loading,
}) {
  function handleSubmit(event) {
    event.preventDefault();
    onSearch();
  }

  return (
    <form className="filter-row" onSubmit={handleSubmit}>
      <input
        type="text"
        className="filter-search"
        placeholder="Tìm theo tên thú cưng (ví dụ: milo)..."
        value={petNameFilter}
        onChange={(e) => onPetNameChange(e.target.value)}
      />
      <select
        aria-label="Lọc trạng thái"
        value={statusFilter}
        onChange={(e) => onStatusChange(e.target.value)}
      >
        <option value="">Tất cả trạng thái</option>
        <option value="BOOKED">BOOKED (Đang đặt)</option>
        <option value="CANCELLED">CANCELLED (Đã huỷ)</option>
        <option value="COMPLETED">COMPLETED (Hoàn tất)</option>
      </select>
      <button type="submit" className="btn-primary" disabled={loading}>
        {loading ? "Đang tải..." : "Tìm kiếm / Lọc"}
      </button>
      <button type="button" className="btn-secondary" onClick={onReset} disabled={loading}>
        Đặt lại
      </button>
    </form>
  );
}
