package com.iprody.inquiry.integration.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ProductResponse(UUID guid,
                              String summary,
                              String description,
                              BigDecimal price,
                              String currency,
                              String duration,
                              boolean active,
                              Instant createdAt,
                              Instant updatedAt) {

}
