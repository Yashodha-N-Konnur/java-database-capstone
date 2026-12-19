package com.project.back_end.controllers;

import com.project.back_end.models.Prescription;
import com.project.back_end.services.AppointmentService;
import com.project.back_end.services.PrescriptionService;
import com.project.back_end.services.Service;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("${api.path}prescription")
public class PrescriptionController {

    private final PrescriptionService prescriptionService;
    private final Service service;
    private final AppointmentService appointmentService;

    public PrescriptionController(PrescriptionService prescriptionService,
                                  Service service,
                                  AppointmentService appointmentService) {
        this.prescriptionService = prescriptionService;
        this.service = service;
        this.appointmentService = appointmentService;
    }

    // Doctor saves a prescription for an appointment
    @PostMapping("/{token}")
    public ResponseEntity<Map<String, String>> savePrescription(
            @Valid @RequestBody Prescription prescription,
            @PathVariable String token) {

        ResponseEntity<Map<String, String>> check = service.validateToken(token, "doctor");
        if (check.getStatusCode() != HttpStatus.OK) {
            return check;
        }

        ResponseEntity<Map<String, String>> result = prescriptionService.savePrescription(prescription);

        // Only mark the appointment as completed if the prescription was really saved
        if (result.getStatusCode() == HttpStatus.CREATED) {
            appointmentService.changeStatus(prescription.getAppointmentId(), 1);
        }
        return result;
    }

    // Doctor reads the prescription of one appointment
    @GetMapping("/{appointmentId}/{token}")
    public ResponseEntity<Map<String, Object>> getPrescription(
            @PathVariable Long appointmentId,
            @PathVariable String token) {

        ResponseEntity<Map<String, String>> check = service.validateToken(token, "doctor");
        if (check.getStatusCode() != HttpStatus.OK) {
            Map<String, Object> error = new HashMap<>();
            error.put("message", "Invalid or expired token");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
        }
        return prescriptionService.getPrescription(appointmentId);
    }
}