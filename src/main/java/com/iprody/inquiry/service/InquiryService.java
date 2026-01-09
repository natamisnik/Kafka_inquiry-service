package com.iprody.inquiry.service;

import com.iprody.inquiry.repo.InquiryRepository;
import com.iprody.inquiry.service.domain.Inquiry;
import com.iprody.inquiry.service.domain.InquiryFilter;
import com.iprody.inquiry.service.domain.Status;
import com.iprody.inquiry.service.exception.NotFoundException;
import com.iprody.inquiry.service.util.Pagination;
import com.iprody.inquiry.service.util.Sorting;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;

@Service
@Slf4j
public class InquiryService {

    private final InquiryRepository inquiryRepository;

    public InquiryService(final InquiryRepository inquiryRepository) {
        this.inquiryRepository = inquiryRepository;
    }

    public Inquiry createAndSaveInquiry(final Inquiry inquiry) {
        log.info("Save new inquiry: {}", inquiry);
        inquiry.setCreatedAt(Timestamp.from(Instant.now()));
        inquiry.setStatus(Status.NEW);
        return inquiryRepository.save(inquiry);
    }

    public Inquiry updateInquiry(final Inquiry inquiry, final UUID guid) {
        log.info("Update inquiry: {} wirth GUID {}", inquiry, guid);
        var dbInquiry = getInquiry(guid);
        dbInquiry.setComment(inquiry.getComment());
        dbInquiry.setNote(inquiry.getNote());
        dbInquiry.setUpdatedAt(Timestamp.from(Instant.now()));
        return inquiryRepository.save(dbInquiry);
    }

    public Page<Inquiry> getInquiries(final Pagination pagination,
                                         final Sorting sorting,
                                         final InquiryFilter filter) {
        log.info("Get all inquiries");
        Pageable pageable = PageRequest.of(
                pagination.from(),
                pagination.limit(),
                Sort.by(sorting.sortDirection(),
                        sorting.sortField().getValue()));

        return inquiryRepository.findInquiries(pageable, filter);
    }

    public Inquiry getInquiry(final UUID guid) {
        log.info("Get inquiry by quid: {}", guid);
        return inquiryRepository.findById(guid)
                .orElseThrow(() ->
                        new NotFoundException("Inquiry not found by guid", guid));
    }

    public Inquiry saveInquiry(final Inquiry inquiry) {
        log.info("Save inquiry: {}", inquiry);
        return inquiryRepository.save(inquiry);
    }

}
