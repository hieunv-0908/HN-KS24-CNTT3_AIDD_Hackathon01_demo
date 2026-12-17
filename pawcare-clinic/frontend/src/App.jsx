import { useEffect, useState } from "react";
import {
  cancelStay,
  completeStay,
  createStay,
  fetchDailyReport,
  fetchHealth,
  fetchReschedules,
  fetchStays,
  rescheduleStay,
} from "./api/staysApi";

const INITIAL_FORM = {
  petName: "",
  ownerName: "",
  kennelType: "SMALL",
  checkInDate: "2026-12-24",
  nights: 2,
};

export default function App() {
  const [today, setToday] = useState("...");
  const [stays, setStays] = useState([]);
  const [form, setForm] = useState(INITIAL_FORM);
  const [statusFilter, setStatusFilter] = useState("");
  const [petNameFilter, setPetNameFilter] = useState("");
  const [banner, setBanner] = useState(null);
  const [rescheduleTarget, setRescheduleTarget] = useState(null);
  const [newDateInput, setNewDateInput] = useState("");
  const [historyModal, setHistoryModal] = useState(null);
  const [completeTarget, setCompleteTarget] = useState(null);
  const [loyaltyCodeInput, setLoyaltyCodeInput] = useState("");
  const [reportDate, setReportDate] = useState("2026-12-19");
  const [dailyReport, setDailyReport] = useState(null);

  async function refreshList(nextStatus = statusFilter, nextPetName = petNameFilter) {
    try {
      const [healthData, staysData] = await Promise.all([
        fetchHealth(),
        fetchStays({ status: nextStatus, petName: nextPetName }),
      ]);
      setToday(healthData.today);
      setStays(staysData.stays);
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  useEffect(() => {
    refreshList();
  }, []);

  async function handleCreate(event) {
    event.preventDefault();
    try {
      const data = await createStay({ ...form, nights: Number(form.nights) });
      setBanner({ type: "ok", text: `Đã tạo đơn #${data.stay.id}` });
      setForm(INITIAL_FORM);
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handleCancel(stayId) {
    try {
      await cancelStay(stayId);
      setBanner({ type: "ok", text: `Đã huỷ đơn #${stayId}` });
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handleRescheduleSubmit(event) {
    event.preventDefault();
    if (!rescheduleTarget) return;
    try {
      const data = await rescheduleStay(rescheduleTarget.id, newDateInput);
      setBanner({
        type: "ok",
        text: `Đã đổi ngày đơn #${rescheduleTarget.id} (phí: ${data.fee.toLocaleString("vi-VN")} VND)`,
      });
      setRescheduleTarget(null);
      setNewDateInput("");
      if (historyModal && historyModal.stayId === rescheduleTarget.id) {
        setHistoryModal({ stayId: rescheduleTarget.id, petName: rescheduleTarget.petName, items: data.history });
      }
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handleViewHistory(stay) {
    try {
      const data = await fetchReschedules(stay.id);
      setHistoryModal({ stayId: stay.id, petName: stay.petName, items: data.history });
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handleCompleteSubmit(event) {
    event.preventDefault();
    if (!completeTarget) return;
    try {
      const data = await completeStay(completeTarget.id, loyaltyCodeInput);
      setBanner({
        type: "ok",
        text: `Đã hoàn tất đơn #${completeTarget.id} — Thực thu: ${data.stay.finalAmount.toLocaleString("vi-VN")} VND`,
      });
      setCompleteTarget(null);
      setLoyaltyCodeInput("");
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handleLoadReport(event) {
    if (event) event.preventDefault();
    try {
      const data = await fetchDailyReport(reportDate);
      setDailyReport(data);
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  return (
    <div>
      <h1>PawCare - Quản lý lịch lưu trú thú cưng</h1>
      <div className="meta">Ngày hệ thống (TODAY): {today}</div>

      {banner && <div className={`banner ${banner.type}`}>{banner.text}</div>}

      <div className="card">
        <h3>Tạo đơn lưu trú mới</h3>
        <form className="form-grid" onSubmit={handleCreate}>
          <input
            placeholder="Tên thú cưng"
            value={form.petName}
            onChange={(e) => setForm({ ...form, petName: e.target.value })}
            required
          />
          <input
            placeholder="Tên chủ nuôi"
            value={form.ownerName}
            onChange={(e) => setForm({ ...form, ownerName: e.target.value })}
            required
          />
          <select
            value={form.kennelType}
            onChange={(e) => setForm({ ...form, kennelType: e.target.value })}
          >
            <option value="SMALL">Chuồng SMALL (200.000/đêm)</option>
            <option value="LARGE">Chuồng LARGE (250.000/đêm)</option>
          </select>
          <input
            type="date"
            value={form.checkInDate}
            onChange={(e) => setForm({ ...form, checkInDate: e.target.value })}
            required
          />
          <input
            type="number"
            min="1"
            max="30"
            value={form.nights}
            onChange={(e) => setForm({ ...form, nights: e.target.value })}
            required
          />
          <button type="submit">Đặt lịch</button>
        </form>
      </div>

      <div className="card">
        <h3>Danh sách đơn lưu trú</h3>
        <div className="filter-row">
          <input
            placeholder="Tìm tên thú cưng..."
            value={petNameFilter}
            onChange={(e) => setPetNameFilter(e.target.value)}
          />
          <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
            <option value="">Tất cả trạng thái</option>
            <option value="BOOKED">BOOKED</option>
            <option value="CANCELLED">CANCELLED</option>
            <option value="COMPLETED">COMPLETED</option>
          </select>
          <button type="button" onClick={() => refreshList(statusFilter, petNameFilter)}>
            Lọc
          </button>
        </div>

        <table>
          <thead>
            <tr>
              <th>ID</th>
              <th>Thú cưng</th>
              <th>Chủ nuôi</th>
              <th>Chuồng</th>
              <th>Ngày nhận</th>
              <th>Số đêm</th>
              <th>Tổng tiền</th>
              <th>Phí đổi</th>
              <th>Giảm giá</th>
              <th>Thực thu</th>
              <th>Số lần đổi</th>
              <th>Trạng thái</th>
              <th>Thao tác</th>
            </tr>
          </thead>
          <tbody>
            {stays.map((stay) => (
              <tr key={stay.id}>
                <td>{stay.id}</td>
                <td>{stay.petName}</td>
                <td>{stay.ownerName}</td>
                <td>{stay.kennelType}</td>
                <td>{stay.checkInDate}</td>
                <td>{stay.nights}</td>
                <td>{stay.totalPrice.toLocaleString("vi-VN")}</td>
                <td>{(stay.totalFee || 0).toLocaleString("vi-VN")}</td>
                <td>{(stay.discount || 0).toLocaleString("vi-VN")}</td>
                <td>{(stay.finalAmount || 0).toLocaleString("vi-VN")}</td>
                <td>{stay.rescheduleCount || 0}</td>
                <td>{stay.status}</td>
                <td>
                  <div style={{ display: "flex", gap: "6px", flexWrap: "wrap" }}>
                    {stay.status === "BOOKED" && (
                      <>
                        <button
                          type="button"
                          onClick={() => {
                            setCompleteTarget(stay);
                            setLoyaltyCodeInput("");
                          }}
                        >
                          Hoàn tất
                        </button>
                        <button
                          type="button"
                          onClick={() => {
                            setRescheduleTarget(stay);
                            setNewDateInput(stay.checkInDate);
                          }}
                        >
                          Đổi ngày
                        </button>
                        <button type="button" onClick={() => handleCancel(stay.id)}>
                          Huỷ
                        </button>
                      </>
                    )}
                    <button type="button" onClick={() => handleViewHistory(stay)}>
                      Lịch sử
                    </button>
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {completeTarget && (
        <div className="card">
          <h3>
            Hoàn tất đơn #{completeTarget.id} ({completeTarget.petName})
          </h3>
          <form className="filter-row" onSubmit={handleCompleteSubmit}>
            <input
              placeholder="Mã ưu đãi (VD: PAW10, không bắt buộc)"
              value={loyaltyCodeInput}
              onChange={(e) => setLoyaltyCodeInput(e.target.value)}
            />
            <button type="submit">Xác nhận hoàn tất</button>
            <button type="button" onClick={() => setCompleteTarget(null)}>
              Đóng
            </button>
          </form>
        </div>
      )}

      {rescheduleTarget && (
        <div className="card">
          <h3>
            Đổi ngày nhận chuồng — Đơn #{rescheduleTarget.id} ({rescheduleTarget.petName})
          </h3>
          <form className="filter-row" onSubmit={handleRescheduleSubmit}>
            <input
              type="date"
              value={newDateInput}
              onChange={(e) => setNewDateInput(e.target.value)}
              required
            />
            <button type="submit">Xác nhận đổi ngày</button>
            <button type="button" onClick={() => setRescheduleTarget(null)}>
              Đóng
            </button>
          </form>
        </div>
      )}

      {historyModal && (
        <div className="card">
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
            <h3>
              Lịch sử đổi lịch — Đơn #{historyModal.stayId} ({historyModal.petName})
            </h3>
            <button type="button" onClick={() => setHistoryModal(null)}>
              Đóng
            </button>
          </div>
          {historyModal.items.length === 0 ? (
            <p>Chưa có lịch sử đổi lịch nào được ghi nhận.</p>
          ) : (
            <table>
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Ngày cũ</th>
                  <th>Ngày mới</th>
                  <th>Số ngày báo trước</th>
                  <th>Phí (VND)</th>
                  <th>Ngày thực hiện</th>
                </tr>
              </thead>
              <tbody>
                {historyModal.items.map((item) => (
                  <tr key={item.id}>
                    <td>{item.id}</td>
                    <td>{item.oldCheckInDate}</td>
                    <td>{item.newCheckInDate}</td>
                    <td>{item.noticeDays}</td>
                    <td>{item.fee.toLocaleString("vi-VN")}</td>
                    <td>{item.rescheduledDate}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      )}

      <div className="card">
        <h3>Báo cáo theo ngày</h3>
        <form className="filter-row" onSubmit={handleLoadReport}>
          <input
            type="date"
            value={reportDate}
            onChange={(e) => setReportDate(e.target.value)}
            required
          />
          <button type="submit">Xem báo cáo</button>
        </form>
        {dailyReport && (
          <div style={{ marginTop: "12px" }}>
            <p>
              <strong>Ngày {dailyReport.date}</strong>
            </p>
            <p>
              Công suất SMALL: {dailyReport.capacity.small.booked}/{dailyReport.capacity.small.total} (còn trống{" "}
              {dailyReport.capacity.small.available}) | Công suất LARGE: {dailyReport.capacity.large.booked}/
              {dailyReport.capacity.large.total} (còn trống {dailyReport.capacity.large.available})
            </p>
            <p>
              Doanh thu: {dailyReport.revenue.completedCount} đơn hoàn tất | Tổng tiền phòng:{" "}
              {dailyReport.revenue.totalPrice.toLocaleString("vi-VN")} | Tổng phí đổi:{" "}
              {dailyReport.revenue.totalFee.toLocaleString("vi-VN")} | Tổng giảm giá:{" "}
              {dailyReport.revenue.discount.toLocaleString("vi-VN")} | Tổng thực thu:{" "}
              {dailyReport.revenue.finalAmount.toLocaleString("vi-VN")} VND
            </p>
          </div>
        )}
      </div>
    </div>
  );
}
