package org.tubespbo.dto;

public class LoginResponse {
    public String role;
    public String id;
    public String name;

    public LoginResponse(String role, String id, String name) {
        this.role = role;
        this.id = id;
        this.name = name;
    }
}
