package com.heritage.reportservice.mapper;

import com.heritage.reportservice.dto.response.DocumentReportResponse;
import com.heritage.reportservice.dto.event.DocumentReportEventDTO;
import org.springframework.stereotype.Component;


@Component
public class DocumentReportMapper {
    public DocumentReportResponse toResponse(DocumentReportEventDTO event) {
        if (event == null) return null;
        return DocumentReportResponse.builder()
                .id(event.getExternalId()) // Map the ID!
                .quoteId(event.getQuoteId())
                .documentType(event.getDocumentType())
                .purpose(event.getPurpose())
                .createdOn(event.getCreatedOn())
                .updatedOn(event.getUpdatedOn())
                .status(event.getStatus())
                .build();
    }
}
