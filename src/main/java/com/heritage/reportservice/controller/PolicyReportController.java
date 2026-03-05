package com.heritage.reportservice.controller;

import com.heritage.reportservice.dto.response.BaseApiResponse;
import com.heritage.reportservice.service.PolicyReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/v1/policies-reports")
@RequiredArgsConstructor
public class PolicyReportController {
    private final PolicyReportService policyReportService;

    @GetMapping("/{policyNumber}/download")
    public ResponseEntity<?> downloadPolicyReport(@PathVariable String policyNumber) {
        byte[] pdfBytes = policyReportService.generatePolicyPdf(policyNumber);
        BaseApiResponse<byte[]> response = new BaseApiResponse<>(1, "Policy report generated", pdfBytes);
        return handlePdfResponse(response, "Policy_Report_" + policyNumber + ".pdf");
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
