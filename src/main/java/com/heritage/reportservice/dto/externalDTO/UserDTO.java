package com.heritage.reportservice.dto.externalDTO;

import lombok.Data;

@Data
public class UserDTO {

    private Long id;
    private String firstName;
    private String middleName;
    private String lastName;
    private String email;
    private String phoneNumber;
    private String idNumber; // National ID / Passport
    private String userType;

}
