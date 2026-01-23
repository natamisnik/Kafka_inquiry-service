package com.iprody.inquiry.service;

import com.iprody.inquiry.service.domain.Inquiry;
import com.iprody.inquiry.service.domain.Status;
import com.iprody.inquiry.service.exception.AppException;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;

import static com.iprody.inquiry.service.domain.Status.isValidChange;

@Service
@Slf4j
@AllArgsConstructor
public class InquiryFacade {
    private final InquiryService inquiryService;
    private final IprodyManagementService iprodyManagementService;

    public Inquiry createAndSaveInquiry(final Inquiry inquiry) {
        log.info("Save new inquiry: {}", inquiry);
        inquiry.setCreatedAt(Timestamp.from(Instant.now()));
        inquiry.setStatus(Status.NEW);
        return inquiryService.saveInquiry(inquiry);
    }

    @Transactional
    public Inquiry updateInquiry(final Inquiry inquiry, final UUID guid) {
        log.info("Update inquiry: {} wirth GUID {}", inquiry, guid);
        var dbInquiry = inquiryService.getInquiry(guid);
        dbInquiry.setComment(inquiry.getComment());
        dbInquiry.setNote(inquiry.getNote());
        dbInquiry.setUpdatedAt(Timestamp.from(Instant.now()));
        checkInquiryStatusUpdate(dbInquiry.getStatus(), inquiry.getStatus());
        if (inquiry.getStatus().equals(Status.PAYMENT) && !dbInquiry.getStatus().equals(Status.PAYMENT)) {
            iprodyManagementService.handlePaymentInquiry(dbInquiry);
        }
        dbInquiry.setStatus(inquiry.getStatus());
        return inquiryService.saveInquiry(dbInquiry);
    }

    private void checkInquiryStatusUpdate(final Status oldStatus, final Status newStatus) {
        if (!oldStatus.equals(newStatus) && (!isValidChange(oldStatus, newStatus))) {
            throw new AppException(String.format("Status change from %s to %s not valid", oldStatus, newStatus));
        }
    }
}
