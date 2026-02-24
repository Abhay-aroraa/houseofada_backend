package com.example.houseofada.service;

import com.example.houseofada.model.Order;
import com.example.houseofada.model.OrderItem;
import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.text.DecimalFormat;
import java.util.Optional;

@Service
@Slf4j
public class InvoiceService {

    @Transactional(readOnly = true)
    public ByteArrayInputStream generateInvoice(Optional<Order> orderOpt) throws Exception {

        log.info("🔥 GENERATING CLEAN INVOICE 🔥");

        if (orderOpt.isEmpty()) {
            throw new Exception("Order not found");
        }

        Order order = orderOpt.get();

        Document document = new Document(PageSize.A4, 40, 40, 50, 40);
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        PdfWriter.getInstance(document, out);
        document.open();

        DecimalFormat df = new DecimalFormat("#.00");

        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 22);
        Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12);
        Font normalFont = FontFactory.getFont(FontFactory.HELVETICA, 11);
        Font smallFont = FontFactory.getFont(FontFactory.HELVETICA, 10);
        Font companyFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);

        /*
        ========================
        HEADER
        ========================
         */

        PdfPTable headerTable = new PdfPTable(2);
        headerTable.setWidthPercentage(100);
        headerTable.setWidths(new float[]{60, 40});

        PdfPCell left = new PdfPCell();
        left.setBorder(Rectangle.NO_BORDER);

        left.addElement(new Paragraph("HOUSE OF ADA", companyFont));
        left.addElement(new Paragraph("Fatehabad, Haryana 125050", smallFont));
        left.addElement(new Paragraph("support@houseofada.com", smallFont));

        PdfPCell right = new PdfPCell();
        right.setBorder(Rectangle.NO_BORDER);
        right.setHorizontalAlignment(Element.ALIGN_RIGHT);

        Paragraph title = new Paragraph("INVOICE", titleFont);
        title.setAlignment(Element.ALIGN_RIGHT);

        right.addElement(title);
        right.addElement(new Paragraph("Order Code: " + order.getOrderCode(), smallFont));
        right.addElement(new Paragraph("Order ID: " + order.getId(), smallFont));
        right.addElement(new Paragraph("Date: " + order.getCreatedAt().toLocalDate(), smallFont));

        headerTable.addCell(left);
        headerTable.addCell(right);
        headerTable.setSpacingAfter(25);

        document.add(headerTable);

        /*
        ========================
        CUSTOMER DETAILS
        ========================
         */

        PdfPTable addressTable = new PdfPTable(2);
        addressTable.setWidthPercentage(100);
        addressTable.setWidths(new float[]{50, 50});
        addressTable.setSpacingAfter(25);

        PdfPCell billCell = new PdfPCell();
        billCell.setPadding(10);

        billCell.addElement(new Paragraph("Bill To", headerFont));
        billCell.addElement(new Paragraph(order.getUser().getName(), normalFont));
        billCell.addElement(new Paragraph(order.getUser().getEmail(), normalFont));

        PdfPCell shipCell = new PdfPCell();
        shipCell.setPadding(10);

        shipCell.addElement(new Paragraph("Delivery Address", headerFont));
        shipCell.addElement(new Paragraph(order.getShippingAddress().getCustomerName(), normalFont));
        shipCell.addElement(new Paragraph(order.getShippingAddress().getPhone(), normalFont));
        shipCell.addElement(new Paragraph(
                order.getShippingAddress().getAddressLine() + ", " +
                        order.getShippingAddress().getCity(),
                normalFont));
        shipCell.addElement(new Paragraph(
                order.getShippingAddress().getPincode(),
                normalFont));

        addressTable.addCell(billCell);
        addressTable.addCell(shipCell);

        document.add(addressTable);

        /*
        ========================
        PRODUCT TABLE
        ========================
         */

        PdfPTable table = new PdfPTable(4);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{50, 15, 15, 20});

        table.addCell(getHeaderCell("Product"));
        table.addCell(getHeaderCell("Qty"));
        table.addCell(getHeaderCell("Price"));
        table.addCell(getHeaderCell("Total"));

        double total = 0;

        for (OrderItem item : order.getItems()) {

            double rowTotal = item.getPrice() * item.getQuantity();
            total += rowTotal;

            table.addCell(getNormalCell(item.getProduct().getName()));
            table.addCell(getNormalCell(String.valueOf(item.getQuantity())));
            table.addCell(getNormalCell("₹" + df.format(item.getPrice())));
            table.addCell(getNormalCell("₹" + df.format(rowTotal)));
        }

        table.setSpacingAfter(20);
        document.add(table);

        /*
        ========================
        TOTAL SECTION
        ========================
         */

        PdfPTable totalTable = new PdfPTable(2);
        totalTable.setWidthPercentage(30);
        totalTable.setHorizontalAlignment(Element.ALIGN_RIGHT);

        PdfPCell label = new PdfPCell(new Phrase("TOTAL", headerFont));
        PdfPCell value = new PdfPCell(new Phrase("₹" + df.format(total), headerFont));

        label.setBorder(Rectangle.NO_BORDER);
        value.setBorder(Rectangle.NO_BORDER);
        value.setHorizontalAlignment(Element.ALIGN_RIGHT);

        totalTable.addCell(label);
        totalTable.addCell(value);

        document.add(totalTable);

        /*
        ========================
        FOOTER
        ========================
         */

        Paragraph footer = new Paragraph(
                "\nThank you for shopping with House Of Ada!",
                smallFont);

        footer.setAlignment(Element.ALIGN_CENTER);
        footer.setSpacingBefore(40);

        document.add(footer);

        document.close();

        return new ByteArrayInputStream(out.toByteArray());
    }

    /*
    ========================
    HEADER CELL
    ========================
     */
    private PdfPCell getHeaderCell(String text) {

        Font font = FontFactory.getFont(
                FontFactory.HELVETICA_BOLD, 12);

        PdfPCell cell = new PdfPCell(new Phrase(text, font));

        cell.setPadding(8);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setBackgroundColor(BaseColor.LIGHT_GRAY);

        return cell;
    }

    /*
    ========================
    NORMAL CELL
    ========================
     */
    private PdfPCell getNormalCell(String text) {

        Font font = FontFactory.getFont(
                FontFactory.HELVETICA, 11);

        PdfPCell cell = new PdfPCell(new Phrase(text, font));

        cell.setPadding(8);

        return cell;
    }
}