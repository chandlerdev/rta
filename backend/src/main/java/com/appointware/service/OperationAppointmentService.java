package com.appointware.service;

import com.appointware.common.ApiException;
import com.appointware.dto.request.OperationAppointmentRequest;
import com.appointware.dto.request.OperationCompleteRequest;
import com.appointware.entity.AccountsOperationAppointment;
import com.appointware.repository.AccountsOperationAppointmentRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OperationAppointmentService {

    private final AccountsOperationAppointmentRepository repo;
    private final SmsService smsService;

    public List<AccountsOperationAppointment> list() {
        return repo.findAll();
    }

    public AccountsOperationAppointment get(Integer id) {
        return repo.findById(id)
                .orElseThrow(() -> ApiException.notFound("Operation appointment not found"));
    }

    public List<AccountsOperationAppointment> getByHospital(Integer hospitalId) {
        return repo.findByHospital(hospitalId);
    }

    public List<AccountsOperationAppointment> getByDoctor(String doctor) {
        return repo.findByDoctor(doctor);
    }

    @Transactional
    public AccountsOperationAppointment save(OperationAppointmentRequest req) {
        AccountsOperationAppointment a;
        if (req.getId() != null) {
            a = get(req.getId());
        } else {
            a = new AccountsOperationAppointment();
            a.setIsCompleted(0);
            // The legacy table's text columns are NOT NULL: a new row starts
            // with "" (not NULL) in completed_time, as the old PHP did.
            a.setCompletedTime("");
        }
        // Same reason: an omitted text field is stored as "" instead of NULL,
        // which the legacy table refuses.
        a.setSurgeryName(orEmpty(req.getSurgeryName()));
        a.setSurgeryDurationTime(orEmpty(req.getSurgeryDurationTime()));
        a.setDoctor(orEmpty(req.getDoctor()));
        a.setHospital(req.getHospital());
        a.setPatientName(orEmpty(req.getPatientName()));
        a.setPhone(orEmpty(req.getPhone()));
        a.setEmail(orEmpty(req.getEmail()));
        a.setDate(orEmpty(req.getDate()));
        a.setSurgeryStartTime(orEmpty(req.getSurgeryStartTime()));
        a.setSurgeryDetails(orEmpty(req.getSurgeryDetails()));
        a.setAttenderName(orEmpty(req.getAttenderName()));
        a.setAttenderPhoneNumber(orEmpty(req.getAttenderPhoneNumber()));
        a.setDropOffTime(orEmpty(req.getDropOffTime()));
        a.setPharmacy(orEmpty(req.getPharmacy()));
        a.setMedicineNames(orEmpty(req.getMedicineNames()));
        a.setNotifications(orEmpty(req.getNotifications()));
        a.setNotificationTime(orEmpty(req.getNotificationTime()));
        a.setIsAttender(req.getIsAttender() == null ? 0 : req.getIsAttender());
        a.setProcedureCategory(orEmpty(req.getProcedureCategory()));
        a.setProcedureShortDescription(orEmpty(req.getProcedureShortDescription()));
        a.setProcedureDetailedDescription(orEmpty(req.getProcedureDetailedDescription()));
        a.setProcedureMedicationsInstructions(orEmpty(req.getProcedureMedicationsInstructions()));
        a.setDosageGuidelines(orEmpty(req.getDosageGuidelines()));
        a.setNotesWarnings(orEmpty(req.getNotesWarnings()));
        return repo.save(a);
    }

    private static String orEmpty(String s) {
        return s == null ? "" : s;
    }

    @Transactional
    public AccountsOperationAppointment complete(OperationCompleteRequest req) {
        AccountsOperationAppointment a = get(req.getId());
        a.setIsCompleted(1);
        a.setCompletedTime(req.getCompletedTime() == null
                ? LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
                : req.getCompletedTime());
        repo.save(a);

        if (req.getPhone() != null && !req.getPhone().isBlank()
                && req.getAttenderContent() != null && !req.getAttenderContent().isBlank()) {
            smsService.sendSms(req.getPhone(), req.getAttenderContent());
        }
        return a;
    }

    @Transactional
    public void delete(Integer id) {
        get(id);
        repo.deleteById(id);
    }
}
