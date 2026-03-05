package com.heritage.reportservice.client;

import com.heritage.reportservice.dto.event.*;
import com.heritage.reportservice.dto.externalDTO.QuotationDTO;
import com.heritage.reportservice.dto.response.BaseApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "quotation-service", url = "${application.services.quotation-service-url}")
public interface QuotationServiceClient {

    @GetMapping("/api/v1/claims/internal/{id}")
    ClaimReportEventDTO fetchClaimById(@PathVariable("id") Long id);

    @GetMapping("/api/v1/quotations/latest")
    QuotationDTO getLatestQuoteByEmail(@RequestParam("email") String email);

    @GetMapping("/api/v1/policies/{policyNumber}")
    PolicyReportEventDTO fetchByPolicyNumber(@PathVariable("policyNumber") String policyNumber);

    @GetMapping("/api/v1/transactions/endorsement/{endorsementNumber}")
    TransactionEventDTO fetchByEndorsement(@PathVariable("endorsementNumber") String endorsementNumber);

    @GetMapping("/api/v1/documents/quote/{quoteId}")
    List<DocumentReportEventDTO> fetchByQuoteId(@PathVariable Long quoteId);

    @GetMapping("/api/v1/payments/policy/{policyNumber}")
    PaymentReportEventDTO fetchByPaymentPolicyNumber(@PathVariable("policyNumber") String policyNumber);

}
