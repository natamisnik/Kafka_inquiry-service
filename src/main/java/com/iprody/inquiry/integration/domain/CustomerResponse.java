package com.iprody.inquiry.integration.domain;

import java.time.Instant;
import java.util.UUID;

public record CustomerResponse(UUID guid,
                               String name,
                               String surname,
                               UUID profileRefId,

                               UUID countryGuid,
                               String countryCode,
                               String countryNameKey,

                               UUID contactDetailsGuid,
                               String email,
                               String telegramId,

                               Instant createdAt,
                               Instant updatedAt) {
}
