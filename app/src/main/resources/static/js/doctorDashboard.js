import { API_BASE_URL } from "/js/config/config.js";

const token = localStorage.getItem("token") || window.location.pathname.split("/").pop();
const body = document.getElementById("apptBody");
const dateInput = document.getElementById("apptDate");
const nameInput = document.getElementById("patientSearch");
const rxBox = document.getElementById("rxBox");
let currentAppt = null;

dateInput.value = new Date().toISOString().slice(0, 10);

function esc(s) {
  return String(s ?? "").replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
}

async function loadAppointments() {
  const name = nameInput.value.trim() || "null";
  try {
    const res = await fetch(`${API_BASE_URL}/appointments/${dateInput.value}/${encodeURIComponent(name)}/${token}`);
    if (!res.ok) {
      body.innerHTML = '<tr><td colspan="5">Could not load appointments (login again?).</td></tr>';
      return;
    }
    const data = await res.json();
    const list = data.appointments || [];
    if (list.length === 0) {
      body.innerHTML = '<tr><td colspan="5">No appointments for this day.</td></tr>';
      return;
    }
    body.innerHTML = list.map((a, i) => `
      <tr>
        <td>${esc(a.patientName ?? a.patient?.name)}</td>
        <td>${esc(a.patientPhone ?? a.patient?.phone)}</td>
        <td>${esc(a.patientEmail ?? a.patient?.email)}</td>
        <td>${esc(a.appointmentTimeOnly ?? a.appointmentTime)}</td>
        <td><button data-i="${i}">Prescription</button></td>
      </tr>`).join("");
    body.querySelectorAll("button[data-i]").forEach((btn) =>
      btn.addEventListener("click", () => openRx(list[btn.dataset.i]))
    );
  } catch (err) {
    console.error(err);
    body.innerHTML = '<tr><td colspan="5">Something went wrong.</td></tr>';
  }
}

function openRx(appt) {
  currentAppt = appt;
  document.getElementById("rxPatient").value = appt.patientName ?? appt.patient?.name ?? "";
  document.getElementById("rxAppt").textContent = appt.id;
  rxBox.style.display = "block";
}

document.getElementById("rxForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  const f = e.target;
  const payload = {
    patientName: f.patientName.value,
    appointmentId: currentAppt.id,
    medication: f.medication.value,
    dosage: f.dosage.value,
    doctorNotes: f.doctorNotes.value,
  };
  try {
    const res = await fetch(`${API_BASE_URL}/prescription/${token}`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    });
    const data = await res.json();
    alert(data.message || (res.ok ? "Saved" : "Failed"));
    if (res.ok) {
      f.reset();
      rxBox.style.display = "none";
      loadAppointments();
    }
  } catch (err) {
    console.error(err);
    alert("Something went wrong.");
  }
});

document.getElementById("rxCancel").addEventListener("click", () => (rxBox.style.display = "none"));
dateInput.addEventListener("change", loadAppointments);
nameInput.addEventListener("input", loadAppointments);
document.getElementById("logoutBtn").addEventListener("click", () => {
  localStorage.removeItem("token");
  localStorage.removeItem("userRole");
  window.location.href = "/";
});

loadAppointments();