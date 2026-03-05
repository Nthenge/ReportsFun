package com.heritage.reportservice.mapper;

import com.heritage.reportservice.dto.event.CustomerReportEventDTO;
import com.heritage.reportservice.dto.response.CustomerReportResponse;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;
import java.util.stream.Stream;


@Component
public class CustomerReportMapper {

    public CustomerReportResponse toResponse(CustomerReportEventDTO event) {
        if (event == null) return null;

        String fullName = Stream.of(event.getFirstName(), event.getMiddleName(), event.getLastName())
                .filter(n -> n != null && !n.isEmpty())
                .collect(Collectors.joining(" "));

        return CustomerReportResponse.builder()
                .quoteId(event.getQuoteId())
                .name(fullName)
                .email(event.getEmail())
                .phoneNumber(event.getPhoneNumber())
                .userType(event.getUserType())
                .idNumber(event.getIdNumber())
                .build();
    }
}
