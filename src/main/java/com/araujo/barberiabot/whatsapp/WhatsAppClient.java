package com.araujo.barberiabot.whatsapp;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import com.araujo.barberiabot.config.WhatsAppProperties;

@Component
public class WhatsAppClient {

    private static final Logger log = LoggerFactory.getLogger(WhatsAppClient.class);

    private final WhatsAppProperties props;
    private final RestClient restClient = RestClient.builder()
            .baseUrl("https://graph.facebook.com")
            .build();

    public WhatsAppClient(WhatsAppProperties props) {
        this.props = props;
    }

    public void enviarTexto(String para, String texto) {
        String destino = normalizarNumero(para);
        log.info("BOT -> respuesta para {}:\n{}\n", destino, texto);

        Map<String, Object> body = Map.of(
                "messaging_product", "whatsapp",
                "to", destino,
                "type", "text",
                "text", Map.of("body", texto));
        try {
            restClient.post()
                    .uri("/{version}/{phoneId}/messages", props.apiVersion(), props.phoneNumberId())
                    .header("Authorization", "Bearer " + props.accessToken())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();
            log.info("Mensaje enviado a WhatsApp correctamente");
        } catch (RestClientResponseException e) {
            log.warn("WhatsApp rechazó el envío ({}): {}", e.getStatusCode(), e.getResponseBodyAsString());
        } catch (Exception e) {
            log.warn("No se pudo enviar el mensaje: {}", e.getMessage());
        }
    }

    /**
     * Los números de México llegan como 521XXXXXXXXXX, pero la API espera
     * 52XXXXXXXXXX.
     */
    static String normalizarNumero(String numero) {
        if (numero != null && numero.startsWith("521") && numero.length() == 13) {
            return "52" + numero.substring(3);
        }
        return numero;
    }
}