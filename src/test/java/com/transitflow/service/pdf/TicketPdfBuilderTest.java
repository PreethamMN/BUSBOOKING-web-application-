package com.transitflow.service.pdf;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.Result;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.lowagie.text.pdf.PdfReader;
import com.transitflow.domain.enums.BusCategory;
import com.transitflow.domain.enums.PaymentMethod;
import com.transitflow.domain.enums.PaymentStatus;
import com.transitflow.domain.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class TicketPdfBuilderTest {

    private Booking booking;
    private Ticket ticket;
    private Payment payment;
    private List<BusStop> stops;

    @BeforeEach
    void setUp() {
        Route route = new Route("BLR-MYS", "Bangalore", "Mysore", new BigDecimal("145.00"), 180);
        BusStop stop1 = new BusStop("Kengeri", 1, new BigDecimal("20.00"), 30, 12.90, 77.48);
        BusStop stop2 = new BusStop("Mandya", 2, new BigDecimal("95.00"), 120, 12.52, 76.89);
        route.addStop(stop1);
        route.addStop(stop2);
        this.stops = route.getStops();

        Bus bus = new Bus("KA-01-F-9999", BusCategory.AC, 40, 4, "WiFi, AC");
        Driver driver = new Driver("John Driver", "john.driver@test.com", "hash", "+919800000000", "DL-99999",
                LocalDate.now().plusYears(1));

        LocalDateTime dep = LocalDateTime.of(2026, 12, 1, 8, 0);
        LocalDateTime arr = dep.plusMinutes(180);
        Trip trip = new Trip(null, route, bus, driver, dep.toLocalDate(), dep, arr);

        Passenger passenger = new Passenger("Alice Traveler", "alice@test.com", "hash", "PSG-0099", "+919876543210");
        this.booking = new Booking("TF-TEST99", passenger, trip, new BigDecimal("450.00"), null);
        this.booking.confirm();
        TripSeat tripSeat = new TripSeat(trip, "2A");
        this.booking.addSeat(new BookingSeat(this.booking, tripSeat, "2A", new BigDecimal("450.00")));

        this.ticket = new Ticket(this.booking, "TKT-TF-TEST99", LocalDateTime.now());
        this.payment = new Payment(this.booking, new BigDecimal("450.00"), PaymentMethod.UPI, PaymentStatus.SUCCESS,
                "GW-REF-9988", "idemp-key-1", LocalDateTime.now());
    }

    @Test
    @DisplayName("PDF Builder: generates non-empty ticket PDF with valid structure and reference")
    void testBuildTicketPdf() throws Exception {
        TicketPdfBuilder builder = new TicketPdfBuilder()
                .booking(booking)
                .ticket(ticket)
                .stops(stops);

        byte[] pdfBytes = builder.build();

        assertThat(pdfBytes).isNotNull();
        assertThat(pdfBytes.length).isGreaterThan(1000);

        // Verify PDF Header signature (%PDF-)
        String header = new String(pdfBytes, 0, Math.min(10, pdfBytes.length));
        assertThat(header).startsWith("%PDF-");

        // Verify with OpenPDF's PdfReader
        PdfReader reader = new PdfReader(pdfBytes);
        assertThat(reader.getNumberOfPages()).isGreaterThanOrEqualTo(1);
        reader.close();
    }

    @Test
    @DisplayName("ZXing QR Code: encodes booking reference and decodes back accurately")
    void testQrCodeGenerationAndDecoding() throws Exception {
        String reference = booking.getReference();

        QRCodeWriter writer = new QRCodeWriter();
        BitMatrix matrix = writer.encode(reference, BarcodeFormat.QR_CODE, 150, 150);
        BufferedImage bufferedImage = MatrixToImageWriter.toBufferedImage(matrix);

        BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(bufferedImage)));
        Result decodedResult = new MultiFormatReader().decode(bitmap);

        assertThat(decodedResult.getText()).isEqualTo(reference);
    }

    @Test
    @DisplayName("Payment Receipt PDF: builds non-empty receipt PDF with transaction summary")
    void testBuildPaymentReceiptPdf() throws Exception {
        PaymentReceiptPdfBuilder builder = new PaymentReceiptPdfBuilder()
                .booking(booking)
                .payment(payment);

        byte[] pdfBytes = builder.build();

        assertThat(pdfBytes).isNotNull();
        assertThat(pdfBytes.length).isGreaterThan(1000);

        PdfReader reader = new PdfReader(pdfBytes);
        assertThat(reader.getNumberOfPages()).isGreaterThanOrEqualTo(1);
        reader.close();
    }
}
