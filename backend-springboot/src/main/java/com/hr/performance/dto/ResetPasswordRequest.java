package com.hr.performance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 管理员重置用户密码的请求体(无需旧密码)。
 * 与 ChangePasswordRequest(用户自修改)区分语义。
 */
@Data
public class ResetPasswordRequest {
    @NotBlank
    @Size(min = 6, message = "新密码至少 6 位")
    private String newPassword;
}
