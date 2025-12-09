package com.example.authentication.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ApiResponse<T> {
    private boolean success;
    private String message;
    private T data;
    private String error;

    public static <T> ApiResponse<T> success (String message, T data) {
        return new ApiResponse<T> (true, message, data, null);
    }

    public static<T> ApiResponse<T> success(String message) {
        return new ApiResponse<T> (true, message, null, null);
    }

    public static <T> ApiResponse<T> error(String error) {
        return new ApiResponse<T>(false, null, null, error);
    }
}
