package com.iprody.inquiry.service;

import com.iprody.inquiry.service.domain.Inquiry;
import com.iprody.inquiry.service.domain.Status;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;

@Service
@Slf4j
@AllArgsConstructor
public class InquiryFacade {
    private final InquiryService inquiryService;

    public Inquiry createAndSaveInquiry(final Inquiry inquiry) {
        log.info("Save new inquiry: {}", inquiry);
        inquiry.setCreatedAt(Timestamp.from(Instant.now()));
        inquiry.setStatus(Status.NEW);
        return inquiryService.saveInquiry(inquiry);
    }

    public Inquiry updateInquiry(final Inquiry inquiry, final UUID guid) {
        log.info("Update inquiry: {} wirth GUID {}", inquiry, guid);
        var dbInquiry = inquiryService.getInquiry(guid);
        dbInquiry.setComment(inquiry.getComment());
        dbInquiry.setNote(inquiry.getNote());
        dbInquiry.setUpdatedAt(Timestamp.from(Instant.now()));
        return inquiryService.saveInquiry(dbInquiry);
    }
}
