package com.project.back_end.services;


import com.project.back_end.DTO.Login;
import com.project.back_end.models.Appointment;
import com.project.back_end.models.Doctor;
import com.project.back_end.repo.AppointmentRepository;
import com.project.back_end.repo.DoctorRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class DoctorService {

    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;
    private final TokenService tokenService;

    public DoctorService(DoctorRepository doctorRepository,
                         AppointmentRepository appointmentRepository,
                         TokenService tokenService) {
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
        this.tokenService = tokenService;
    }

    // 1 = saved, -1 = a doctor with this email already exists, 0 = error
    public int saveDoctor(Doctor doctor) {
        try {
            if (doctorRepository.findByEmail(doctor.getEmail()) != null) {
                return -1;
            }
            doctorRepository.save(doctor);
            return 1;
        } catch (Exception e) {
            return 0;
        }
    }

    // 1 = updated, -1 = doctor not found, 0 = error
    public int updateDoctor(Doctor doctor) {
        try {
            if (doctor.getId() == null || !doctorRepository.existsById(doctor.getId())) {
                return -1;
            }
            doctorRepository.save(doctor);
            return 1;
        } catch (Exception e) {
            return 0;
        }
    }

    @Transactional
    public List<Doctor> getDoctors() {
        List<Doctor> doctors = doctorRepository.findAll();
        // touch the time slots now, while the database session is still open
        doctors.forEach(d -> d.getAvailableTimes().size());
        return doctors;
    }

    // 1 = deleted, -1 = doctor not found, 0 = error
    @Transactional
    public int deleteDoctor(long id) {
        try {
            if (!doctorRepository.existsById(id)) {
                return -1;
            }
            appointmentRepository.deleteAllByDoctorId(id);
            doctorRepository.deleteById(id);
            return 1;
        } catch (Exception e) {
            return 0;
        }
    }

    public ResponseEntity<Map<String, String>> validateDoctor(Login login) {
        Map<String, String> response = new HashMap<>();
        try {
            Doctor doctor = doctorRepository.findByEmail(login.getEmail());
            if (doctor == null || !doctor.getPassword().equals(login.getPassword())) {
                response.put("message", "Invalid email or password");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }
            response.put("token", tokenService.generateToken(doctor.getEmail()));
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("message", "Internal server error");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }
        // Free slots = the doctor's slots minus the ones already booked on that date
    @Transactional
    public List<String> getDoctorAvailability(Long doctorId, LocalDate date) {
        Doctor doctor = doctorRepository.findById(doctorId).orElse(null);
        if (doctor == null || doctor.getAvailableTimes() == null) {
            return new ArrayList<>();
        }
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.atTime(23, 59, 59);
        List<Appointment> booked =
                appointmentRepository.findByDoctorIdAndAppointmentTimeBetween(doctorId, start, end);

        Set<String> bookedStarts = booked.stream()
                .map(a -> a.getAppointmentTime().toLocalTime().toString())
                .collect(Collectors.toSet());

        List<String> free = new ArrayList<>();
        for (String slot : doctor.getAvailableTimes()) {
            String slotStart = slot.split("-")[0].trim();
            if (!bookedStarts.contains(slotStart)) {
                free.add(slot);
            }
        }
        return free;
    }

    @Transactional
    public List<Doctor> findDoctorByName(String name) {
        return withTimes(doctorRepository.findByNameLike(name));
    }

    @Transactional
    public List<Doctor> filterDoctorsByNameSpecilityandTime(String name, String specialty, String amOrPm) {
        List<Doctor> doctors = doctorRepository
                .findByNameContainingIgnoreCaseAndSpecialtyIgnoreCase(name, specialty);
        return filterDoctorByTime(withTimes(doctors), amOrPm);
    }

    @Transactional
    public List<Doctor> filterDoctorByNameAndTime(String name, String amOrPm) {
        return filterDoctorByTime(withTimes(doctorRepository.findByNameLike(name)), amOrPm);
    }

    @Transactional
    public List<Doctor> filterDoctorByNameAndSpecility(String name, String specialty) {
        return withTimes(doctorRepository
                .findByNameContainingIgnoreCaseAndSpecialtyIgnoreCase(name, specialty));
    }

    @Transactional
    public List<Doctor> filterDoctorByTimeAndSpecility(String specialty, String amOrPm) {
        List<Doctor> doctors = doctorRepository.findBySpecialtyIgnoreCase(specialty);
        return filterDoctorByTime(withTimes(doctors), amOrPm);
    }

    @Transactional
    public List<Doctor> filterDoctorBySpecility(String specialty) {
        return withTimes(doctorRepository.findBySpecialtyIgnoreCase(specialty));
    }

    @Transactional
    public List<Doctor> filterDoctorsByTime(String amOrPm) {
        return filterDoctorByTime(withTimes(doctorRepository.findAll()), amOrPm);
    }

    // Keeps only doctors who have at least one slot in the morning (AM) or afternoon (PM)
    public List<Doctor> filterDoctorByTime(List<Doctor> doctors, String amOrPm) {
        return doctors.stream()
                .filter(d -> hasSlotIn(d, amOrPm))
                .collect(Collectors.toList());
    }

    private boolean hasSlotIn(Doctor doctor, String amOrPm) {
        if (doctor.getAvailableTimes() == null) {
            return false;
        }
        for (String slot : doctor.getAvailableTimes()) {
            int hour = Integer.parseInt(slot.trim().split(":")[0]);
            if (amOrPm.equalsIgnoreCase("AM") && hour < 12) {
                return true;
            }
            if (amOrPm.equalsIgnoreCase("PM") && hour >= 12) {
                return true;
            }
        }
        return false;
    }

    // Loads the lazy time slots while the database session is still open
    private List<Doctor> withTimes(List<Doctor> doctors) {
        doctors.forEach(d -> d.getAvailableTimes().size());
        return doctors;
    }
}