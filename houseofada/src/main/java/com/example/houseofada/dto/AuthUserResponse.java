package com.example.houseofada.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class AuthUserResponse {

    private Long id;
    private String name;
    private String email;
    private String role;
}
