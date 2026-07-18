package com.hr.performance.dto;

import lombok.Data;

/**
 * 管理员创建/更新用户的请求体。
 * 与 RegisterRequest 区分:此处由 ADMIN/HR 主动创建,无注册语义。
 */
@Data
public class UserRequest {
    private String email;
    private String name;
    private String role;
    private String password;   // 仅创建时必填
    private String avatar;
}
