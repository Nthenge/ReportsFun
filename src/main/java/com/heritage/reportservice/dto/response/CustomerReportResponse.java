package com.heritage.reportservice.dto.response;

import lombok.*;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CustomerReportResponse {
    private Long id;
    private Long quoteId;
    private String name;
    private String email;
    private String phoneNumber;
    private String userType; // stands in for clientType
    private String gender;
    private String postalAddress;
    private String idNumber;
    private String kraPin;
    private String occupation;

}
