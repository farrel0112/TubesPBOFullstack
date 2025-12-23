package org.tubespbo.domain;

/**
 * Abstraksi untuk pengguna sistem.
 */
public abstract class User {
    private String username;
    private String password;

    protected User(String username, String password) {
        this.username = username;
        this.password = password;
    }

    public void login() {
        // Placeholder: validasi kredensial akan dihubungkan dengan database.
    }

    public void logout() {
        // Placeholder: logika logout atau revoke session.
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
