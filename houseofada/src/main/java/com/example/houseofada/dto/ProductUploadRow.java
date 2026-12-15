package com.example.houseofada.dto;




import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductUploadRow {

    private String name;

    private String description;

    private Double price;

    private Integer stock;

    private String category;

    private String imageUrl;

    private List<String> galleryImages;
}
