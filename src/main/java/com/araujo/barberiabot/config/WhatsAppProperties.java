package com.araujo.barberiabot.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Lee las propiedades que empiezan con "whatsapp." desde
 * application.properties y secrets.properties.
 */
@ConfigurationProperties(prefix = "whatsapp")
public record WhatsAppProperties(
        String apiVersion,
        String accessToken,
        String phoneNumberId,
        String verifyToken) {
}