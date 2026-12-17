import { useCallback, useEffect, useState } from "react";
import {
  cancelStay,
  completeStay,
  createStay,
  fetchDailyReport,
  fetchHealth,
  fetchStays,
  rescheduleStay,
} from "./api/pawcareApi";
import CancelConfirmModal from "./components/CancelConfirmModal";
import CompleteStayModal from "./components/CompleteStayModal";
import CreateStayForm from "./components/CreateStayForm";
import DailyReportPanel from "./components/DailyReportPanel";
import Header from "./components/Header";
import HistoryModal from "./components/HistoryModal";
import RescheduleModal from "./components/RescheduleModal";
import StayFilterBar from "./components/StayFilterBar";
import StayTable from "./components/StayTable";
import ToastBanner from "./components/ToastBanner";
import { formatDateVi } from "./utils/formatters";

export default function App() {
  const [today, setToday] = useState("2026-12-20");
  const [backendConnected, setBackendConnected] = useState(true);
  const [stays, setStays] = useState([]);
  const [staysLoading, setStaysLoading] = useState(true);
  const [staysError, setStaysError] = useState("");
  const [petNameFilter, setPetNameFilter] = useState("");
  const [statusFilter, setStatusFilter] = useState("");

  const [reportDate, setReportDate] = useState("2026-12-26");
  const [report, setReport] = useState(null);
  const [reportLoading, setReportLoading] = useState(false);
  const [reportError, setReportError] = useState("");

  const [banner, setBanner] = useState(null);
  const [submitting, setSubmitting] = useState(false);

  const [rescheduleTarget, setRescheduleTarget] = useState(null);
  const [historyTarget, setHistoryTarget] = useState(null);
  const [completeTarget, setCompleteTarget] = useState(null);
  const [cancelTarget, setCancelTarget] = useState(null);

  const loadStays = useCallback(async (petName, status) => {
    setStaysLoading(true);
    setStaysError("");
    try {
      const data = await fetchStays({ petName, status });
      setStays(Array.isArray(data) ? data : []);
      setBackendConnected(true);
    } catch (err) {
      setStaysError(err.message);
    } finally {
      setStaysLoading(false);
    }
  }, []);

  const loadReport = useCallback(async (date) => {
    setReportLoading(true);
    setReportError("");
    try {
      const data = await fetchDailyReport(date);
      setReport(data);
    } catch (err) {
      setReportError(err.message);
      setReport(null);
    } finally {
      setReportLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchHealth()
      .then((data) => {
        if (data?.today) {
          setToday(data.today);
        }
        setBackendConnected(true);
      })
      .catch(() => {
        setBackendConnected(false);
        setBanner({ type: "err", text: "Chưa kết nối được Backend tại cổng 8080." });
      });

    loadStays("", "");
    loadReport("2026-12-26");
  }, [loadStays, loadReport]);

  async function refreshAll(currentPet = petNameFilter, currentStatus = statusFilter, currentDate = reportDate) {
    await Promise.all([loadStays(currentPet, currentStatus), loadReport(currentDate)]);
  }

  async function handleCreateStay(payload) {
    setSubmitting(true);
    setBanner(null);
    try {
      const created = await createStay(payload);
      setBanner({
        type: "ok",
        text: `Đã tạo đơn #${created.id} cho thú cưng ${created.petName} (${created.kennelType}, ${created.nights} đêm).`,
      });
      await refreshAll();
      return true;
    } catch (err) {
      setBanner({ type: "err", text: err.message });
      return false;
    } finally {
      setSubmitting(false);
    }
  }

  async function handleCancelStay(stayId) {
    setSubmitting(true);
    try {
      const updated = await cancelStay(stayId);
      setBanner({
        type: "ok",
        text: `Đã huỷ đơn #${updated.id} (${updated.petName}).`,
      });
      await refreshAll();
    } finally {
      setSubmitting(false);
    }
  }

  async function handleRescheduleStay(stayId, newCheckInDate) {
    setSubmitting(true);
    try {
      const response = await rescheduleStay(stayId, newCheckInDate);
      setBanner({
        type: "ok",
        text: `Đã đổi lịch đơn #${response.stay.id} (${response.stay.petName}) sang ${formatDateVi(response.stay.checkInDate)}. Phí lần này: ${response.fee.toLocaleString("vi-VN")} ₫.`,
      });
      await refreshAll();
      return response;
    } finally {
      setSubmitting(false);
    }
  }

  async function handleCompleteStay(stayId, loyaltyCode) {
    setSubmitting(true);
    try {
      const updated = await completeStay(stayId, loyaltyCode);
      setBanner({
        type: "ok",
        text: `Đã hoàn tất đơn #${updated.id} (${updated.petName}). Thực thu: ${Number(updated.finalAmount).toLocaleString("vi-VN")} ₫.`,
      });
      await refreshAll();
    } finally {
      setSubmitting(false);
    }
  }

  function handleResetFilters() {
    setPetNameFilter("");
    setStatusFilter("");
    loadStays("", "");
  }

  return (
    <div className="app-shell">
      <Header today={today} stays={stays} backendConnected={backendConnected} />

      <ToastBanner banner={banner} onClose={() => setBanner(null)} />

      <CreateStayForm today={today} onCreate={handleCreateStay} submitting={submitting} />

      <section className="card">
        <div className="card-header">
          <div>
            <h2>Danh sách đơn lưu trú</h2>
            <p className="card-desc">
              Sắp xếp theo mã đơn tăng dần. Tìm kiếm theo tên thú cưng và lọc theo trạng thái.
            </p>
          </div>
        </div>

        <StayFilterBar
          petNameFilter={petNameFilter}
          statusFilter={statusFilter}
          onPetNameChange={setPetNameFilter}
          onStatusChange={(value) => {
            setStatusFilter(value);
            loadStays(petNameFilter, value);
          }}
          onSearch={() => loadStays(petNameFilter, statusFilter)}
          onReset={handleResetFilters}
          loading={staysLoading}
        />

        <StayTable
          stays={stays}
          loading={staysLoading}
          error={staysError}
          onRetry={() => loadStays(petNameFilter, statusFilter)}
          onOpenReschedule={setRescheduleTarget}
          onOpenHistory={setHistoryTarget}
          onOpenComplete={setCompleteTarget}
          onOpenCancel={setCancelTarget}
        />
      </section>

      <DailyReportPanel
        reportDate={reportDate}
        onDateChange={setReportDate}
        onLoadReport={loadReport}
        report={report}
        loading={reportLoading}
        error={reportError}
      />

      <RescheduleModal
        stay={rescheduleTarget}
        today={today}
        onSubmit={handleRescheduleStay}
        onClose={() => setRescheduleTarget(null)}
        submitting={submitting}
      />

      <HistoryModal stay={historyTarget} onClose={() => setHistoryTarget(null)} />

      <CompleteStayModal
        stay={completeTarget}
        onSubmit={handleCompleteStay}
        onClose={() => setCompleteTarget(null)}
        submitting={submitting}
      />

      <CancelConfirmModal
        stay={cancelTarget}
        onConfirm={handleCancelStay}
        onClose={() => setCancelTarget(null)}
        submitting={submitting}
      />
    </div>
  );
}
