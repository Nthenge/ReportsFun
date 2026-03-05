package com.heritage.reportservice.controller;

import com.heritage.reportservice.dto.response.BaseApiResponse;
import com.heritage.reportservice.service.TransactionReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/v1/transactions-reports")
@RequiredArgsConstructor
public class TransactionReportController {
    private final TransactionReportService transactionReportService;

    @GetMapping("/download/{endorsementNumber}")
    public ResponseEntity<?> download(@PathVariable String endorsementNumber) {
        byte[] pdfBytes = transactionReportService.generateTransactionPdf(endorsementNumber);
        BaseApiResponse<byte[]> response = new BaseApiResponse<>(1, "Transaction report generated", pdfBytes);
        return handlePdfResponse(response, "Endorsement_Report_" + endorsementNumber + ".pdf");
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