package com.project.back_end.services;

import com.project.back_end.models.Doctor;
import java.util.List;
import com.project.back_end.models.Appointment;
import com.project.back_end.repo.AppointmentRepository;
import com.project.back_end.DTO.Login;
import com.project.back_end.models.Admin;
import com.project.back_end.models.Patient;
import com.project.back_end.repo.AdminRepository;
import com.project.back_end.repo.DoctorRepository;
import com.project.back_end.repo.PatientRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.HashMap;
import java.util.Map;

@org.springframework.stereotype.Service
public class Service {

              private final TokenService tokenService;
    private final AdminRepository adminRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final PatientService patientService;
    private final AppointmentRepository appointmentRepository;
    private final DoctorService doctorService;

    public Service(TokenService tokenService,
                   AdminRepository adminRepository,
                   DoctorRepository doctorRepository,
                   PatientRepository patientRepository,
                   PatientService patientService,
                   AppointmentRepository appointmentRepository,
                   DoctorService doctorService) {
        this.tokenService = tokenService;
        this.adminRepository = adminRepository;
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
        this.patientService = patientService;
        this.appointmentRepository = appointmentRepository;
        this.doctorService = doctorService;
    }
    

    // Empty map with 200 = token is valid. Message with 401 = token is not valid.
    public ResponseEntity<Map<String, String>> validateToken(String token, String user) {
        Map<String, String> response = new HashMap<>();
        if (!tokenService.validateToken(token, user)) {
            response.put("message", "Invalid or expired token");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }
        return ResponseEntity.ok(response);
    }

    public ResponseEntity<Map<String, String>> validateAdmin(Admin receivedAdmin) {
        Map<String, String> response = new HashMap<>();
        try {
            Admin admin = adminRepository.findByUsername(receivedAdmin.getUsername());
            if (admin == null || !admin.getPassword().equals(receivedAdmin.getPassword())) {
                response.put("message", "Invalid username or password");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }
            response.put("token", tokenService.generateToken(admin.getUsername()));
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("message", "Internal server error");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    // true = no patient with this email or phone yet, so registration is allowed
    public boolean validatePatient(Patient patient) {
        return patientRepository.findByEmailOrPhone(patient.getEmail(), patient.getPhone()) == null;
    }

    public ResponseEntity<Map<String, String>> validatePatientLogin(Login login) {
        Map<String, String> response = new HashMap<>();
        try {
            Patient patient = patientRepository.findByEmail(login.getEmail());
            if (patient == null || !patient.getPassword().equals(login.getPassword())) {
                response.put("message", "Invalid email or password");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }
            response.put("token", tokenService.generateToken(patient.getEmail()));
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("message", "Internal server error");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }
        public ResponseEntity<Map<String, Object>> filterPatient(String condition, String name, String token) {
        Map<String, Object> response = new HashMap<>();
        try {
            String email = tokenService.extractEmail(token);
            Patient patient = patientRepository.findByEmail(email);

            if (patient == null) {
                response.put("message", "Patient not found");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }

            Long patientId = patient.getId();
            boolean hasCondition = condition != null && !condition.isBlank()
                    && !"null".equalsIgnoreCase(condition);
            boolean hasName = name != null && !name.isBlank()
                    && !"null".equalsIgnoreCase(name);

            if (hasCondition && hasName) {
                return patientService.filterByDoctorAndCondition(condition, name, patientId);
            } else if (hasCondition) {
                return patientService.filterByCondition(condition, patientId);
            } else if (hasName) {
                return patientService.filterByDoctor(name, patientId);
            } else {
                return patientService.getPatientAppointment(patientId);
            }
        } catch (Exception e) {
            response.put("message", "Could not filter appointments");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }
        // 1 = ok to book, 0 = time already taken, -1 = doctor does not exist
    public int validateAppointment(Appointment appointment) {
        if (appointment.getDoctor() == null
                || doctorRepository.findById(appointment.getDoctor().getId()).isEmpty()) {
            return -1;
        }

        boolean slotTaken = !appointmentRepository
                .findByDoctorIdAndAppointmentTimeBetween(
                        appointment.getDoctor().getId(),
                        appointment.getAppointmentTime(),
                        appointment.getAppointmentTime())
                .isEmpty();

        return slotTaken ? 0 : 1;
    }
        // Picks the right DoctorService filter depending on which boxes were filled in
    public ResponseEntity<Map<String, Object>> filterDoctor(String name, String time, String specialty) {
        Map<String, Object> response = new HashMap<>();
        try {
            boolean hasName = hasText(name);
            boolean hasTime = hasText(time);
            boolean hasSpecialty = hasText(specialty);

            List<Doctor> doctors;
            if (hasName && hasSpecialty && hasTime) {
                doctors = doctorService.filterDoctorsByNameSpecilityandTime(name, specialty, time);
            } else if (hasName && hasTime) {
                doctors = doctorService.filterDoctorByNameAndTime(name, time);
            } else if (hasName && hasSpecialty) {
                doctors = doctorService.filterDoctorByNameAndSpecility(name, specialty);
            } else if (hasTime && hasSpecialty) {
                doctors = doctorService.filterDoctorByTimeAndSpecility(specialty, time);
            } else if (hasName) {
                doctors = doctorService.findDoctorByName(name);
            } else if (hasSpecialty) {
                doctors = doctorService.filterDoctorBySpecility(specialty);
            } else if (hasTime) {
                doctors = doctorService.filterDoctorsByTime(time);
            } else {
                doctors = doctorService.getDoctors();
            }

            response.put("doctors", doctors);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("message", "Could not filter doctors");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    // The front-end sends the word "null" when a filter box is empty
    private boolean hasText(String value) {
        return value != null && !value.isBlank() && !"null".equalsIgnoreCase(value);
    }
    
}