package com.heritage.reportservice.client;

import com.heritage.reportservice.dto.event.CustomerReportEventDTO;
import com.heritage.reportservice.dto.externalDTO.UserDTO;
import com.heritage.reportservice.dto.response.BaseApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@FeignClient(name = "user-service", url = "${application.services.user-service-url}")
public interface UserServiceClient {

    @GetMapping("/api/v1/users/details/{email}")
    BaseApiResponse<CustomerReportEventDTO> getRemoteUserData(@PathVariable("email") String email);

}
