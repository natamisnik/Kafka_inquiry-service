package com.iprody.inquiry.controller.dto;

import org.springframework.data.domain.Sort;

public record SortingDto(
        InquirySortFieldDto sortField,
        Sort.Direction sortDirection) {

}
