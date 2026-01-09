package com.iprody.inquiry.service;


import com.iprody.inquiry.repo.InquiryRepository;
import com.iprody.inquiry.service.domain.Inquiry;
import com.iprody.inquiry.service.domain.InquiryFilter;
import com.iprody.inquiry.service.domain.InquirySortField;
import com.iprody.inquiry.service.domain.Status;
import com.iprody.inquiry.service.exception.NotFoundException;
import com.iprody.inquiry.service.util.Pagination;
import com.iprody.inquiry.service.util.Sorting;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Optional;
import java.util.UUID;

import static com.iprody.inquiry.repo.TestData.TEST_LIMIT;
import static com.iprody.inquiry.service.TestData.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InquiryServiceTest {

    private final InquiryRepository inquiryRepository =
            Mockito.mock(InquiryRepository.class);

    private final InquiryService inquiryService =
            new InquiryService(inquiryRepository);

    @Test
    void shouldSetCreateDateAndStatusNewByCreate() {
        ArgumentCaptor<Inquiry> inquiryArgumentCaptor =
                ArgumentCaptor.forClass(Inquiry.class);

        inquiryService.createAndSaveInquiry(INQUIRY_CREATE);

        verify(inquiryRepository, times(1))
                .save(inquiryArgumentCaptor.capture());
        var savedValue = inquiryArgumentCaptor.getValue();
        assertEquals(Status.NEW, savedValue.getStatus(), "Status NEW was set");
        assertNotNull(savedValue.getCreatedAt(), "Create date was set");
    }

    @Test
    void shouldSetUpdateDateByUpdate() {
        ArgumentCaptor<Inquiry> inquiryArgumentCaptor =
                ArgumentCaptor.forClass(Inquiry.class);
        var guid = INQUIRY_DB.getGuid();
        when(inquiryRepository.findById(guid))
                .thenReturn(Optional.of(INQUIRY_DB));

        inquiryService.updateInquiry(INQUIRY_UPDATE, INQUIRY_DB.getGuid());

        verify(inquiryRepository, times(1))
                .save(inquiryArgumentCaptor.capture());
        var updatedValue = inquiryArgumentCaptor.getValue();
        assertNotNull(updatedValue.getUpdatedAt(), "Update date was set");
    }

    @Test
    void shouldThrowExceptionIfInquiryNotFound() {
        var guid = INQUIRY_DB.getGuid();
        var expectedException =
                new NotFoundException("Inquiry not found by guid", guid);

        when(inquiryRepository.findById(guid))
                .thenReturn(Optional.empty());

        var actualException = assertThrows(NotFoundException.class,
                () -> inquiryService.getInquiry(guid));
        assertEquals(expectedException.getClass(), actualException.getClass());
        assertEquals(expectedException.getMessage(),
                actualException.getMessage());
    }

    @Test
    void shouldReturnResultWithPagination() {
        ArgumentCaptor<Pageable> pageablrArgumentCaptor =
                ArgumentCaptor.forClass(Pageable.class);
        var filter = new InquiryFilter(
                Status.NEW,
                UUID.fromString("123e4567-e89b-12d3-a456-426614174001"),
                UUID.fromString("123e4567-e89b-12d3-a456-426614174002"),
                UUID.fromString("123e4567-e89b-12d3-a456-426614174003")
        );
        var sorting = new Sorting(InquirySortField.STATUS, Sort.Direction.ASC);
        var pagination = new Pagination(0, TEST_LIMIT);

        Pageable expectedPageable = PageRequest.of(
                0,
                TEST_LIMIT,
                Sort.by(Sort.Direction.ASC,
                        InquirySortField.STATUS.getValue()));

        inquiryService.getInquiries(pagination, sorting, filter);
        verify(inquiryRepository, times(1))
                .findInquiries(pageablrArgumentCaptor.capture(), eq(filter));
        var actualPageable = pageablrArgumentCaptor.getValue();
        assertEquals(expectedPageable.getOffset(), actualPageable.getOffset());
        assertEquals(expectedPageable.getPageSize(),
                actualPageable.getPageSize());
        assertEquals(expectedPageable.getSort(), actualPageable.getSort());
    }
}
