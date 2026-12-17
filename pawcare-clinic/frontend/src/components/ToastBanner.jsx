export default function ToastBanner({ banner, onClose }) {
  if (!banner) {
    return null;
  }

  return (
    <div className={`banner ${banner.type === "ok" ? "ok" : "err"}`} role="alert">
      <span>{banner.text}</span>
      <button type="button" className="banner-close" onClick={onClose} aria-label="Đóng thông báo">
        ×
      </button>
    </div>
  );
}
