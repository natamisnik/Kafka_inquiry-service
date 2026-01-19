package com.iprody.inquiry.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.iprody.inquiry.controller.dto.InquiryDataDto;
import com.iprody.inquiry.controller.dto.InquiryMapper;
import com.iprody.inquiry.controller.dto.InquiryRequestDto;
import com.iprody.inquiry.controller.exception.ErrorDto;
import com.iprody.inquiry.controller.exception.ErrorDtoDetailed;
import com.iprody.inquiry.service.InquiryFacade;
import com.iprody.inquiry.service.InquiryService;
import com.iprody.inquiry.service.domain.Status;
import com.iprody.inquiry.service.exception.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.List;
import java.util.UUID;

import static com.iprody.inquiry.controller.TestData.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@WebMvcTest(controllers = InquiryController.class)
@ActiveProfiles("test")
class InquiryControllerTest {

    private static final String INQUIRY_API = "/api/inquiry";

    private MockMvc mockMvc;

    @Autowired
    private InquiryController inquiryController;

    @MockitoBean
    private InquiryService inquiryService;

    @MockitoBean
    private InquiryFacade inquiryFacade;

    @MockitoBean
    private InquiryMapper inquiryMapper;

    @Autowired
    private ObjectMapper objectMapper;


    @Autowired
    private WebApplicationContext context;

    @BeforeEach
    void setup() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .build();
        assertNotNull(inquiryController);
    }

    @Test
    void shouldGetInquiryById() throws Exception {
        var guid = UUID.randomUUID();
        when(inquiryService.getInquiry(guid)).thenReturn(INQUIRY);
        when(inquiryMapper.toDto(INQUIRY)).thenReturn(INQUIRY_DTO);

        var contentAsString = mockMvc.perform(get(INQUIRY_API + "/{guid}",
                        guid))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andReturn()
                .getResponse()
                .getContentAsString();

        var result = objectMapper.writeValueAsString(INQUIRY_DTO);
        assertEquals(result, contentAsString);
    }

    @Test
    void shouldThrowExceptionWhenGetInquiryById() throws Exception {
        var guid = UUID.randomUUID();
        var expectedException = new NotFoundException(
                "Inquiry not found by guid",
                UUID.fromString("223e4567-e89b-12d3-a456-426614174003"));
        when(inquiryService.getInquiry(guid)).thenThrow(expectedException);
        when(inquiryMapper.toDto(INQUIRY)).thenReturn(INQUIRY_DTO);

        var contentAsString = mockMvc.perform(get(INQUIRY_API + "/{guid}",
                        guid))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andReturn()
                .getResponse()
                .getContentAsString();

        var expectedResult = objectMapper.writeValueAsString(
                new ErrorDtoDetailed(expectedException.getMessage(), expectedException.getGuid()));
        assertEquals(expectedResult, contentAsString);
    }

    @Test
    @WithMockUser
    void shouldSuccessUpdateConfiguration() throws Exception {
        when(inquiryFacade.updateInquiry(any(), any())).thenReturn(INQUIRY);
        when(inquiryMapper.toDto(INQUIRY)).thenReturn(INQUIRY_DTO);
        var guid = UUID.randomUUID();

        var contentAsString = mockMvc.perform(put(INQUIRY_API + "/{guid}",
                        guid)
                        .content(objectMapper.writeValueAsString(INQUIRY_DATA_DTO))
                        .contentType(MediaType.APPLICATION_JSON_VALUE))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andReturn()
                .getResponse()
                .getContentAsString();

        var result = objectMapper.writeValueAsString(INQUIRY_DTO);

        assertEquals(result, contentAsString);
        verify(inquiryFacade, times(1)).updateInquiry(any(), any());
    }

    @Test
    @WithMockUser
    void shouldSuccessGetAllConfigurations() throws Exception {
        var resultList = new PageImpl<>(List.of(INQUIRY));
        var resultListDtoDto = new PageImpl<>(List.of(INQUIRY_DTO));
        var request = new InquiryRequestDto(null, null, null);

        when(inquiryService.getInquiries(any(), any(), any()))
                .thenReturn(resultList);
        when(inquiryMapper.toDto(INQUIRY)).thenReturn(INQUIRY_DTO);

        var contentAsString = mockMvc.perform(post(INQUIRY_API + "/page")
                        .content(objectMapper.writeValueAsString(request))
                        .contentType(MediaType.APPLICATION_JSON_VALUE))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andReturn()
                .getResponse()
                .getContentAsString();

        var result = objectMapper.writeValueAsString(resultListDtoDto);

        assertEquals(result, contentAsString);
        verify(inquiryService, times(1)).getInquiries(any(), any(), any());
    }

    @Test
    @WithMockUser
    void shouldSuccessSaveConfigurations() throws Exception {
        when(inquiryFacade.createAndSaveInquiry(any())).thenReturn(INQUIRY);
        when(inquiryMapper.toDto(INQUIRY)).thenReturn(INQUIRY_DTO);

        var contentAsString = mockMvc.perform(post(INQUIRY_API)
                        .content(objectMapper.writeValueAsString(INQUIRY_DATA_DTO))
                        .contentType(MediaType.APPLICATION_JSON_VALUE))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andReturn()
                .getResponse()
                .getContentAsString();

        var result = objectMapper.writeValueAsString(INQUIRY_DTO);

        assertEquals(result, contentAsString);
        verify(inquiryFacade, times(1)).createAndSaveInquiry(any());
    }

    @Test
    @WithMockUser
    void shouldThrowExceptionBySaveInquaryIfDataProductRefNotValid() throws Exception {
        var inquiryData = objectMapper.writeValueAsString(
                new InquiryDataDto(
                        null,
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "TELEGRAM",
                        Status.IN_PROGRESS,
                        null, null));

        var contentAsString = mockMvc.perform(post(INQUIRY_API)
                        .content(inquiryData)
                        .contentType(MediaType.APPLICATION_JSON_VALUE))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andReturn()
                .getResponse()
                .getContentAsString();

        var result = objectMapper.writeValueAsString(
                new ErrorDto("Validation failed: productRefId - can not be null; "));

        assertTrue(result.contains(contentAsString));
        verify(inquiryService, times(0)).saveInquiry(any());
    }
}
