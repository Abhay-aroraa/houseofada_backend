package com.example.houseofada.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ShippingAddressDTO {

    private String customerName;
    private String phone;
    private String addressLine;
    private String city;
    private String pincode;

}
