package com.transitflow.service.pdf;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.transitflow.domain.model.Booking;
import com.transitflow.domain.model.Payment;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * Builder for generating official payment receipt PDFs per PRD §6.8 and Phase 7.
 */
public class PaymentReceiptPdfBuilder {

    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm:ss");

    private Booking booking;
    private Payment payment;

    public PaymentReceiptPdfBuilder booking(Booking booking) {
        this.booking = booking;
        return this;
    }

    public PaymentReceiptPdfBuilder payment(Payment payment) {
        this.payment = payment;
        return this;
    }

    public byte[] build() {
        Objects.requireNonNull(booking, "Booking must not be null to build receipt PDF");

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(document, out);
            document.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, new Color(13, 110, 253));
            Font subtitleFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.DARK_GRAY);
            Font sectionHeadingFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, new Color(33, 37, 41));
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.BLACK);
            Font regularFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.BLACK);
            Font smallFont = FontFactory.getFont(FontFactory.HELVETICA, 8, Color.GRAY);

            // Title
            Paragraph title = new Paragraph("TRANSITFLOW", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);

            Paragraph subtitle = new Paragraph("Official Payment Receipt", subtitleFont);
            subtitle.setAlignment(Element.ALIGN_CENTER);
            subtitle.setSpacingAfter(20f);
            document.add(subtitle);

            // Receipt Summary Box
            PdfPTable receiptTable = new PdfPTable(2);
            receiptTable.setWidthPercentage(100);
            receiptTable.setWidths(new float[]{1.5f, 2.5f});
            receiptTable.setSpacingAfter(15f);

            String gatewayRef = payment != null && payment.getGatewayReference() != null ? payment.getGatewayReference() : "SIM-" + booking.getReference();
            String paidAtStr = payment != null && payment.getPaidAt() != null ? payment.getPaidAt().format(DATE_TIME_FORMAT) : booking.getUpdatedAt().format(DATE_TIME_FORMAT);
            String methodStr = payment != null && payment.getMethod() != null ? payment.getMethod().name() : "ONLINE";
            String statusStr = payment != null && payment.getStatus() != null ? payment.getStatus().name() : "SUCCESS";
            String amountStr = payment != null ? payment.getAmount().toPlainString() : booking.getTotalAmount().toPlainString();

            addTableRow(receiptTable, "Receipt / Transaction ID", gatewayRef, boldFont, regularFont);
            addTableRow(receiptTable, "Booking Reference", booking.getReference(), boldFont, regularFont);
            addTableRow(receiptTable, "Transaction Date & Time", paidAtStr, boldFont, regularFont);
            addTableRow(receiptTable, "Payment Method", methodStr, boldFont, regularFont);
            addTableRow(receiptTable, "Payment Status", statusStr, boldFont, regularFont);

            document.add(receiptTable);

            // Passenger and Journey Details
            Paragraph customerHeading = new Paragraph("CUSTOMER & JOURNEY INFORMATION", sectionHeadingFont);
            customerHeading.setSpacingAfter(6f);
            document.add(customerHeading);

            PdfPTable customerTable = new PdfPTable(2);
            customerTable.setWidthPercentage(100);
            customerTable.setWidths(new float[]{1.5f, 2.5f});
            customerTable.setSpacingAfter(15f);

            addTableRow(customerTable, "Customer Name", booking.getPassenger().getFullName(), boldFont, regularFont);
            addTableRow(customerTable, "Email Address", booking.getPassenger().getEmail(), boldFont, regularFont);
            addTableRow(customerTable, "Phone Number", booking.getPassenger().getPhone() != null ? booking.getPassenger().getPhone() : "N/A", boldFont, regularFont);
            addTableRow(customerTable, "Route", booking.getTrip().getRoute().getSource() + " -> " + booking.getTrip().getRoute().getDestination(), boldFont, regularFont);
            addTableRow(customerTable, "Departure Date & Time", booking.getTrip().getDepartureAt().format(DATE_TIME_FORMAT), boldFont, regularFont);

            document.add(customerTable);

            // Financial Summary
            Paragraph amountHeading = new Paragraph("AMOUNT DETAILS", sectionHeadingFont);
            amountHeading.setSpacingAfter(6f);
            document.add(amountHeading);

            PdfPTable amountTable = new PdfPTable(2);
            amountTable.setWidthPercentage(100);
            amountTable.setWidths(new float[]{2.5f, 1.5f});
            amountTable.setSpacingAfter(20f);

            PdfPCell totalLabelCell = new PdfPCell(new Phrase("Total Paid (Inclusive of all taxes and fees)", boldFont));
            totalLabelCell.setBackgroundColor(new Color(240, 248, 255));
            totalLabelCell.setPadding(8f);
            amountTable.addCell(totalLabelCell);

            PdfPCell totalValueCell = new PdfPCell(new Phrase("INR " + amountStr, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, new Color(25, 135, 84))));
            totalValueCell.setBackgroundColor(new Color(240, 248, 255));
            totalValueCell.setPadding(8f);
            totalValueCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
            amountTable.addCell(totalValueCell);

            document.add(amountTable);

            // Note
            Paragraph note = new Paragraph("This is a computer-generated receipt and requires no physical signature. Keep this receipt for your financial records.", smallFont);
            note.setAlignment(Element.ALIGN_CENTER);
            document.add(note);

            document.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate payment receipt PDF: " + e.getMessage(), e);
        }
    }

    private void addTableRow(PdfPTable table, String label, String value, Font labelFont, Font valueFont) {
        PdfPCell labelCell = new PdfPCell(new Phrase(label, labelFont));
        labelCell.setPadding(6f);
        labelCell.setBackgroundColor(new Color(248, 249, 250));
        table.addCell(labelCell);

        PdfPCell valueCell = new PdfPCell(new Phrase(value, valueFont));
        valueCell.setPadding(6f);
        table.addCell(valueCell);
    }
}
