package com.iprody.inquiry.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.iprody.inquiry.service.InquiryService;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockserver.matchers.Times;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;

import static com.iprody.inquiry.integration.TestData.*;
import static org.mockserver.model.HttpRequest.request;
import static org.mockserver.model.HttpResponse.response;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@Slf4j
public class IprodyServiceIntegrationTest {

    private static final String PRODUCT_API = "/api/products";
    private static final String PAYMENT_API = "/api/payments";

    private static final HttpStatusCode HTTP_200 = HttpStatus.OK;

    @Autowired
    private ProductApiService productApiService;

    @Autowired
    private PaymentApiService paymentApiService;

    @Autowired
    private InquiryService inquiryService;

    @Autowired
    private ObjectMapper objectMapper;

    private final MockServerIntegrationContainer mockServerIntegrationContainer =
            MockServerIntegrationContainer.mockServerIntegrationContainer();

    private UUID inquiryGuid;

    private MockMvc mockMvc;

    private static final String INQUIRY_API = "/api/inquiry";

    @Autowired
    private WebApplicationContext context;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .build();

        var ipPort = mockServerIntegrationContainer.getMockServerContainer().getHost()
                + ":" + mockServerIntegrationContainer.getMockServerContainer().getServerPort();
        ReflectionTestUtils.setField(
                paymentApiService,
                "paymentApi",
                "http://" + ipPort + PAYMENT_API
        );
        ReflectionTestUtils.setField(
                productApiService,
                "productApi",
                "http://" + ipPort + PRODUCT_API
        );
        inquiryGuid = inquiryService.saveInquiry(INQUIRY_NEW).getGuid();
    }

    @Test
    void shouldHTriggerPaymentBuPaymentStatusChange() throws Exception {

        String expectedResponse = objectMapper.writeValueAsString(PRODUCT_RESPONSE);
        mockProductService(HTTP_200, expectedResponse);
        mockPaymentService(HTTP_200);

        mockMvc.perform(put(INQUIRY_API + "/{guid}",
                        inquiryGuid)
                        .content(objectMapper.writeValueAsString(INQUIRY_PAYMENT_INTEGRATION))
                        .contentType(MediaType.APPLICATION_JSON_VALUE))
                .andExpect(status().isOk());

        verifyMockServerRequest("GET", PRODUCT_API + "/.*");
        verifyMockServerRequest("POST", PAYMENT_API);

    }

    public void mockProductService(final HttpStatusCode httpStatusCode, final String body) {
        mockServerIntegrationContainer
                .getMockServerClient()
                .when(request().withMethod("GET").withPath(PRODUCT_API + "/.*"), Times.exactly(1))
                .respond(response()
                        .withStatusCode(httpStatusCode.value())
                        .withBody(body)
                        .withHeader("Content-Type", "application/json"));
    }

    public void mockPaymentService(final HttpStatusCode httpStatusCode) {
        mockServerIntegrationContainer
                .getMockServerClient()
                .when(request().withMethod("POST").withPath(PAYMENT_API), Times.exactly(1))
                .respond(response()
                        .withStatusCode(httpStatusCode.value())
                        .withHeader("Content-Type", "application/json"));
    }

    public void verifyMockServerRequest(final String method, final String api) {
        mockServerIntegrationContainer
                .getMockServerClient()
                .verify(request().withMethod(method).withPath(api));
    }
}
