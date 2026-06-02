package com.hr.performance.dto;

import lombok.Data;

@Data
public class LoginResponse {
    private String token;
    private UserDto user;
}
