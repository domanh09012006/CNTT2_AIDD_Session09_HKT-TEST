import { useState } from "react";
import { formatVnd, KENNEL_PRICES } from "../utils/formatters";

const INITIAL_FORM = {
  petName: "",
  ownerName: "",
  kennelType: "SMALL",
  checkInDate: "2026-12-24",
  nights: "2",
};

export default function CreateStayForm({ today, onCreate, submitting }) {
  const [form, setForm] = useState(INITIAL_FORM);

  const parsedNights = Number(form.nights);
  const previewTotal =
    Number.isInteger(parsedNights) && parsedNights >= 1
      ? (KENNEL_PRICES[form.kennelType] || 0) * parsedNights
      : 0;

  async function handleSubmit(event) {
    event.preventDefault();
    const nightsValue = Number(form.nights);
    const success = await onCreate({
      petName: form.petName,
      ownerName: form.ownerName,
      kennelType: form.kennelType,
      checkInDate: form.checkInDate,
      nights: Number.isNaN(nightsValue) ? null : nightsValue,
    });
    if (success) {
      setForm((prev) => ({
        ...INITIAL_FORM,
        kennelType: prev.kennelType,
        checkInDate: prev.checkInDate,
      }));
    }
  }

  return (
    <section className="card">
      <div className="card-header">
        <div>
          <h2>Tạo đơn lưu trú mới</h2>
          <p className="card-desc">
            Giá niêm yết: SMALL 200.000 ₫/đêm · LARGE 250.000 ₫/đêm · Tối đa 4 chuồng BOOKED mỗi loại/ngày.
          </p>
        </div>
        <div className="price-preview">
          <span>Tạm tính:</span>
          <strong>{formatVnd(previewTotal)}</strong>
        </div>
      </div>

      <form className="form-grid" onSubmit={handleSubmit} noValidate>
        <label className="field">
          <span>Tên thú cưng</span>
          <input
            type="text"
            placeholder="Ví dụ: Milo"
            value={form.petName}
            onChange={(e) => setForm({ ...form, petName: e.target.value })}
          />
        </label>

        <label className="field">
          <span>Tên chủ nuôi</span>
          <input
            type="text"
            placeholder="Ví dụ: Nguyễn Minh Anh"
            value={form.ownerName}
            onChange={(e) => setForm({ ...form, ownerName: e.target.value })}
          />
        </label>

        <label className="field">
          <span>Loại chuồng</span>
          <select
            value={form.kennelType}
            onChange={(e) => setForm({ ...form, kennelType: e.target.value })}
          >
            <option value="SMALL">SMALL (200.000 ₫/đêm)</option>
            <option value="LARGE">LARGE (250.000 ₫/đêm)</option>
          </select>
        </label>

        <label className="field">
          <span>Ngày nhận chuồng</span>
          <input
            type="date"
            min={today || "2026-12-20"}
            value={form.checkInDate}
            onChange={(e) => setForm({ ...form, checkInDate: e.target.value })}
          />
        </label>

        <label className="field">
          <span>Số đêm (1 – 30)</span>
          <input
            type="number"
            min="1"
            max="30"
            step="1"
            value={form.nights}
            onChange={(e) => setForm({ ...form, nights: e.target.value })}
          />
        </label>

        <div className="field field-submit">
          <span>&nbsp;</span>
          <button type="submit" className="btn-primary" disabled={submitting}>
            {submitting ? "Đang lưu..." : "Tạo đơn lưu trú"}
          </button>
        </div>
      </form>
    </section>
  );
}
