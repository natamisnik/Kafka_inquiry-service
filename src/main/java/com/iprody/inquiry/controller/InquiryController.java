package com.iprody.inquiry.controller;

import com.iprody.inquiry.controller.dto.InquiryMapper;
import com.iprody.inquiry.controller.dto.InquiryDataDto;
import com.iprody.inquiry.controller.dto.InquiryDto;
import com.iprody.inquiry.controller.dto.InquiryRequestDto;
import com.iprody.inquiry.controller.exception.ErrorDto;
import com.iprody.inquiry.controller.exception.ErrorDtoDetailed;
import com.iprody.inquiry.controller.util.RestApiStatus;
import com.iprody.inquiry.service.InquiryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;


@RestController
@RequestMapping("api/inquiry")
@Validated
@AllArgsConstructor
public class InquiryController {

    private final InquiryService inquiryService;
    private final InquiryMapper inquiryMapper;

    @Operation(summary = "Get inquiry by guid")
    @ApiResponses(
            value = {
                    @ApiResponse(responseCode = RestApiStatus.OK, description = "OK"),
                    @ApiResponse(
                            responseCode = RestApiStatus.NOT_FOUND,
                            description = "Not Found",
                            content = @Content(schema = @Schema(implementation = ErrorDtoDetailed.class))),
                    @ApiResponse(
                            responseCode = RestApiStatus.UNAUTHORIZED,
                            description = "Unauthorized",
                            content = @Content()),

                    @ApiResponse(
                            responseCode = RestApiStatus.INTERNAL_SERVER_ERROR,
                            description = "Internal error",
                            content = @Content(schema = @Schema(implementation = ErrorDto.class)))
            })
    @GetMapping(value = "/{guid}", produces = MediaType.APPLICATION_JSON_VALUE)
    InquiryDto getInquiry(final @PathVariable UUID guid) {
        return inquiryMapper.toDto(inquiryService.getInquiry(guid));
    }

    @Operation(summary = "Create inquiry")
    @ApiResponses(
            value = {
                    @ApiResponse(responseCode = RestApiStatus.OK, description = "OK"),
                    @ApiResponse(
                            responseCode = RestApiStatus.UNAUTHORIZED,
                            description = "Unauthorized",
                            content = @Content()),
                    @ApiResponse(
                            responseCode = RestApiStatus.INTERNAL_SERVER_ERROR,
                            description = "Internal error",
                            content = @Content(schema = @Schema(implementation = ErrorDto.class))),
                    @ApiResponse(
                            responseCode = RestApiStatus.BAD_REQUEST,
                            description = "Bad Request",
                            content = @Content(schema = @Schema(implementation = ErrorDto.class)))
            })
    @PostMapping(value = "/new", produces = MediaType.APPLICATION_JSON_VALUE,
            consumes = MediaType.APPLICATION_JSON_VALUE)
    InquiryDto createInquiry(final @RequestBody @Valid InquiryDataDto dataDto) {
        var inquiry = inquiryMapper.toObject(dataDto);
        return inquiryMapper.toDto(inquiryService.saveInquiry(inquiry));
    }

    @Operation(summary = "Update inquiry")
    @ApiResponses(
            value = {
                    @ApiResponse(responseCode = RestApiStatus.OK, description = "OK"),
                    @ApiResponse(
                            responseCode = RestApiStatus.UNAUTHORIZED,
                            description = "Unauthorized",
                            content = @Content()),
                    @ApiResponse(
                            responseCode = RestApiStatus.INTERNAL_SERVER_ERROR,
                            description = "Internal error"),
                    @ApiResponse(
                            responseCode = RestApiStatus.BAD_REQUEST,
                            description = "Bad Request",
                            content = @Content(schema = @Schema(implementation = ErrorDto.class)))
            })
    @PutMapping(value = "/{guid}", produces = MediaType.APPLICATION_JSON_VALUE,
            consumes = MediaType.APPLICATION_JSON_VALUE)
    InquiryDto updateInquiry(
            final @RequestBody @Valid InquiryDataDto dataDto,
            final @PathVariable UUID guid) {
        var inquiry = inquiryMapper.toObject(dataDto);
        return inquiryMapper.toDto(inquiryService.updateInquiry(
                inquiry, guid));
    }

    @Operation(summary = "Get inquiries filtered")
    @ApiResponses(
            value = {
                    @ApiResponse(responseCode = RestApiStatus.OK, description = "OK"),
                    @ApiResponse(
                            responseCode = RestApiStatus.UNAUTHORIZED,
                            description = "Unauthorized",
                            content = @Content()),
                    @ApiResponse(
                            responseCode = RestApiStatus.INTERNAL_SERVER_ERROR,
                            description = "Internal error",
                            content = @Content(schema = @Schema(implementation = ErrorDto.class)))
            })
    @PostMapping(produces = MediaType.APPLICATION_JSON_VALUE,
            consumes = MediaType.APPLICATION_JSON_VALUE)
    Page<InquiryDto> getInquiries(
            final @RequestBody @Valid InquiryRequestDto requestDto) {
        var filter = inquiryMapper.toObject(requestDto.filter());
        var pagination = inquiryMapper.toObject(requestDto.pagination());
        var sorting = inquiryMapper.toObject(requestDto.sorting());

        return inquiryService.getInquiries(pagination, sorting, filter)
                .map(inquiryMapper::toDto);
    }
}
