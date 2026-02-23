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
import java.util.Optional;

@Service
@Slf4j
public class InvoiceService {

    @Transactional(readOnly = true)
    public ByteArrayInputStream generateInvoice(Optional<Order> orderOpt) throws Exception {
        log.info("🔥🔥 NEW INVOICE VERSION DEPLOYED 🔥🔥");

        if(orderOpt.isEmpty()){
            throw new Exception("Order not found");
        }

        Order order = orderOpt.get();

        Document document = new Document(PageSize.A4,40,40,50,40);
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        PdfWriter.getInstance(document,out);
        document.open();

        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD,24);
        Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD,12);
        Font normalFont = FontFactory.getFont(FontFactory.HELVETICA,11);
        Font smallFont = FontFactory.getFont(FontFactory.HELVETICA,10);
        Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD,11);

        /*
        ========================
        HEADER SECTION
        ========================
         */

        PdfPTable headerTable = new PdfPTable(2);
        headerTable.setWidthPercentage(100);

        PdfPCell leftCell = new PdfPCell();
        leftCell.setBorder(Rectangle.NO_BORDER);

        try{
            Image logo = Image.getInstance(getClass().getResource("/houseofadalogo.jpg"));
            logo.scaleAbsolute(120,40);
            leftCell.addElement(logo);
        }catch(Exception e){
            log.info("Logo not found");
        }

        leftCell.addElement(new Paragraph("HOUSE OF ADA",boldFont));
        leftCell.addElement(new Paragraph("Fatehabad, Haryana 125050",smallFont));
        leftCell.addElement(new Paragraph("support@houseofada.com",smallFont));

        PdfPCell rightCell = new PdfPCell();
        rightCell.setBorder(Rectangle.NO_BORDER);
        rightCell.setHorizontalAlignment(Element.ALIGN_RIGHT);

        rightCell.addElement(new Paragraph("INVOICE",titleFont));
        rightCell.addElement(new Paragraph("Order Code : "+order.getOrderCode(),normalFont));
        rightCell.addElement(new Paragraph("Order ID : "+order.getId(),normalFont));
        rightCell.addElement(new Paragraph("Date : "+
                order.getCreatedAt().toLocalDate(),normalFont));

        headerTable.addCell(leftCell);
        headerTable.addCell(rightCell);

        headerTable.setSpacingAfter(20);

        document.add(headerTable);


        /*
        ========================
        CUSTOMER + ADDRESS
        ========================
         */

        PdfPTable addressTable = new PdfPTable(2);
        addressTable.setWidthPercentage(100);
        addressTable.setSpacingAfter(20);

        PdfPCell billCell = new PdfPCell();
        billCell.setBorder(Rectangle.BOX);

        billCell.addElement(new Paragraph("Bill To",headerFont));
        billCell.addElement(new Paragraph(order.getUser().getName(),normalFont));
        billCell.addElement(new Paragraph(order.getUser().getEmail(),normalFont));

        PdfPCell shipCell = new PdfPCell();
        shipCell.setBorder(Rectangle.BOX);

        shipCell.addElement(new Paragraph("Delivery Address",headerFont));
        shipCell.addElement(new Paragraph(
                order.getShippingAddress().getCustomerName(),
                normalFont));

        shipCell.addElement(new Paragraph(
                order.getShippingAddress().getPhone(),
                normalFont));

        shipCell.addElement(new Paragraph(
                order.getShippingAddress().getAddressLine()+", "+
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

        PdfPTable table = new PdfPTable(new float[]{5,2,2,2});
        table.setWidthPercentage(100);

        table.addCell(getHeaderCell("Product"));
        table.addCell(getHeaderCell("Qty"));
        table.addCell(getHeaderCell("Price"));
        table.addCell(getHeaderCell("Total"));

        double total = 0;

        for(OrderItem item : order.getItems()){

            table.addCell(new PdfPCell(new Phrase(
                    item.getProduct().getName(),normalFont)));

            table.addCell(new PdfPCell(new Phrase(
                    String.valueOf(item.getQuantity()),normalFont)));

            table.addCell(new PdfPCell(new Phrase(
                    "₹"+item.getPrice(),normalFont)));

            double rowTotal = item.getPrice()*item.getQuantity();

            table.addCell(new PdfPCell(new Phrase(
                    "₹"+rowTotal,normalFont)));

            total += rowTotal;
        }

        table.setSpacingAfter(20);

        document.add(table);


        /*
        ========================
        TOTAL SECTION
        ========================
         */

        PdfPTable totalTable = new PdfPTable(2);
        totalTable.setWidthPercentage(40);
        totalTable.setHorizontalAlignment(Element.ALIGN_RIGHT);

        PdfPCell label = new PdfPCell(
                new Phrase("TOTAL",headerFont));

        PdfPCell value = new PdfPCell(
                new Phrase("₹"+total,headerFont));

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


    private PdfPCell getHeaderCell(String text){

        Font font = FontFactory.getFont(
                FontFactory.HELVETICA_BOLD,12);

        PdfPCell cell = new PdfPCell(
                new Phrase(text,font));

        cell.setBackgroundColor(BaseColor.LIGHT_GRAY);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);

        return cell;
    }
}