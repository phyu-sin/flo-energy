package com.flo.energy.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.security")
public class ApplicationSecurityProperties {

    @NotBlank
    private String username;

    @NotBlank
    private String password;

    @NotBlank
    private String jwtSecret;

    private long jwtValidityMs = 3600000L;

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

    public String getJwtSecret() {
        return jwtSecret;
    }

    public void setJwtSecret(String jwtSecret) {
        this.jwtSecret = jwtSecret;
    }

    public long getJwtValidityMs() {
        return jwtValidityMs;
    }

    public void setJwtValidityMs(long jwtValidityMs) {
        this.jwtValidityMs = jwtValidityMs;
    }
}
