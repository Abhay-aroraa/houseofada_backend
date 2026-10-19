package com.example.houseofada.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class LoginResponse {
    private AuthUserResponse user;
    private String message;
}