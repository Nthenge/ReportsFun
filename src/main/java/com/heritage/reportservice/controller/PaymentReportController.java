package com.heritage.reportservice.controller;

import com.heritage.reportservice.dto.response.BaseApiResponse;
import com.heritage.reportservice.dto.response.PaymentReportResponse;
import com.heritage.reportservice.service.DocumentReportService;
import com.heritage.reportservice.service.PaymentReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@RestController
@RequestMapping("/api/v1/payments-reports")
@RequiredArgsConstructor
public class PaymentReportController {
    private final PaymentReportService paymentService;

    @GetMapping("/{policyNumber}/download")
    public ResponseEntity<?> downloadPaymentReport(@PathVariable String policyNumber) {
        byte[] pdfBytes = paymentService.generatePaymentPdf(policyNumber);
        BaseApiResponse<byte[]> response = new BaseApiResponse<>(1, "Payment report generated", pdfBytes);
        return handlePdfResponse(response, "Payment_Report_" + policyNumber + ".pdf");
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
