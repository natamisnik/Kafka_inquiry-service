package com.iprody.inquiry.controller.dto;

import com.iprody.inquiry.service.domain.Inquiry;
import com.iprody.inquiry.service.domain.InquiryFilter;
import com.iprody.inquiry.service.util.Pagination;
import com.iprody.inquiry.service.util.Sorting;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.NullValueMappingStrategy;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface InquiryMapper {

    InquiryDto toDto(Inquiry inquiry);

    Inquiry toObject(InquiryDataDto inquiry);

    Inquiry toObject(InquiryUpdateDataDto inquiry);

    @BeanMapping(nullValueMappingStrategy =
            NullValueMappingStrategy.RETURN_DEFAULT)
    InquiryFilter toObject(InquiryFilterDto filter);

    Pagination toObject(PaginationDto pagination);

    Sorting toObject(SortingDto pagination);
}
