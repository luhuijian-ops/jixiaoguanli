package com.hr.performance.dto;

import lombok.Data;

@Data
public class UserDto {
    private Integer id;
    private String email;
    private String name;
    private String role;
    private String avatar;
    private Boolean isActive;
}
