package com.example.houseofada.service;

import com.example.houseofada.model.Order;
import com.example.houseofada.model.OrderItem;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.itextpdf.text.*;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Optional;

@Service
@Slf4j
public class InvoiceService {

    @Transactional(readOnly = true)
    public ByteArrayInputStream generateInvoice(Optional<Order> orderOpt) throws Exception {

        log.info("===== Generating Invoice =====");

        if (orderOpt.isEmpty()) {
            log.error("❌ ERROR: Order not found. Optional<Order> is EMPTY");
            throw new Exception("Order not found");
        }

        Order order = orderOpt.get();

        log.info("✅ Order Loaded: ID = {}", order.getId());

        Document document = new Document(PageSize.A4, 40, 40, 60, 40);
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        try {
            PdfWriter writer = PdfWriter.getInstance(document, out);
            document.open();

            // ----- LOGO LOADING -----
            try {
                log.info("Loading logo from resources: /houseofadalogo.jpg");

                Image logo = Image.getInstance(getClass().getResource("/houseofadalogo.jpg"));
                logo.scaleAbsolute(120, 40);
                logo.setAlignment(Element.ALIGN_LEFT);

                log.info("✅ Logo loaded successfully");
                document.add(logo);
            } catch (Exception e) {
                log.error("❌ Logo missing or failed to load: {}", e.getMessage());
            }

            // ----- COMPANY DETAILS -----
            // ----- COMPANY DETAILS -----
            log.info("Adding company details");

            Font companyFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18);
            Paragraph companyName = new Paragraph("HOUSE OF ADA", companyFont);
            companyName.setAlignment(Element.ALIGN_LEFT);

            Paragraph companyAddress = new Paragraph(
                    "4 marla Colont, Fatehabad,Haryana 125050\n" +
                            "support@houseofada.com  |  +91-9876543210"
            );
            companyAddress.setAlignment(Element.ALIGN_LEFT);
            companyAddress.setSpacingAfter(10);

            document.add(companyName);
            document.add(companyAddress);

// ---------- TITLE ----------
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 22);
            Paragraph title = new Paragraph("INVOICE", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(20);
            document.add(title);

// ------- ORDER INFO -------
            PdfPTable infoTable = new PdfPTable(2);
            infoTable.setWidthPercentage(100);
            infoTable.setSpacingAfter(15);

            infoTable.addCell(getCell("Order Code:", PdfPCell.ALIGN_LEFT, true));
            infoTable.addCell(getCell(order.getOrderCode(), PdfPCell.ALIGN_RIGHT, false));

            infoTable.addCell(getCell("Order ID:", PdfPCell.ALIGN_LEFT, true));
            infoTable.addCell(getCell(String.valueOf(order.getId()), PdfPCell.ALIGN_RIGHT, false));

            infoTable.addCell(getCell("Order Date:", PdfPCell.ALIGN_LEFT, true));
            infoTable.addCell(getCell(order.getCreatedAt().toLocalDate().toString(), PdfPCell.ALIGN_RIGHT, false));

            document.add(infoTable);

// ------- CUSTOMER DETAILS -------
            Font smallBold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12);
            Paragraph custTitle = new Paragraph("Bill To", smallBold);
            custTitle.setSpacingBefore(10);
            custTitle.setSpacingAfter(5);
            document.add(custTitle);

            Paragraph custDetails = new Paragraph(
                    order.getUser().getName() + "\n" +
                            order.getUser().getEmail()
            );
            custDetails.setSpacingAfter(20);
            document.add(custDetails);

            // ------- DELIVERY ADDRESS -------
            Paragraph addressTitle = new Paragraph("Delivery Address", smallBold);
            addressTitle.setSpacingBefore(10);
            addressTitle.setSpacingAfter(5);
            document.add(addressTitle);

            Paragraph addressDetails = new Paragraph(
                    order.getShippingAddress().getCustomerName()+ "\n" +
                            order.getShippingAddress().getPhone() + "\n" +
                            order.getShippingAddress().getAddressLine() + ", " +
                            order.getShippingAddress().getCity() + "\n" +
                            order.getShippingAddress().getPincode()
            );
            addressDetails.setSpacingAfter(20);
            document.add(addressDetails);


// -------- PRODUCT TABLE (CLEAN) ---------
            log.info("Adding product table with {} items", order.getItems().size());

            PdfPTable table = new PdfPTable(new float[]{4, 1, 2, 2});
            table.setWidthPercentage(100);
            table.setSpacingBefore(10);

            table.addCell(getHeaderCell("Product"));
            table.addCell(getHeaderCell("Qty"));
            table.addCell(getHeaderCell("Price"));
            table.addCell(getHeaderCell("Total"));

            double subTotal = 0;

            for (OrderItem item : order.getItems()) {

                table.addCell(item.getProduct().getName());
                table.addCell(String.valueOf(item.getQuantity()));
                table.addCell("₹" + item.getPrice());
                table.addCell("₹" + (item.getPrice() * item.getQuantity()));

                subTotal += (item.getPrice() * item.getQuantity());
            }

            document.add(table);

// -------- TOTAL SECTION (NO GST) --------
            PdfPTable totalTable = new PdfPTable(2);
            totalTable.setWidthPercentage(40);
            totalTable.setHorizontalAlignment(Element.ALIGN_RIGHT);

            totalTable.addCell(getCell("Total Amount", PdfPCell.ALIGN_LEFT, true));
            totalTable.addCell(getCell("₹" + subTotal, PdfPCell.ALIGN_RIGHT, false));

            document.add(totalTable);

// use your existing QR code

// -------- FOOTER --------
            Paragraph footer = new Paragraph(
                    "\nThank you for shopping with House of Ada!",
                    FontFactory.getFont(FontFactory.HELVETICA, 10)
            );
            footer.setAlignment(Element.ALIGN_CENTER);
            footer.setSpacingBefore(30);

            document.add(footer);


            document.close();

            log.info("✅ Invoice generated successfully for Order ID: {}", order.getId());

        } catch (Exception e) {
            log.error("❌ Invoice generation FAILED: {}", e.getMessage(), e);
            throw e;
        }

        return new ByteArrayInputStream(out.toByteArray());
    }

    private PdfPCell getCell(String text, int alignment, boolean bold) {
        Font font = bold ? FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12)
                : FontFactory.getFont(FontFactory.HELVETICA, 12);
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setHorizontalAlignment(alignment);
        return cell;
    }

    private PdfPCell getHeaderCell(String text) {
        Font font = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12);
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(BaseColor.LIGHT_GRAY);
        cell.setHorizontalAlignment(PdfPCell.ALIGN_CENTER);
        return cell;
    }
}
