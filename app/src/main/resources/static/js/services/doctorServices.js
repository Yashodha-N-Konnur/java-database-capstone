import { API_BASE_URL } from "../config/config.js";

const DOCTOR_API = API_BASE_URL + "/doctor";

// 1. Get all doctors
export async function getDoctors() {
  try {
    const response = await fetch(DOCTOR_API);
    const data = await response.json();
    return data.doctors || [];
  } catch (error) {
    console.error("Error fetching doctors:", error);
    return [];
  }
}

// 2. Delete a doctor (admin token needed)
export async function deleteDoctor(id, token) {
  try {
    const response = await fetch(`${DOCTOR_API}/${id}/${token}`, { method: "DELETE" });
    const data = await response.json();
    return { success: response.ok, message: data.message };
  } catch (error) {
    console.error("Error deleting doctor:", error);
    return { success: false, message: "Something went wrong" };
  }
}

// 3. Save a new doctor (admin token needed)
export async function saveDoctor(doctor, token) {
  try {
    const response = await fetch(`${DOCTOR_API}/${token}`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(doctor),
    });
    const data = await response.json();
    return { success: response.ok, message: data.message };
  } catch (error) {
    console.error("Error saving doctor:", error);
    return { success: false, message: "Something went wrong" };
  }
}

// 4. Filter doctors by name, time and specialty
export async function filterDoctors(name, time, specialty) {
  try {
    const n = name || "null";
    const t = time || "null";
    const s = specialty || "null";
    const response = await fetch(`${DOCTOR_API}/filter/${n}/${t}/${s}`);
    if (response.ok) {
      return await response.json();
    }
    console.error("Filter failed:", response.status);
    return { doctors: [] };
  } catch (error) {
    alert("Could not filter doctors. Please try again.");
    return { doctors: [] };
  }
}