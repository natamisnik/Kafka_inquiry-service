package com.iprody.inquiry.service;

import com.iprody.inquiry.service.domain.Inquiry;
import com.iprody.inquiry.service.domain.Status;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import static com.iprody.inquiry.service.TestData.*;
import static com.iprody.inquiry.service.TestData.INQUIRY_DB;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.*;

public class InquiryFacadeTest {

    private final InquiryService inquiryService = Mockito.mock(InquiryService.class);

    private final InquiryFacade inquiryFacade = new InquiryFacade(inquiryService);

    @Test
    void shouldSetCreateDateAndStatusNewByCreate() {
        ArgumentCaptor<Inquiry> inquiryArgumentCaptor =
                ArgumentCaptor.forClass(Inquiry.class);

        inquiryFacade.createAndSaveInquiry(INQUIRY_CREATE);

        verify(inquiryService, times(1))
                .saveInquiry(inquiryArgumentCaptor.capture());
        var savedValue = inquiryArgumentCaptor.getValue();
        assertEquals(Status.NEW, savedValue.getStatus(), "Status NEW was set");
        assertNotNull(savedValue.getCreatedAt(), "Create date was set");
    }

    @Test
    void shouldSetUpdateDateByUpdate() {
        ArgumentCaptor<Inquiry> inquiryArgumentCaptor =
                ArgumentCaptor.forClass(Inquiry.class);
        var guid = INQUIRY_DB.getGuid();
        when(inquiryService.getInquiry(guid))
                .thenReturn(INQUIRY_DB);

        inquiryFacade.updateInquiry(INQUIRY_UPDATE, INQUIRY_DB.getGuid());

        verify(inquiryService, times(1))
                .saveInquiry(inquiryArgumentCaptor.capture());
        var updatedValue = inquiryArgumentCaptor.getValue();
        assertNotNull(updatedValue.getUpdatedAt(), "Update date was set");
    }
}
