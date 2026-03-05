package com.heritage.reportservice.service.impl;

import com.heritage.reportservice.client.QuotationServiceClient;
import com.heritage.reportservice.client.UserServiceClient;
import com.heritage.reportservice.dto.event.CustomerReportEventDTO;
import com.heritage.reportservice.dto.externalDTO.QuotationDTO;
import com.heritage.reportservice.dto.response.BaseApiResponse;
import com.heritage.reportservice.dto.response.CustomerReportResponse;
import com.heritage.reportservice.exception.ReportExceptions;
import com.heritage.reportservice.mapper.CustomerReportMapper;
import com.heritage.reportservice.service.CustomerReportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.*;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerReportServiceImpl implements CustomerReportService {

    private final UserServiceClient userServiceClient;
    private final QuotationServiceClient quotationServiceClient;
    private final CustomerReportMapper mapper;

    private static final Color HERITAGE_RED        = new Color(180, 0, 35);
    private static final Color HERITAGE_DARK       = new Color(30, 30, 30);
    private static final Color HERITAGE_GREY       = new Color(100, 100, 100);
    private static final Color HERITAGE_LIGHT_GREY = new Color(245, 245, 245);
    private static final Color HERITAGE_WHITE      = Color.WHITE;

    public CustomerReportResponse getCustomerReportByEmail(String email) {
        BaseApiResponse<CustomerReportEventDTO> userResponse = userServiceClient.getRemoteUserData(email);
        if (userResponse == null || userResponse.getData() == null) {
            throw new ReportExceptions.ResourceNotFoundException("Customer not found in User Service");
        }

        CustomerReportEventDTO userData = userResponse.getData();

        try {
            QuotationDTO quote = quotationServiceClient.getLatestQuoteByEmail(email);
            if (quote != null) {
                userData.setQuoteId(quote.getId());
            }
        } catch (Exception e) {
            log.warn("Could not fetch quote for user {}: {}", email, e.getMessage());
            userData.setQuoteId(null);
        }

        return mapper.toResponse(userData);
    }

    @Override
    public byte[] generateCustomerPdf(String email) {
        CustomerReportResponse data = getCustomerReportByEmail(email);

        String type = (data.getUserType() != null) ? data.getUserType().toUpperCase() : "";
        if (!type.equals("INDIVIDUAL")) {
            log.warn("Report Generation Blocked: {} is a {} account.", email, type);
            throw new ReportExceptions.BadRequestException(
                    "Access Denied: Report generation is exclusively permitted for INDIVIDUAL accounts."
            );
        }

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM dd, yyyy hh:mm a");

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4);
            PdfWriter.getInstance(document, out);
            document.open();

            Font titleFont   = FontFactory.getFont(FontFactory.HELVETICA_BOLD,    22, HERITAGE_WHITE);
            Font subFont     = FontFactory.getFont(FontFactory.HELVETICA,         10, HERITAGE_WHITE);
            Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD,    12, HERITAGE_RED);
            Font labelFont   = FontFactory.getFont(FontFactory.HELVETICA_BOLD,    10, HERITAGE_GREY);
            Font valueFont   = FontFactory.getFont(FontFactory.HELVETICA,         10, HERITAGE_DARK);
            Font footerFont  = FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE,  9, HERITAGE_GREY);

            PdfPTable headerTable = new PdfPTable(1);
            headerTable.setWidthPercentage(100);
            headerTable.setSpacingAfter(12f);

            PdfPCell headerCell = new PdfPCell();
            headerCell.setBackgroundColor(HERITAGE_RED);
            headerCell.setPadding(16);
            headerCell.setBorder(Rectangle.NO_BORDER);
            headerCell.addElement(new Paragraph("HERITAGE INSURANCE", titleFont));
            headerCell.addElement(new Paragraph("Heritage Insurance Company Ltd  |  Individual Customer Report", subFont));
            headerTable.addCell(headerCell);
            document.add(headerTable);

            addField(document, "Report Generated:", java.time.LocalDateTime.now().format(formatter), labelFont, valueFont);
            document.add(new Paragraph(" "));

            document.add(redDivider());
            document.add(new Paragraph(" "));

            document.add(sectionHeader("Personal Information", sectionFont));

            PdfPTable personalTable = new PdfPTable(2);
            personalTable.setWidthPercentage(100);
            personalTable.setWidths(new float[]{2f, 3f});
            personalTable.setSpacingAfter(10f);

            addRow(personalTable, "Full Name",     data.getName(),        labelFont, valueFont, true);
            addRow(personalTable, "Email Address", data.getEmail(),       labelFont, valueFont, false);
            addRow(personalTable, "Phone Number",  data.getPhoneNumber(), labelFont, valueFont, true);
            addRow(personalTable, "ID Number",     data.getIdNumber() != null ? data.getIdNumber() : "N/A", labelFont, valueFont, false);

            if (data.getOccupation() != null) {
                addRow(personalTable, "Occupation", data.getOccupation(), labelFont, valueFont, true);
            }

            document.add(personalTable);

            document.add(sectionHeader("Account Status", sectionFont));

            PdfPTable accountTable = new PdfPTable(2);
            accountTable.setWidthPercentage(100);
            accountTable.setWidths(new float[]{2f, 3f});
            accountTable.setSpacingAfter(10f);

            addRow(accountTable, "User Type",         data.getUserType() + " (Verified Individual)", labelFont, valueFont, true);
            addRow(accountTable, "Quote Reference ID", data.getQuoteId() != null ? String.valueOf(data.getQuoteId()) : "N/A", labelFont, valueFont, false);

            document.add(accountTable);

            document.add(new Paragraph(" "));
            document.add(redDivider());
            document.add(new Paragraph(" "));

            Paragraph footer = new Paragraph("Thank you for choosing Heritage Insurance.", footerFont);
            footer.setAlignment(Element.ALIGN_CENTER);
            document.add(footer);

            document.close();
            return out.toByteArray();

        } catch (Exception e) {
            log.error("Error generating PDF for customer {}: {}", email, e.getMessage());
            throw new RuntimeException("Could not generate customer PDF at this time.");
        }
    }

    private PdfPTable redDivider() {
        PdfPTable divider = new PdfPTable(1);
        divider.setWidthPercentage(100);
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(HERITAGE_RED);
        cell.setFixedHeight(3f);
        cell.setBorder(Rectangle.NO_BORDER);
        divider.addCell(cell);
        return divider;
    }

    private Paragraph sectionHeader(String text, Font font) {
        Paragraph p = new Paragraph(text, font);
        p.setSpacingBefore(6f);
        p.setSpacingAfter(6f);
        return p;
    }

    private void addField(Document doc, String label, String value, Font labelFont, Font valueFont) throws DocumentException {
        Paragraph p = new Paragraph();
        p.add(new Chunk(label + " ", labelFont));
        p.add(new Chunk(value, valueFont));
        p.setSpacingAfter(3f);
        doc.add(p);
    }

    private void addRow(PdfPTable table, String label, String value, Font labelFont, Font valueFont, boolean shaded) {
        Color bg = shaded ? HERITAGE_LIGHT_GREY : HERITAGE_WHITE;

        PdfPCell labelCell = new PdfPCell(new Phrase(label, labelFont));
        labelCell.setBackgroundColor(bg);
        labelCell.setPadding(6);
        labelCell.setBorderColor(new Color(220, 220, 220));
        table.addCell(labelCell);

        PdfPCell valueCell = new PdfPCell(new Phrase(value != null ? value : "N/A", valueFont));
        valueCell.setBackgroundColor(bg);
        valueCell.setPadding(6);
        valueCell.setBorderColor(new Color(220, 220, 220));
        table.addCell(valueCell);
    }
}