package com.iprody.inquiry.kafka.dto;

import java.util.UUID;

public record ArrangementEvent(UUID profileRefId, UUID productRefId) {
}
