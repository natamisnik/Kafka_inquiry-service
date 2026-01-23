package com.iprody.inquiry.service;

import com.iprody.inquiry.service.domain.Inquiry;
import com.iprody.inquiry.service.domain.Status;
import com.iprody.inquiry.service.exception.AppException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import static com.iprody.inquiry.service.TestData.*;
import static com.iprody.inquiry.service.TestData.INQUIRY_DB;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class InquiryFacadeTest {

    private final InquiryService inquiryService = Mockito.mock(InquiryService.class);
    private final IprodyManagementService iprodyManagementService = Mockito.mock(IprodyManagementService.class);

    private final InquiryFacade inquiryFacade = new InquiryFacade(inquiryService, iprodyManagementService);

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

    @Test
    void shouldHandlePaymentByUpdateIfStatusChangedToPayment() {
        var guid = INQUIRY_DB.getGuid();
        when(inquiryService.getInquiry(guid))
                .thenReturn(INQUIRY_DB);

        inquiryFacade.updateInquiry(INQUIRY_UPDATE_PAYMENT, INQUIRY_DB.getGuid());

        verify(inquiryService, times(1))
                .saveInquiry(any(Inquiry.class));
        verify(iprodyManagementService, times(1)).handlePaymentInquiry(any(Inquiry.class));
    }

    @Test
    void shouldThrowExceptionByUpdateIfStatusChangedNotValid() {
        var guid = INQUIRY_DB.getGuid();
        when(inquiryService.getInquiry(guid))
                .thenReturn(INQUIRY_DB_PAYD);

        var expectedException = new AppException("Status change from PAID to PAYMENT not valid");

        var actualException = assertThrows(AppException.class, () ->
                inquiryFacade.updateInquiry(INQUIRY_UPDATE_PAYMENT, INQUIRY_DB_PAYD.getGuid()));

        assertEquals(expectedException.getMessage(), actualException.getMessage());
        assertEquals(expectedException.getClass(), actualException.getClass());
        verify(inquiryService, times(0))
                .saveInquiry(any(Inquiry.class));
        verify(iprodyManagementService, times(0)).handlePaymentInquiry(any(Inquiry.class));
    }
}
