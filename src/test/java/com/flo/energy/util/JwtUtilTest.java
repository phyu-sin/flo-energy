package com.flo.energy.util;

import com.flo.energy.config.ApplicationSecurityProperties;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JwtUtilTest {

    @Test
    void shouldGenerateAndValidateToken() {
        ApplicationSecurityProperties properties = new ApplicationSecurityProperties();
        properties.setUsername("floadmin");
        properties.setPassword("secret");
        properties.setJwtSecret("0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef");
        properties.setJwtValidityMs(60000L);

        JwtUtil jwtUtil = new JwtUtil(properties);
        String token = jwtUtil.generateToken("alice");

        assertThat(token).isNotBlank();
        assertThat(jwtUtil.validateToken(token)).isTrue();
        assertThat(jwtUtil.extractUsername(token)).isEqualTo("alice");
    }
}
