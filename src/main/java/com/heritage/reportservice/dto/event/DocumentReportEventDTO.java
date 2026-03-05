package com.heritage.reportservice.dto.event;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DocumentReportEventDTO {

    @JsonProperty("id")
    private Long externalId;
    private Long quoteId;
    private String documentType;
    private String purpose;
    private LocalDateTime createdOn;
    private LocalDateTime updatedOn;
    private String status;

}
