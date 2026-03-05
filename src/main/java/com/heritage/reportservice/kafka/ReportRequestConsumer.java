package com.heritage.reportservice.kafka;

import com.heritage.reportservice.Utils.BulkReportJobTracker;
import com.heritage.reportservice.dto.request.ReportRequestEvent;
import com.heritage.reportservice.service.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.retrytopic.TopicSuffixingStrategy;
import org.springframework.retry.annotation.Backoff;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReportRequestConsumer {

    private final PolicyReportService      policyReportService;
    private final ClaimReportService       claimReportService;
    private final PaymentReportService     paymentReportService;
    private final TransactionReportService transactionReportService;
    private final DocumentReportService    documentReportService;
    private final CustomerReportService    customerReportService;
    private final BulkReportJobTracker     jobTracker;

    @RetryableTopic(
            attempts = "3",                          // try 3 times before giving up
            backoff = @Backoff(delay = 2000, multiplier = 2),  // wait 2s, then 4s
            topicSuffixingStrategy = TopicSuffixingStrategy.SUFFIX_WITH_INDEX_VALUE,
            dltTopicSuffix = "-dlt"                  // dead letter topic name
    )
    @KafkaListener(topics = "report.requested", groupId = "report-service")
    public void handleReportRequest(ConsumerRecord<String, ReportRequestEvent> record) {
        ReportRequestEvent event = record.value();

        // Guard against null events (bad message that slipped through)
        if (event == null) {
            log.error("Received null event from topic: {} partition: {} offset: {}",
                    record.topic(), record.partition(), record.offset());
            return;
        }

        log.info("Consuming | type: {} | ref: {} | jobId: {} | partition: {} | offset: {}",
                event.getReportType(),
                event.getReferenceId(),
                event.getJobId(),
                record.partition(),
                record.offset());

        try {
            byte[] pdf = switch (event.getReportType()) {
                case "POLICY"      -> policyReportService.generatePolicyPdf(event.getReferenceId());
                case "CLAIM"       -> claimReportService.generateClaimPdf(Long.valueOf(event.getReferenceId()));
                case "PAYMENT"     -> paymentReportService.generatePaymentPdf(event.getReferenceId());
                case "TRANSACTION" -> transactionReportService.generateTransactionPdf(event.getReferenceId());
                case "DOCUMENT"    -> documentReportService.generateDocumentSummaryPdf(Long.valueOf(event.getReferenceId()));
                case "CUSTOMER"    -> customerReportService.generateCustomerPdf(event.getReferenceId());
                default -> throw new IllegalArgumentException("Unknown report type: " + event.getReportType());
            };

            jobTracker.markSuccess(event.getJobId(), event.getReferenceId(), pdf);
            log.info("Generated {} report | ref: {} | jobId: {}",
                    event.getReportType(), event.getReferenceId(), event.getJobId());

        } catch (Exception e) {
            log.error("Failed to generate {} report | ref: {} | jobId: {} | reason: {}",
                    event.getReportType(), event.getReferenceId(), event.getJobId(), e.getMessage());

            jobTracker.markFailed(event.getJobId(), event.getReferenceId(), e.getMessage());

            // Re-throw so @RetryableTopic kicks in and retries
            throw new RuntimeException("Report generation failed for ref: "
                    + event.getReferenceId(), e);
        }
    }

    // Dead letter handler — called after all retries are exhausted
    @KafkaListener(topics = "report.requested-dlt", groupId = "report-service")
    public void handleDeadLetter(ConsumerRecord<String, ReportRequestEvent> record) {
        ReportRequestEvent event = record.value();

        if (event == null) {
            log.error("Dead letter received with null event | partition: {} offset: {}",
                    record.partition(), record.offset());
            return;
        }

        log.error("DEAD LETTER | All retries exhausted | type: {} | ref: {} | jobId: {}",
                event.getReportType(), event.getReferenceId(), event.getJobId());

        // Mark as permanently failed in the job tracker
        jobTracker.markFailed(
                event.getJobId(),
                event.getReferenceId(),
                "All retries exhausted — moved to dead letter topic"
        );
    }
}