package com.heritage.reportservice;

import com.github.tomakehurst.wiremock.WireMockServer;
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

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class ClaimReportSimulationTest {

    @Autowired
    private MockMvc mockMvc;

    private static WireMockServer wireMockServer;

    @BeforeAll
    static void startWireMock() {
        // Ensure this port matches application.services.quotation-service-url in your test properties
        wireMockServer = new WireMockServer(8081);
        wireMockServer.start();
    }

    @AfterAll
    static void stopWireMock() {
        wireMockServer.stop();
    }

    @Test
    void testClaimReportDownloadSimulation() throws Exception {
        Long claimId = 7700L;

        // 1. STUB: Mocking the internal claim endpoint in the Quotation Service
        wireMockServer.stubFor(get(urlEqualTo("/api/v1/claims/internal/" + claimId))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                    {
                        "id": 123,
                        "policyId": 5005,
                        "claimNumber": "CLM-H-9988",
                        "insuredName": "Abraham Heritage",
                        "productName": "Motor Private",
                        "policyName": "Comprehensive Cover",
                        "notificationDate": "2026-02-27T10:00:00",
                        "lossDate": "2026-02-25T14:30:00"
                    }
                """)));

        // 2. ACT: Call the Claim Report Controller
        MvcResult result = mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/claims-reports/" + claimId + "/download"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_PDF_VALUE))
                .andReturn();

        // 3. VERIFY: Extract and check PDF contents
        byte[] pdfBytes = result.getResponse().getContentAsByteArray();

        java.nio.file.Path outputPath = java.nio.file.Paths.get("target/test-reports/claim-report.pdf");
        java.nio.file.Files.createDirectories(outputPath.getParent());
        java.nio.file.Files.write(outputPath, pdfBytes);
        System.out.println("PDF saved to: " + outputPath.toAbsolutePath());

        // Save file for manual debugging
        File file = new File("target/Claim_Report_" + claimId + ".pdf");
        try (FileOutputStream fos = new FileOutputStream(file)) {
            fos.write(pdfBytes);
        }

        String pdfText = extractTextFromPdf(pdfBytes);
        System.out.println("--- EXTRACTED CLAIM PDF TEXT ---");
        System.out.println(pdfText);

        // Core Content Assertions
        assertTrue(pdfText.contains("HERITAGE INSURANCE"),        "Title missing");
        assertTrue(pdfText.contains("CLM-H-9988"),                "Claim reference missing");
        assertTrue(pdfText.contains("Abraham Heritage"),           "Insured name missing");
        assertTrue(pdfText.contains("Motor Private"),              "Product missing");
        assertTrue(pdfText.contains("Comprehensive Cover"),        "Policy name missing");
        assertTrue(pdfText.contains("5005"),                       "Policy ref missing");
        assertTrue(pdfText.contains("Feb 25, 2026"),               "Date of loss missing");
        assertTrue(pdfText.contains("Feb 27, 2026"),               "Date reported missing");
    }

    private String extractTextFromPdf(byte[] content) throws IOException {
        try (PDDocument doc = PDDocument.load(content)) {
            return new PDFTextStripper().getText(doc);
        }
    }
}