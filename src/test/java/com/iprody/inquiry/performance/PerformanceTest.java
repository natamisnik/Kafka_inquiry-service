package com.iprody.inquiry.performance;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.iprody.inquiry.controller.dto.*;
import com.iprody.inquiry.service.domain.Status;
import org.apache.http.entity.ContentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

import java.time.Duration;
import java.util.UUID;

import static com.iprody.inquiry.controller.dto.InquirySortFieldDto.CREATED_AT;
import static us.abstracta.jmeter.javadsl.JmeterDsl.*;

public class PerformanceTest {
    private ObjectMapper objectMapper;
    private InquiryDataDto newInquiry;
    private InquiryRequestDto pageFilter;
    public static final int THREADS_COUNT_5 = 5;
    public static final int THREADS_COUNT_10 = 10;
    public static final int SECONDS_30 = 30;
    public static final int SECONDS_10 = 10;
    public static final int SECONDS_60 = 60;
    public static final int RAMP_TO_SECONDS = 100;


    @BeforeEach
    void setUp() {
        objectMapper = new Jackson2ObjectMapperBuilder().build();

        newInquiry = new InquiryDataDto(
                UUID.fromString("223e4567-e89b-12d3-a456-426614174003"),
                UUID.fromString("223e4567-e89b-12d3-a456-426614174003"),
                UUID.fromString("323e4567-e89b-12d3-a456-426614174003"),
                "TELEGRAM",
                Status.NEW,
                "",
                ""
        );

        pageFilter = new InquiryRequestDto(
                new PaginationDto(0, PaginationLimit.LIMIT_10),
                new SortingDto(CREATED_AT, Sort.Direction.DESC),
                new InquiryFilterDto(null, null, null, null)
        );
    }

    @Test
    void inquiry100Tps() throws Exception {
        testPlan(
                rpsThreadGroup()
                        .maxThreads(THREADS_COUNT_10)
                        .rampTo(RAMP_TO_SECONDS, Duration.ofSeconds(SECONDS_10))
                        .holdFor(Duration.ofSeconds(SECONDS_60))
                        .children(
                                transaction("InquiryBusinessFlow")
                                        .children(
                                                httpSampler("Create inquiry", "https://localhost:8081/api/inquiry")
                                                        .header("Content-Type", "application/json")
                                                        .post(
                                                                objectMapper.writeValueAsString(newInquiry),
                                                                ContentType.APPLICATION_JSON
                                                        ),

                                                httpSampler("Page inquiries", "https://localhost:8081/api/inquiry/page")
                                                        .header("Content-Type", "application/json")
                                                        .post(
                                                                objectMapper.writeValueAsString(pageFilter),
                                                                ContentType.APPLICATION_JSON
                                                        )
                                        )
                        ),
                htmlReporter("target/jmeter-report/inquiry-100tps")
        ).run();
    }

    @Test
    void testMaxRpsLoad() throws Exception {
        testPlan(
                threadGroup(
                        THREADS_COUNT_5,
                        Duration.ofSeconds(SECONDS_30),
                        httpSampler("Create inquiry", "https://localhost:8081/api/inquiry")
                                .header("Content-Type", "application/json")
                                .post(
                                        objectMapper.writeValueAsString(newInquiry),
                                        org.apache.http.entity.ContentType.APPLICATION_JSON
                                ),
                        httpSampler("Page inquiries", "https://localhost:8081/api/inquiry/page")
                                .header("Content-Type", "application/json")
                                .post(
                                        objectMapper.writeValueAsString(pageFilter),
                                        org.apache.http.entity.ContentType.APPLICATION_JSON
                                )
                ),
                htmlReporter("target/jmeter-report/inquiry-max-load")
        ).run();
    }

    @Test
    void testGetInquiryByIdLoad() throws Exception {
        UUID testGuid = UUID.fromString("3e7b5ff0-66c9-4c8c-b2da-34ddd28c42e4");

        testPlan(
                threadGroup(
                        THREADS_COUNT_5,
                        Duration.ofSeconds(SECONDS_30),
                        httpSampler("Get inquiry by ID",
                                "https://localhost:8081/api/inquiry/" + testGuid)
                                .header("Content-Type", "application/json")
                                .method("GET")
                ),
                htmlReporter("target/jmeter-report/inquiry-get-by-id")
        ).run();
    }

    @Test
    void testMixedWorkflowLoad() throws Exception {
        UUID testGuid = UUID.fromString("3e7b5ff0-66c9-4c8c-b2da-34ddd28c42e4");

        testPlan(
                threadGroup(
                        THREADS_COUNT_5,
                        Duration.ofSeconds(SECONDS_30),
                        httpSampler("Create inquiry", "https://localhost:8081/api/inquiry")
                                .header("Content-Type", "application/json")
                                .post(
                                        objectMapper.writeValueAsString(newInquiry),
                                        org.apache.http.entity.ContentType.APPLICATION_JSON
                                ),
                        httpSampler("GET",
                                "https://localhost:8081/api/inquiry/" + testGuid)
                                .header("Content-Type", "application/json"),

                        httpSampler("Page inquiries", "https://localhost:8081/api/inquiry/page")
                                .header("Content-Type", "application/json")
                                .post(
                                        objectMapper.writeValueAsString(pageFilter),
                                        org.apache.http.entity.ContentType.APPLICATION_JSON
                                )
                ),
                htmlReporter("target/jmeter-report/inquiry-mixed-workflow")
        ).run();
    }
}
