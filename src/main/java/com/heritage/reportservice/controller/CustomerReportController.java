package com.heritage.reportservice.controller;

import com.heritage.reportservice.dto.response.BaseApiResponse;
import com.heritage.reportservice.service.CustomerReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;



@RestController
@RequestMapping("/api/v1/customers-reports")
@RequiredArgsConstructor
public class CustomerReportController {
    private final CustomerReportService customerReportService;

    @GetMapping("/{email}/download")
    public ResponseEntity<?> downloadCustomerReport(@PathVariable String email) {
        byte[] pdfBytes = customerReportService.generateCustomerPdf(email);
        BaseApiResponse<byte[]> response = new BaseApiResponse<>(1, "Customer report generated", pdfBytes);
        return handlePdfResponse(response, "Customer_Report_" + email + ".pdf");
    }

    private ResponseEntity<?> handlePdfResponse(BaseApiResponse<byte[]> response, String filename) {
        if (response.getStatus() == 1 && response.getData() != null) {
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                    .contentType(MediaType.APPLICATION_PDF)
                    .contentLength(response.getData().length)
                    .body(response.getData());
        }
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }
}