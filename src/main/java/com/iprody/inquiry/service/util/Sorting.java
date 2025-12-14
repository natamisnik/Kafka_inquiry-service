package com.iprody.inquiry.service.util;

import com.iprody.inquiry.service.domain.InquirySortField;
import org.springframework.data.domain.Sort;

public record Sorting(
        InquirySortField sortField,
        Sort.Direction sortDirection
) {
}
