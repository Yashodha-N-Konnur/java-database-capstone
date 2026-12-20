import { getDoctors, deleteDoctor, saveDoctor, filterDoctors } from "/js/services/doctorServices.js";

const token = localStorage.getItem("token") || window.location.pathname.split("/").pop();
const list = document.getElementById("doctorList");

function esc(s) {
  return String(s ?? "").replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
}

function render(doctors) {
  if (!doctors || doctors.length === 0) {
    list.innerHTML = '<p class="empty">No doctors found.</p>';
    return;
  }
  list.innerHTML = doctors.map((d) => `
    <div class="card">
      <h3>Dr. ${esc(d.name)}</h3>
      <p><b>Specialty:</b> ${esc(d.specialty)}</p>
      <p><b>Email:</b> ${esc(d.email)}</p>
      <p><b>Phone:</b> ${esc(d.phone)}</p>
      <p><b>Times:</b> ${esc((d.availableTimes || []).join(", "))}</p>
      <button class="danger" data-id="${esc(d.id)}">Delete</button>
    </div>`).join("");
  list.querySelectorAll("button[data-id]").forEach((btn) =>
    btn.addEventListener("click", async () => {
      if (!confirm("Delete this doctor and their appointments?")) return;
      const result = await deleteDoctor(btn.dataset.id, token);
      alert(result.message || (result.success ? "Deleted" : "Failed"));
      if (result.success) load();
    })
  );
}

async function load() {
  render(await getDoctors());
}

async function applyFilter() {
  const name = document.getElementById("searchName").value.trim();
  const time = document.getElementById("filterTime").value;
  const specialty = document.getElementById("filterSpecialty").value.trim();
  const data = await filterDoctors(name, time, specialty);
  render(data.doctors);
}

document.getElementById("searchName").addEventListener("input", applyFilter);
document.getElementById("filterTime").addEventListener("change", applyFilter);
document.getElementById("filterSpecialty").addEventListener("input", applyFilter);

document.getElementById("addDoctorForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  const f = e.target;
  const doctor = {
    name: f.name.value.trim(),
    email: f.email.value.trim(),
    password: f.password.value,
    phone: f.phone.value.trim(),
    specialty: f.specialty.value.trim(),
    availableTimes: f.times.value.split(",").map((t) => t.trim()).filter(Boolean),
  };
  const result = await saveDoctor(doctor, token);
  alert(result.message || (result.success ? "Doctor added" : "Could not add doctor"));
  if (result.success) {
    f.reset();
    load();
  }
});

document.getElementById("logoutBtn").addEventListener("click", () => {
  localStorage.removeItem("token");
  localStorage.removeItem("userRole");
  window.location.href = "/";
});

load();