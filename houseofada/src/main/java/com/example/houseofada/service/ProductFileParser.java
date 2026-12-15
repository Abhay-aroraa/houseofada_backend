
package com.example.houseofada.service;

import com.example.houseofada.dto.ProductUploadRow;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.apache.poi.ss.usermodel.*;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Component
public class ProductFileParser {

    public List<ProductUploadRow> parseFile(MultipartFile file)
            throws IOException {

        String filename = file.getOriginalFilename();

        if (filename == null) {
            throw new IllegalArgumentException("Filename is missing");
        }

        String lowerName = filename.toLowerCase(Locale.ROOT);

        if (lowerName.endsWith(".csv")) {
            return parseCsv(file);
        }

        if (lowerName.endsWith(".xlsx")) {
            return parseExcel(file);
        }

        throw new IllegalArgumentException(
                "Only CSV and XLSX files are supported"
        );
    }

    private List<ProductUploadRow> parseCsv(MultipartFile file)
            throws IOException {

        List<ProductUploadRow> products = new ArrayList<>();

        try (
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(
                                file.getInputStream(),
                                StandardCharsets.UTF_8
                        )
                );
                CSVParser parser = CSVFormat.DEFAULT.builder()
                        .setHeader()
                        .setSkipHeaderRecord(true)
                        .setIgnoreEmptyLines(true)
                        .get()
                        .parse(reader)
        ) {

            validateHeaders(parser.getHeaderMap().keySet());

            for (CSVRecord record : parser) {

                products.add(ProductUploadRow.builder()
                        .name(getValue(record, "name"))
                        .description(getValue(record, "description"))
                        .price(parseDouble(getValue(record, "price")))
                        .stock(parseInteger(getValue(record, "stock")))
                        .category(getValue(record, "category"))
                        .imageUrl(getValue(record, "imageurl"))
                        .galleryImages(parseGallery(
                                getValue(record, "galleryimages")
                        ))
                        .build());
            }
        }

        return products;
    }

    private List<ProductUploadRow> parseExcel(MultipartFile file)
            throws IOException {

        List<ProductUploadRow> products = new ArrayList<>();

        try (Workbook workbook = WorkbookFactory.create(
                file.getInputStream()
        )) {

            Sheet sheet = workbook.getSheetAt(0);

            if (sheet.getPhysicalNumberOfRows() == 0) {
                throw new IllegalArgumentException("Excel file is empty");
            }

            DataFormatter formatter = new DataFormatter();

            Row headerRow = sheet.getRow(0);

            if (headerRow == null) {
                throw new IllegalArgumentException(
                        "Excel header row is missing"
                );
            }

            Map<String, Integer> headers = new HashMap<>();

            for (Cell cell : headerRow) {
                String header = formatter.formatCellValue(cell)
                        .trim()
                        .toLowerCase(Locale.ROOT);

                headers.put(header, cell.getColumnIndex());
            }

            validateHeaders(headers.keySet());

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {

                Row row = sheet.getRow(i);

                if (row == null || isEmptyRow(row, formatter)) {
                    continue;
                }

                products.add(ProductUploadRow.builder()
                        .name(getExcelValue(row, headers, "name", formatter))
                        .description(getExcelValue(
                                row, headers, "description", formatter
                        ))
                        .price(parseDouble(getExcelValue(
                                row, headers, "price", formatter
                        )))
                        .stock(parseInteger(getExcelValue(
                                row, headers, "stock", formatter
                        )))
                        .category(getExcelValue(
                                row, headers, "category", formatter
                        ))
                        .imageUrl(getExcelValue(
                                row, headers, "imageurl", formatter
                        ))
                        .galleryImages(parseGallery(getExcelValue(
                                row, headers, "galleryimages", formatter
                        )))
                        .build());
            }
        }

        return products;
    }

    private void validateHeaders(Set<String> headers) {

        Set<String> required = Set.of(
                "name",
                "description",
                "price",
                "stock",
                "category",
                "imageurl"
        );

        Set<String> normalized = new HashSet<>();

        for (String header : headers) {
            normalized.add(header.trim().toLowerCase(Locale.ROOT));
        }

        if (!normalized.containsAll(required)) {
            throw new IllegalArgumentException(
                    "Missing required columns. Required: " + required
            );
        }

        if (normalized.size() != headers.size()) {
            throw new IllegalArgumentException(
                    "Duplicate column headers are not allowed"
            );
        }
    }

    private String getValue(CSVRecord record, String column) {

        return record.isMapped(column)
                ? record.get(column).trim()
                : "";
    }

    private String getExcelValue(
            Row row,
            Map<String, Integer> headers,
            String column,
            DataFormatter formatter
    ) {

        Integer index = headers.get(column);

        if (index == null) {
            return "";
        }

        Cell cell = row.getCell(
                index,
                Row.MissingCellPolicy.RETURN_BLANK_AS_NULL
        );

        return cell == null
                ? ""
                : formatter.formatCellValue(cell).trim();
    }

    private Double parseDouble(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        try {
            return Double.valueOf(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Integer parseInteger(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        try {
            return Integer.valueOf(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private List<String> parseGallery(String value) {

        if (value == null || value.isBlank()) {
            return List.of();
        }

        return Arrays.stream(value.split(";"))
                .map(String::trim)
                .filter(url -> !url.isBlank())
                .toList();
    }

    private boolean isEmptyRow(Row row, DataFormatter formatter) {

        for (Cell cell : row) {
            if (!formatter.formatCellValue(cell).isBlank()) {
                return false;
            }
        }

        return true;
    }
}
