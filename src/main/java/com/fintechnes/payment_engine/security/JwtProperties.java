package com.fintechnes.payment_engine.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import lombok.*;

@Configuration 
@ConfigurationProperties(prefix = "jwt")
@Getter @Setter 
public class JwtProperties {
    private String secret;
    private long expiration;
}
