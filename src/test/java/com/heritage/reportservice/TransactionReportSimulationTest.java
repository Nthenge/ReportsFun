package com.heritage.reportservice;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.io.IOException;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class TransactionReportSimulationTest {

    @Autowired
    private MockMvc mockMvc;

    private static WireMockServer wireMockServer;

    @BeforeAll
    static void startWireMock() {
        wireMockServer = new WireMockServer(8081);
        wireMockServer.start();
        WireMock.configureFor("localhost", 8081);
    }

    @AfterAll
    static void stopWireMock() {
        if (wireMockServer != null) {
            wireMockServer.stop();
        }
    }

    @Test
    void testFullTransactionReportDownloadSimulation() throws Exception {
        String endorsementNo = "END-778899";

        // 1. SETUP: JSON matching your TransactionEventDTO
        // Note: "id" maps to externalId via @JsonProperty("id")
        String mockJsonResponse = """
            {
                "id": 1001,
                "productName": "Motor Private",
                "transactionDate": "2026-02-27T10:00:00",
                "endorsementNumber": "%s",
                "transactionAmount": 25000.50,
                "startDate": "2026-01-01T00:00:00",
                "endDate": "2026-12-31T23:59:59",
                "status": "CANCELLED",
                "typeOfTransaction": "NEW_BUSINESS"
            }
            """.formatted(endorsementNo);

        // 2. STUB: Mock the Quotation Service
        wireMockServer.stubFor(WireMock.get(urlEqualTo("/api/v1/transactions/endorsement/" + endorsementNo))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody(mockJsonResponse)));

        // 3. ACT: Call your TransactionReportController
        // Path: /api/v1/transaction-reports/download/{endorsementNumber}
        MvcResult result = mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/transactions-reports/download/" + endorsementNo))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_PDF_VALUE))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"Endorsement_Report_END-778899.pdf\""))
                .andReturn();

        // 4. VERIFY: PDF Content
        byte[] pdfBytes = result.getResponse().getContentAsByteArray();

        java.nio.file.Path outputPath = java.nio.file.Paths.get("target/test-reports/transactions-report.pdf");
        java.nio.file.Files.createDirectories(outputPath.getParent());
        java.nio.file.Files.write(outputPath, pdfBytes);
        System.out.println("PDF saved to: " + outputPath.toAbsolutePath());

        String pdfText = extractTextFromPdf(pdfBytes);

        System.out.println("--- TRANSACTION PDF CONTENT ---");
        System.out.println(pdfText);

        assertTrue(pdfText.contains("Motor Private"), "Product Name missing");
        assertTrue(pdfText.contains(endorsementNo), "Endorsement Number missing");
        assertTrue(pdfText.contains("25000.50"), "Transaction Amount missing");
        assertTrue(pdfText.contains("CANCELLED"), "Status missing");
    }

    private String extractTextFromPdf(byte[] content) throws IOException {
        try (PDDocument doc = PDDocument.load(content)) {
            return new PDFTextStripper().getText(doc);
        }
    }
}