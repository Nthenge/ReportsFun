package com.heritage.reportservice.service.impl;

import com.heritage.reportservice.client.QuotationServiceClient;
import com.heritage.reportservice.dto.event.PolicyReportEventDTO;
import com.heritage.reportservice.dto.response.PolicyReportResponse;
import com.heritage.reportservice.mapper.PolicyReportMapper;
import com.heritage.reportservice.service.PolicyReportService;
import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.pdf.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class PolicyReportServiceImpl implements PolicyReportService {

    private final QuotationServiceClient quotationServiceClient;
    private final PolicyReportMapper mapper;

    private static final DateTimeFormatter GENERATED_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("MMM dd, yyyy h:mm a", Locale.ENGLISH);
    private static final DecimalFormat CURRENCY_FORMATTER = new DecimalFormat("#,##0.00");

    private static final Color HERITAGE_RED        = new Color(180, 0, 35);
    private static final Color HERITAGE_DARK       = new Color(30, 30, 30);
    private static final Color HERITAGE_GREY       = new Color(100, 100, 100);
    private static final Color HERITAGE_LIGHT_GREY = new Color(245, 245, 245);
    private static final Color HERITAGE_WHITE      = Color.WHITE;
    private static final Color STATUS_GREEN        = new Color(204, 255, 204);
    private static final Color STATUS_YELLOW       = new Color(255, 243, 176);
    private static final Color WARNING_RED         = new Color(255, 204, 204);

    public PolicyReportResponse getByPolicyNumber(String policyNumber) {
        log.info("Fetching policy data for: {}", policyNumber);
        PolicyReportEventDTO data = quotationServiceClient.fetchByPolicyNumber(policyNumber);
        return mapper.toResponse(data);
    }

    private String calculateReadablePeriod(LocalDate start, LocalDate end) {
        if (start == null || end == null) return "N/A";
        Period period = Period.between(start, end);
        StringBuilder sb = new StringBuilder();
        if (period.getYears() > 0)   sb.append(period.getYears()).append(period.getYears() == 1 ? " Year " : " Years ");
        if (period.getMonths() > 0)  sb.append(period.getMonths()).append(period.getMonths() == 1 ? " Month " : " Months ");
        if (period.getDays() > 0)    sb.append(period.getDays()).append(period.getDays() == 1 ? " Day" : " Days");
        return sb.toString().isEmpty() ? "0 Days" : sb.toString().trim();
    }

    @Override
    public byte[] generatePolicyPdf(String policyNumber) {
        PolicyReportResponse data = getByPolicyNumber(policyNumber);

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
            headerCell.addElement(new Paragraph("Heritage Insurance Company Ltd  |  Policy Report", subFont));
            headerTable.addCell(headerCell);
            document.add(headerTable);

            addField(document, "Generated:", LocalDateTime.now().format(GENERATED_TIME_FORMATTER), labelFont, valueFont);
            document.add(new Paragraph(" "));

            document.add(redDivider());
            document.add(new Paragraph(" "));

            LocalDate effectiveEnd = (data.getCancellationDate() != null)
                    ? data.getCancellationDate() : data.getEndDate();

            if (data.getCancellationDate() != null) {
                addStatusBanner(document, "STATUS: CANCELLED ON " + data.getCancellationDate(), WARNING_RED);
            } else if (data.getEndDate() != null && data.getEndDate().isBefore(LocalDate.now())) {
                addStatusBanner(document, "STATUS: EXPIRED", WARNING_RED);
            } else {
                addStatusBanner(document, "STATUS: ACTIVE", STATUS_GREEN);
            }

            document.add(new Paragraph(" "));

            document.add(sectionHeader("Policy Details", sectionFont));

            String readablePeriod = calculateReadablePeriod(data.getStartDate(), effectiveEnd);

            PdfPTable policyTable = new PdfPTable(2);
            policyTable.setWidthPercentage(100);
            policyTable.setWidths(new float[]{2f, 3f});
            policyTable.setSpacingAfter(10f);

            addRow(policyTable, "Policy Number", data.getPolicyNumber(),              labelFont, valueFont, true);
            addRow(policyTable, "Product Name",  data.getProductName(),               labelFont, valueFont, false);
            addRow(policyTable, "Cover Type",    data.getCoverType(),                 labelFont, valueFont, true);
            addRow(policyTable, "Cover Period",  readablePeriod,                      labelFont, valueFont, false);
            addRow(policyTable, "Start Date",    String.valueOf(data.getStartDate()), labelFont, valueFont, true);
            addRow(policyTable, "End Date",      String.valueOf(data.getEndDate()),   labelFont, valueFont, false);
            document.add(policyTable);

            document.add(sectionHeader("Risk Information (Motor)", sectionFont));

            PdfPTable riskTable = new PdfPTable(2);
            riskTable.setWidthPercentage(100);
            riskTable.setWidths(new float[]{2f, 3f});
            riskTable.setSpacingAfter(10f);

            addRow(riskTable, "Registration",       data.getRegistrationNumber(),                 labelFont, valueFont, true);
            addRow(riskTable, "Vehicle Make",        data.getVehicleMake(),                        labelFont, valueFont, false);
            addRow(riskTable, "Year of Manufacture", String.valueOf(data.getYom()),                labelFont, valueFont, true);
            addRow(riskTable, "Valuation Done",      data.isValuation() ? "YES" : "NO",           labelFont, valueFont, false);
            document.add(riskTable);

            document.add(sectionHeader("Financial Summary", sectionFont));

            PdfPTable finTable = new PdfPTable(2);
            finTable.setWidthPercentage(100);
            finTable.setWidths(new float[]{2f, 3f});
            finTable.setSpacingAfter(10f);

            addRow(finTable, "Sum Insured",   "KES " + CURRENCY_FORMATTER.format(data.getSumInsured()),    labelFont, valueFont, true);
            addRow(finTable, "Gross Premium", "KES " + CURRENCY_FORMATTER.format(data.getGrossPremium()), labelFont, valueFont, false);
            document.add(finTable);

            document.add(new Paragraph(" "));
            document.add(redDivider());
            document.add(new Paragraph(" "));

            Paragraph footer = new Paragraph("Thank you for choosing Heritage Insurance.", footerFont);
            footer.setAlignment(Element.ALIGN_CENTER);
            document.add(footer);

            document.close();
            log.info("Successfully generated Policy PDF for: {}", policyNumber);
            return out.toByteArray();

        } catch (Exception e) {
            log.error("Error generating Policy PDF for {}: {}", policyNumber, e.getMessage());
            throw new RuntimeException("Policy report generation failed for " + policyNumber);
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

    private void addStatusBanner(Document doc, String text, Color bg) throws DocumentException {
        Font bannerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, HERITAGE_DARK);
        PdfPTable banner = new PdfPTable(1);
        banner.setWidthPercentage(100);
        PdfPCell cell = new PdfPCell(new Phrase(text, bannerFont));
        cell.setBackgroundColor(bg);
        cell.setPadding(8);
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        banner.addCell(cell);
        doc.add(banner);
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