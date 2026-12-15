
package com.example.houseofada.service;

import com.example.houseofada.dto.BulkProductResponse;
import com.example.houseofada.dto.ProductUploadRow;
import com.example.houseofada.model.Product;
import com.example.houseofada.model.ProductImage;
import com.example.houseofada.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class BulkProductService {

    private final ProductFileParser fileParser;
    private final ProductRepository productRepository;

    public BulkProductResponse uploadProducts(MultipartFile file)
            throws IOException {

        List<ProductUploadRow> rows = fileParser.parseFile(file);

        List<BulkProductResponse.RowError> errors =
                new ArrayList<>();

        Set<String> uploadedNames = new HashSet<>();

        int successful = 0;

        for (int i = 0; i < rows.size(); i++) {

            ProductUploadRow row = rows.get(i);

            int rowNumber = i + 2;

            String error = validateProduct(row);

            if (error != null) {
                errors.add(createError(rowNumber, row, error));
                continue;
            }

            String normalizedName = row.getName()
                    .trim()
                    .toLowerCase(Locale.ROOT);

            if (!uploadedNames.add(normalizedName)) {
                errors.add(createError(
                        rowNumber,
                        row,
                        "Duplicate product name in uploaded file"
                ));
                continue;
            }

            if (productRepository.existsByNameIgnoreCase(
                    row.getName().trim())) {

                errors.add(createError(
                        rowNumber,
                        row,
                        "Product already exists"
                ));
                continue;
            }

            try {

                Product product = Product.builder()
                        .name(row.getName().trim())
                        .description(row.getDescription().trim())
                        .price(row.getPrice())
                        .stock(row.getStock())
                        .category(row.getCategory().trim())
                        .imageUrl(row.getImageUrl().trim())
                        .build();

                List<ProductImage> gallery = row.getGalleryImages()
                        .stream()
                        .map(url -> ProductImage.builder()
                                .imageUrl(url)
                                .product(product)
                                .build())
                        .toList();

                product.setImages(gallery);

                productRepository.save(product);

                successful++;

            } catch (Exception e) {

                errors.add(createError(
                        rowNumber,
                        row,
                        "Unable to save product: " + e.getMessage()
                ));
            }
        }

        return BulkProductResponse.builder()
                .totalRows(rows.size())
                .successful(successful)
                .failed(errors.size())
                .errors(errors)
                .build();
    }

    private String validateProduct(ProductUploadRow row) {

        if (row.getName() == null || row.getName().isBlank()) {
            return "Product name is required";
        }

        if (row.getDescription() == null ||
                row.getDescription().isBlank()) {
            return "Description is required";
        }

        if (row.getPrice() == null || row.getPrice() <= 0) {
            return "Price must be a valid positive number";
        }

        if (row.getStock() == null || row.getStock() < 0) {
            return "Stock must be a valid non-negative number";
        }

        if (row.getCategory() == null ||
                row.getCategory().isBlank()) {
            return "Category is required";
        }

        if (!isValidUrl(row.getImageUrl())) {
            return "Valid main image URL is required";
        }

        if (row.getGalleryImages() != null) {
            for (String url : row.getGalleryImages()) {
                if (!isValidUrl(url)) {
                    return "Invalid gallery image URL";
                }
            }
        }

        return null;
    }

    private boolean isValidUrl(String value) {

        if (value == null || value.isBlank()) {
            return false;
        }

        try {
            URI uri = URI.create(value.trim());

            return ("https".equalsIgnoreCase(uri.getScheme()) ||
                    "http".equalsIgnoreCase(uri.getScheme()))
                    && uri.getHost() != null;

        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private BulkProductResponse.RowError createError(
            int rowNumber,
            ProductUploadRow row,
            String reason) {

        return BulkProductResponse.RowError.builder()
                .rowNumber(rowNumber)
                .productName(row.getName())
                .reason(reason)
                .build();
    }
}
