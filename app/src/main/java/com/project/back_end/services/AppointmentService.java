package com.project.back_end.services;

import com.project.back_end.DTO.AppointmentDTO;
import com.project.back_end.models.Doctor;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import com.project.back_end.models.Appointment;
import com.project.back_end.models.Patient;
import com.project.back_end.repo.AppointmentRepository;
import com.project.back_end.repo.DoctorRepository;
import com.project.back_end.repo.PatientRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Service
public class AppointmentService {

    private static final Logger logger = LoggerFactory.getLogger(AppointmentService.class);

    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final TokenService tokenService;
    private final com.project.back_end.services.Service service;

    public AppointmentService(AppointmentRepository appointmentRepository,
                              PatientRepository patientRepository,
                              DoctorRepository doctorRepository,
                              TokenService tokenService,
                              com.project.back_end.services.Service service) {
        this.appointmentRepository = appointmentRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.tokenService = tokenService;
        this.service = service;
    }

    // Saves a new appointment. Returns 1 if saved, 0 if something went wrong.
    @Transactional
    public int bookAppointment(Appointment appointment) {
        try {
            appointmentRepository.save(appointment);
            return 1;
        } catch (Exception e) {
            logger.error("Error booking appointment: {}", e.getMessage());
            return 0;
        }
    }

    // Deletes an appointment, but only if it belongs to the patient asking
    @Transactional
    public ResponseEntity<Map<String, String>> cancelAppointment(long id, String token) {
        Map<String, String> response = new HashMap<>();
        try {
            Optional<Appointment> found = appointmentRepository.findById(id);
            if (found.isEmpty()) {
                response.put("message", "Appointment not found");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }

            Appointment appointment = found.get();
            String email = tokenService.extractEmail(token);
            Patient patient = patientRepository.findByEmail(email);

            if (patient == null || !appointment.getPatient().getId().equals(patient.getId())) {
                response.put("message", "You can cancel only your own appointments");
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
            }

            appointmentRepository.delete(appointment);
            response.put("message", "Appointment cancelled successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Error cancelling appointment: {}", e.getMessage());
            response.put("message", "Could not cancel appointment");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
        
    }
        // Turns one Appointment into a safe "appointment card"
    private AppointmentDTO toDTO(Appointment a) {
        return new AppointmentDTO(
                a.getId(),
                a.getDoctor().getId(),
                a.getDoctor().getName(),
                a.getPatient().getId(),
                a.getPatient().getName(),
                a.getPatient().getEmail(),
                a.getPatient().getPhone(),
                a.getPatient().getAddress(),
                a.getAppointmentTime(),
                a.getStatus());
    }

    // A doctor's appointments on one day, optionally filtered by patient name
    @Transactional
    public ResponseEntity<Map<String, Object>> getAppointments(String patientName, LocalDate date, String token) {
        Map<String, Object> response = new HashMap<>();
        try {
            String email = tokenService.extractEmail(token);
            Doctor doctor = doctorRepository.findByEmail(email);

            if (doctor == null) {
                response.put("message", "Doctor not found");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }

            LocalDateTime start = date.atStartOfDay();
            LocalDateTime end = date.plusDays(1).atStartOfDay();

            boolean hasName = patientName != null && !patientName.isBlank()
                    && !"null".equalsIgnoreCase(patientName);

            List<Appointment> found;
            if (hasName) {
                found = appointmentRepository
                        .findByDoctorIdAndPatient_NameContainingIgnoreCaseAndAppointmentTimeBetween(
                                doctor.getId(), patientName, start, end);
            } else {
                found = appointmentRepository
                        .findByDoctorIdAndAppointmentTimeBetween(doctor.getId(), start, end);
            }

            List<AppointmentDTO> appointments = found.stream()
                    .map(this::toDTO)
                    .collect(Collectors.toList());

            response.put("appointments", appointments);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Error fetching doctor appointments: {}", e.getMessage());
            response.put("message", "Could not fetch appointments");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    // Changes the status of one appointment (for example, 0 upcoming to 1 completed)
    @Transactional
    public void changeStatus(long id, int status) {
        appointmentRepository.updateStatus(status, id);
    }
        @Transactional
    public ResponseEntity<Map<String, String>> updateAppointment(Appointment appointment, String token) {
        Map<String, String> response = new HashMap<>();
        try {
            // 1. Does the appointment exist?
            Optional<Appointment> found = appointmentRepository.findById(appointment.getId());
            if (found.isEmpty()) {
                response.put("message", "Appointment not found");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }
            Appointment existing = found.get();

            // 2. Does it belong to the patient who is asking?
            String email = tokenService.extractEmail(token);
            Patient patient = patientRepository.findByEmail(email);
            if (patient == null || !existing.getPatient().getId().equals(patient.getId())) {
                response.put("message", "You can update only your own appointments");
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
            }

            // 3. Does the chosen doctor exist?
            Optional<Doctor> doctor = doctorRepository.findById(appointment.getDoctor().getId());
            if (doctor.isEmpty()) {
                response.put("message", "Invalid doctor");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
            }

            // 4. Is that doctor free at that exact time? (ignore this same appointment)
            boolean slotTaken = appointmentRepository
                    .findByDoctorIdAndAppointmentTimeBetween(
                            doctor.get().getId(),
                            appointment.getAppointmentTime(),
                            appointment.getAppointmentTime())
                    .stream()
                    .anyMatch(a -> !a.getId().equals(existing.getId()));
            if (slotTaken) {
                response.put("message", "Time slot is not available");
                return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
            }

            // All good: change only the doctor and the time, then save
            existing.setDoctor(doctor.get());
            existing.setAppointmentTime(appointment.getAppointmentTime());
            appointmentRepository.save(existing);

            response.put("message", "Appointment updated successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Error updating appointment: {}", e.getMessage());
            response.put("message", "Could not update appointment");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }
}