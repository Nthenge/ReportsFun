package com.heritage.reportservice;

// WireMock Imports
import com.github.tomakehurst.wiremock.WireMockServer;
import static com.github.tomakehurst.wiremock.client.WireMock.*;

// JUnit 5 Imports
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

// Spring Test Imports
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get; // THIS IS THE CORRECT 'GET'
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// PDFBox Imports (for reading the PDF)
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

// Standard Java Imports
import java.io.IOException;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class PaymentReportSimulationTest {

    @Autowired
    private MockMvc mockMvc;

    private static WireMockServer wireMockServer;

    @BeforeAll
    static void startWireMock() {
        wireMockServer = new WireMockServer(8081); // Port matches your properties
        wireMockServer.start();
    }

    @AfterAll
    static void stopWireMock() {
        wireMockServer.stop();
    }

    @Test
    void testFullPaymentReportDownloadSimulation() throws Exception {
        String policyNo = "H-12345";

        // 1. STUB: Use WireMock.get() explicitly to fix the error
        wireMockServer.stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlEqualTo("/api/v1/payments/policy/" + policyNo))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("{ \"policyNumber\": \"" + policyNo + "\", \"grossPremiumPayable\": 50000, \"paymentAmount\": 45000, \"balance\": 5000, \"modeOfPayment\": \"MPESA\", \"paymentStatus\": \"true\" }")));

        // 2. ACT: Use MockMvcRequestBuilders.get() explicitly for clarity
        MvcResult result = mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/payments-reports/" + policyNo + "/download"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_PDF_VALUE))
                .andReturn();

        byte[] pdfBytes = result.getResponse().getContentAsByteArray();

        java.nio.file.Path outputPath = java.nio.file.Paths.get("target/test-reports/payment-report.pdf");
        java.nio.file.Files.createDirectories(outputPath.getParent());
        java.nio.file.Files.write(outputPath, pdfBytes);
        System.out.println("PDF saved to: " + outputPath.toAbsolutePath());

        String pdfText = extractTextFromPdf(pdfBytes);

        System.out.println("--- EXTRACTED PDF TEXT START ---");
        System.out.println(pdfText);
        System.out.println("--- EXTRACTED PDF TEXT END ---");

        // Change these in your test:
        assertTrue(pdfText.contains("Heritage"), "Header missing");
        assertTrue(pdfText.contains("H-12345"), "Policy Number missing");
        assertTrue(pdfText.contains("5,000"), "Balance amount missing"); // Look for just the number;
    }

    private String extractTextFromPdf(byte[] content) throws IOException {
        try (PDDocument doc = PDDocument.load(content)) {
            return new PDFTextStripper().getText(doc);
        }
    }
}
