package com.iprody.inquiry.repo;

import com.iprody.inquiry.service.domain.Inquiry;
import com.iprody.inquiry.service.domain.InquiryFilter;
import com.iprody.inquiry.service.domain.InquirySortField;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

import static com.iprody.inquiry.repo.TestData.*;
import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest()
@ActiveProfiles("test")
class InquiryRepositoryTest {

    @Autowired
    private InquiryRepository inquiryRepository;

    @Autowired
    private TestEntityManager testEntityManager;

    private Inquiry inquiry;

    @BeforeEach
    public void init() {
        inquiry = testEntityManager.merge(INQUIRY_NEW);
        testEntityManager.merge(INQUIRY_IN_PROGRESS);
        testEntityManager.merge(INQUIRY_PAID);
    }


    @Test
    void shouldFindInquiriesIfFilterByStatus() {
        InquiryFilter inquiryFilter =
                new InquiryFilter(
                        INQUIRY_IN_PROGRESS.getStatus(),
                        null,
                        null,
                        null);
        Pageable pageable = PageRequest.of(
                0,
                TEST_LIMIT,
                Sort.by(Sort.Direction.ASC,
                        InquirySortField.STATUS.getValue()));
        var result = inquiryRepository.findInquiries(pageable, inquiryFilter);
        var actualInquiry = result.getContent().get(0);
        assertFalse(result.isEmpty());
        assertEquals(1, result.getTotalElements());
        assertEquals(INQUIRY_IN_PROGRESS.getStatus(),
                actualInquiry.getStatus());
    }

    @Test
    void shouldFindInquiriesIfFilterByCustomerId() {
        var customerfilter = inquiry.getCustomerRefId();
        InquiryFilter inquiryFilter =
                new InquiryFilter(
                        null,
                        customerfilter,
                        null,
                        null);
        Pageable pageable = PageRequest.of(
                0,
                TEST_LIMIT,
                Sort.by(Sort.Direction.ASC,
                        InquirySortField.STATUS.getValue()));
        var result = inquiryRepository
                .findInquiries(pageable, inquiryFilter);

        var actualInquiry = result.getContent().get(0);
        assertFalse(result.isEmpty());
        assertEquals(customerfilter, actualInquiry.getCustomerRefId());
    }

    @Test
    void shouldFindInquiriesIfFilterByManagerId() {
        var managerFilter = inquiry.getManagerRefId();
        InquiryFilter inquiryFilter =
                new InquiryFilter(
                        null,
                        null,
                        managerFilter,
                        null);
        Pageable pageable = PageRequest.of(
                0,
                TEST_LIMIT,
                Sort.by(Sort.Direction.ASC,
                        InquirySortField.STATUS.getValue()));
        var result = inquiryRepository.findInquiries(pageable, inquiryFilter);

        var actualInquiry = result.getContent().get(0);
        assertFalse(result.isEmpty());
        assertEquals(managerFilter, actualInquiry.getManagerRefId());
    }
}
