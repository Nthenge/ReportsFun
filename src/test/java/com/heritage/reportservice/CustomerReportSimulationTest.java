package com.heritage.reportservice;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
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
public class CustomerReportSimulationTest {

    @Autowired
    private MockMvc mockMvc;

    private static WireMockServer wireMockServer;

    @BeforeAll
    static void startWireMock() {
        // Using WireMockConfiguration for better control
        wireMockServer = new WireMockServer(WireMockConfiguration.wireMockConfig().port(8081));
        wireMockServer.start();
        configureFor("localhost", 8081);
    }

    @BeforeEach
    void resetStubs() {
        wireMockServer.resetAll();
    }

    @AfterAll
    static void stopWireMock() {
        wireMockServer.stop();
    }

    @Test
    void testCustomerReportDownloadSimulation() throws Exception {
        String email = "customer@example.com";

        // Stub 1: User Service
        // Ensure the fields here match CustomerReportEventDTO exactly
        wireMockServer.stubFor(get(urlPathMatching("/api/v1/users/details/.*"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
    {
        "status": 1,
        "message": "User found",
        "data": {
            "firstName": "Oliver",
            "lastName": "Twist",
            "email": "customer@example.com",
            "phoneNumber": "0711223344",
            "userType": "INDIVIDUAL",
            "idNumber": "ID-12345"
        }
    }
""")));

        // Stub 2: Quotation Service
        wireMockServer.stubFor(get(urlPathEqualTo("/api/v1/quotations/latest"))
                .withQueryParam("email", equalTo(email))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                            {
                                "id": 5001,
                                "status": "ACTIVE",
                                "email": "customer@example.com"
                            }
                        """)));

        // Execute Request
        MvcResult result = mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/customers-reports/" + email + "/download"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_PDF_VALUE))
                .andReturn();

        byte[] pdfBytes = result.getResponse().getContentAsByteArray();

        java.nio.file.Path outputPath = java.nio.file.Paths.get("target/test-reports/customer-report.pdf");
        java.nio.file.Files.createDirectories(outputPath.getParent());
        java.nio.file.Files.write(outputPath, pdfBytes);
        System.out.println("PDF saved to: " + outputPath.toAbsolutePath());

        String pdfText = extractTextFromPdf(pdfBytes);

        System.out.println("\n========== CUSTOMER REPORT PDF CONTENT ==========");
        System.out.println(pdfText);
        System.out.println("=================================================\n");

        assertTrue(pdfText.contains("Oliver Twist"), "Name missing in PDF");
        assertTrue(pdfText.contains("5001"), "Quote ID missing in PDF");
    }
    private String extractTextFromPdf(byte[] content) throws IOException {
        try (PDDocument doc = PDDocument.load(content)) {
            return new PDFTextStripper().getText(doc);
        }
    }
}