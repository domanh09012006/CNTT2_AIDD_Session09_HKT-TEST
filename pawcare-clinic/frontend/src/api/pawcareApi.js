const API_BASE = "/api";

async function requestJson(url, options = {}) {
  const response = await fetch(`${API_BASE}${url}`, {
    headers: {
      "Content-Type": "application/json",
      ...(options.headers || {}),
    },
    ...options,
  });

  const text = await response.text();
  let data = null;
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = null;
    }
  }

  if (!response.ok) {
    const message =
      (data && data.error) || `Yêu cầu thất bại với mã trạng thái HTTP ${response.status}.`;
    const error = new Error(message);
    error.status = response.status;
    error.payload = data;
    throw error;
  }

  return data;
}

export function fetchHealth() {
  return requestJson("/health");
}

export function fetchStays({ petName = "", status = "" } = {}) {
  const params = new URLSearchParams();
  if (petName.trim()) {
    params.set("petName", petName);
  }
  if (status) {
    params.set("status", status);
  }
  const query = params.toString();
  return requestJson(query ? `/stays?${query}` : "/stays");
}

export function createStay(payload) {
  return requestJson("/stays", {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

export function cancelStay(stayId) {
  return requestJson(`/stays/${stayId}/cancel`, {
    method: "PATCH",
  });
}

export function rescheduleStay(stayId, newCheckInDate) {
  return requestJson(`/stays/${stayId}/reschedule`, {
    method: "PATCH",
    body: JSON.stringify({ newCheckInDate }),
  });
}

export function fetchStayHistory(stayId) {
  return requestJson(`/stays/${stayId}/history`);
}

export function completeStay(stayId, loyaltyCode) {
  return requestJson(`/stays/${stayId}/complete`, {
    method: "PATCH",
    body: JSON.stringify({ loyaltyCode: loyaltyCode || "" }),
  });
}

export function fetchDailyReport(date) {
  const params = new URLSearchParams();
  if (date) {
    params.set("date", date);
  }
  return requestJson(`/reports/daily?${params.toString()}`);
}
