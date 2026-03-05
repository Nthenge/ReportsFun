package com.heritage.reportservice.dto.response;

import lombok.*;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class BaseApiResponse<T> {

    private int status; // 1 = success, 0 = failure
    private String message;
    private T data;
}
