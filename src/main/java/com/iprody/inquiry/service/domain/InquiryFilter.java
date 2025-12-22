package com.iprody.inquiry.service.domain;

import java.util.UUID;

public record InquiryFilter(
        Status status,
        UUID customer,
        UUID manager,
        UUID product) {
}
