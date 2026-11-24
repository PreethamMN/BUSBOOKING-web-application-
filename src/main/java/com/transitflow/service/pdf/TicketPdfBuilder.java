package com.transitflow.service.pdf;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.transitflow.domain.model.Booking;
import com.transitflow.domain.model.BookingSeat;
import com.transitflow.domain.model.BusStop;
import com.transitflow.domain.model.Ticket;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Builder for generating official PDF passenger tickets with embedded ZXing QR code per PRD §6.8 and §9.2.
 */
public class TicketPdfBuilder {

    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy");

    private Booking booking;
    private Ticket ticket;
    private List<BusStop> stops = Collections.emptyList();
    private int qrWidth = 140;
    private int qrHeight = 140;

    public TicketPdfBuilder booking(Booking booking) {
        this.booking = booking;
        return this;
    }

    public TicketPdfBuilder ticket(Ticket ticket) {
        this.ticket = ticket;
        return this;
    }

    public TicketPdfBuilder stops(List<BusStop> stops) {
        if (stops != null) {
            this.stops = stops;
        }
        return this;
    }

    public TicketPdfBuilder qrDimensions(int width, int height) {
        this.qrWidth = width;
        this.qrHeight = height;
        return this;
    }

    public byte[] build() {
        Objects.requireNonNull(booking, "Booking must not be null to build ticket PDF");

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(document, out);
            document.open();

            // Styling fonts
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, new Color(13, 110, 253));
            Font subtitleFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.DARK_GRAY);
            Font sectionHeadingFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, new Color(33, 37, 41));
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.BLACK);
            Font regularFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.BLACK);
            Font smallFont = FontFactory.getFont(FontFactory.HELVETICA, 8, Color.GRAY);

            // Header banner
            Paragraph title = new Paragraph("TRANSITFLOW", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);

            Paragraph subtitle = new Paragraph("Official Electronic Bus Ticket & Boarding Pass", subtitleFont);
            subtitle.setAlignment(Element.ALIGN_CENTER);
            subtitle.setSpacingAfter(15f);
            document.add(subtitle);

            // Two-column Top Table: Details on Left, QR Code on Right
            PdfPTable topTable = new PdfPTable(2);
            topTable.setWidthPercentage(100);
            topTable.setWidths(new float[]{3f, 1.5f});
            topTable.setSpacingAfter(15f);

            // Left Cell: Booking Reference and Ticket Details
            PdfPCell leftCell = new PdfPCell();
            leftCell.setBorder(Rectangle.NO_BORDER);

            String ticketNum = ticket != null ? ticket.getTicketNumber() : "N/A";
            String issuedAtStr = ticket != null ? ticket.getIssuedAt().format(DATE_TIME_FORMAT) : booking.getCreatedAt().format(DATE_TIME_FORMAT);

            Paragraph refPara = new Paragraph("Booking Reference: " + booking.getReference(), FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, new Color(25, 135, 84)));
            refPara.setSpacingAfter(4f);
            leftCell.addElement(refPara);

            leftCell.addElement(new Paragraph("Ticket Number: " + ticketNum, boldFont));
            leftCell.addElement(new Paragraph("Status: " + booking.getStatus().name(), boldFont));
            leftCell.addElement(new Paragraph("Issued At: " + issuedAtStr, regularFont));
            leftCell.addElement(new Paragraph("Passenger Name: " + booking.getPassenger().getFullName(), regularFont));
            leftCell.addElement(new Paragraph("Passenger Code: " + booking.getPassenger().getPassengerCode(), regularFont));
            leftCell.addElement(new Paragraph("Email: " + booking.getPassenger().getEmail(), regularFont));
            leftCell.addElement(new Paragraph("Contact Phone: " + (booking.getPassenger().getPhone() != null ? booking.getPassenger().getPhone() : "N/A"), regularFont));

            topTable.addCell(leftCell);

            // Right Cell: QR Code
            PdfPCell rightCell = new PdfPCell();
            rightCell.setBorder(Rectangle.NO_BORDER);
            rightCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            rightCell.setVerticalAlignment(Element.ALIGN_MIDDLE);

            byte[] qrBytes = generateQrCode(booking.getReference(), qrWidth, qrHeight);
            Image qrImage = Image.getInstance(qrBytes);
            qrImage.setAlignment(Element.ALIGN_CENTER);
            rightCell.addElement(qrImage);

            Paragraph qrCaption = new Paragraph("Scan at Boarding\n(" + booking.getReference() + ")", smallFont);
            qrCaption.setAlignment(Element.ALIGN_CENTER);
            rightCell.addElement(qrCaption);

            topTable.addCell(rightCell);
            document.add(topTable);

            // Journey Information Table
            Paragraph journeyTitle = new Paragraph("JOURNEY & BUS DETAILS", sectionHeadingFont);
            journeyTitle.setSpacingAfter(6f);
            document.add(journeyTitle);

            PdfPTable journeyTable = new PdfPTable(4);
            journeyTable.setWidthPercentage(100);
            journeyTable.setSpacingAfter(15f);

            addHeaderCell(journeyTable, "Route Code");
            addHeaderCell(journeyTable, "Origin");
            addHeaderCell(journeyTable, "Destination");
            addHeaderCell(journeyTable, "Departure Date & Time");

            journeyTable.addCell(createCell(booking.getTrip().getRoute().getCode(), regularFont));
            journeyTable.addCell(createCell(booking.getTrip().getRoute().getSource(), regularFont));
            journeyTable.addCell(createCell(booking.getTrip().getRoute().getDestination(), regularFont));
            journeyTable.addCell(createCell(booking.getTrip().getDepartureAt().format(DATE_TIME_FORMAT), boldFont));

            addHeaderCell(journeyTable, "Bus Registration");
            addHeaderCell(journeyTable, "Category");
            addHeaderCell(journeyTable, "Distance (km)");
            addHeaderCell(journeyTable, "Est. Arrival Time");

            journeyTable.addCell(createCell(booking.getTrip().getBus().getRegistrationNumber(), regularFont));
            journeyTable.addCell(createCell(booking.getTrip().getBus().getCategory().name(), regularFont));
            journeyTable.addCell(createCell(booking.getTrip().getRoute().getDistanceKm().toPlainString() + " km", regularFont));
            journeyTable.addCell(createCell(booking.getTrip().getArrivalAt().format(DATE_TIME_FORMAT), regularFont));

            document.add(journeyTable);

            // Reserved Seats Table
            Paragraph seatsTitle = new Paragraph("SEAT RESERVATION & FARE BREAKDOWN", sectionHeadingFont);
            seatsTitle.setSpacingAfter(6f);
            document.add(seatsTitle);

            PdfPTable seatTable = new PdfPTable(3);
            seatTable.setWidthPercentage(100);
            seatTable.setSpacingAfter(15f);

            addHeaderCell(seatTable, "Reserved Seats");
            addHeaderCell(seatTable, "Seat Count");
            addHeaderCell(seatTable, "Total Amount Paid");

            String seatList = booking.getBookingSeats().stream()
                    .map(BookingSeat::getSeatNumber)
                    .sorted()
                    .collect(Collectors.joining(", "));

            seatTable.addCell(createCell(seatList.isEmpty() ? "None" : seatList, boldFont));
            seatTable.addCell(createCell(String.valueOf(booking.getBookingSeats().size()), regularFont));
            seatTable.addCell(createCell("INR " + booking.getTotalAmount().toPlainString(), boldFont));

            document.add(seatTable);

            // Intermediate Stops (if present)
            if (!stops.isEmpty()) {
                Paragraph stopsTitle = new Paragraph("ROUTE STOPS & TIMINGS", sectionHeadingFont);
                stopsTitle.setSpacingAfter(6f);
                document.add(stopsTitle);

                PdfPTable stopsTable = new PdfPTable(4);
                stopsTable.setWidthPercentage(100);
                stopsTable.setSpacingAfter(15f);

                addHeaderCell(stopsTable, "Stop Order");
                addHeaderCell(stopsTable, "Stop Name");
                addHeaderCell(stopsTable, "Distance from Origin");
                addHeaderCell(stopsTable, "Minutes from Dep.");

                for (BusStop stop : stops) {
                    stopsTable.addCell(createCell(String.valueOf(stop.getStopOrder()), regularFont));
                    stopsTable.addCell(createCell(stop.getStopName(), regularFont));
                    stopsTable.addCell(createCell(stop.getDistanceFromSourceKm().toPlainString() + " km", regularFont));
                    stopsTable.addCell(createCell(String.valueOf(stop.getMinutesFromDeparture()) + " min", regularFont));
                }
                document.add(stopsTable);
            }

            // Boarding & Important Instructions
            Paragraph termsHeading = new Paragraph("IMPORTANT BOARDING INSTRUCTIONS", sectionHeadingFont);
            termsHeading.setSpacingAfter(4f);
            document.add(termsHeading);

            Paragraph terms = new Paragraph(
                    "1. Please report at the boarding point at least 15 minutes before the departure time.\n" +
                    "2. Passengers must present a valid government-issued photo ID along with this ticket.\n" +
                    "3. Cancellation and refund are subject to the applicable TransitFlow cancellation policy.\n" +
                    "4. For support or queries, contact support@transitflow.com or visit your passenger portal.",
                    smallFont
            );
            terms.setSpacingAfter(15f);
            document.add(terms);

            // Footer
            Paragraph footer = new Paragraph("TransitFlow Smart Intercity Transit System — Have a safe journey!", smallFont);
            footer.setAlignment(Element.ALIGN_CENTER);
            document.add(footer);

            document.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate PDF ticket: " + e.getMessage(), e);
        }
    }

    private byte[] generateQrCode(String text, int width, int height) throws Exception {
        QRCodeWriter qrCodeWriter = new QRCodeWriter();
        BitMatrix bitMatrix = qrCodeWriter.encode(text, BarcodeFormat.QR_CODE, width, height);
        ByteArrayOutputStream pngStream = new ByteArrayOutputStream();
        MatrixToImageWriter.writeToStream(bitMatrix, "PNG", pngStream);
        return pngStream.toByteArray();
    }

    private void addHeaderCell(PdfPTable table, String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE)));
        cell.setBackgroundColor(new Color(52, 58, 64));
        cell.setPadding(6f);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        table.addCell(cell);
    }

    private PdfPCell createCell(String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setPadding(6f);
        cell.setHorizontalAlignment(Element.ALIGN_LEFT);
        return cell;
    }
}
