const vndFormatter = new Intl.NumberFormat("vi-VN");

export const KENNEL_PRICES = {
  SMALL: 200000,
  LARGE: 250000,
};

export const STATUS_LABELS = {
  BOOKED: "Đang đặt",
  CANCELLED: "Đã huỷ",
  COMPLETED: "Hoàn tất",
};

export function formatVnd(amount) {
  const safeValue = Number.isFinite(Number(amount)) ? Number(amount) : 0;
  return `${vndFormatter.format(safeValue)} ₫`;
}

/**
 * Formats ISO YYYY-MM-DD to DD/MM/YYYY without Date object timezone shifts.
 */
export function formatDateVi(isoDate) {
  if (!isoDate || typeof isoDate !== "string") {
    return "—";
  }
  const parts = isoDate.split("-");
  if (parts.length !== 3) {
    return isoDate;
  }
  const [year, month, day] = parts;
  return `${day}/${month}/${year}`;
}

export function diffDaysIso(fromIso, toIso) {
  if (!fromIso || !toIso) {
    return null;
  }
  const fromParts = fromIso.split("-").map(Number);
  const toParts = toIso.split("-").map(Number);
  if (fromParts.length !== 3 || toParts.length !== 3) {
    return null;
  }
  const fromUtc = Date.UTC(fromParts[0], fromParts[1] - 1, fromParts[2]);
  const toUtc = Date.UTC(toParts[0], toParts[1] - 1, toParts[2]);
  return Math.round((toUtc - fromUtc) / 86400000);
}

export function estimateRescheduleFee(totalPrice, daysNotice) {
  if (daysNotice === null || daysNotice < 0) {
    return null;
  }
  if (daysNotice >= 3) {
    return 0;
  }
  const rate = daysNotice === 0 ? 0.3 : 0.15;
  return Math.round(totalPrice * rate);
}

export function estimateLoyaltyDiscount(totalPrice, nights, loyaltyCode) {
  const trimmed = (loyaltyCode || "").trim();
  if (!trimmed) {
    return { valid: true, discount: 0, message: "" };
  }
  if (trimmed !== "PAW10") {
    return { valid: false, discount: 0, message: "Mã ưu đãi không hợp lệ (chỉ hỗ trợ PAW10)." };
  }
  if (nights < 2) {
    return {
      valid: false,
      discount: 0,
      message: "Mã PAW10 chỉ áp dụng cho đơn từ 2 đêm trở lên.",
    };
  }
  return {
    valid: true,
    discount: Math.min(Math.round(totalPrice * 0.1), 100000),
    message: "Áp dụng giảm 10% giá gốc (tối đa 100.000 ₫).",
  };
}
