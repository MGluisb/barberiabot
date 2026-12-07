package com.araujo.barberiabot.webhook;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.araujo.barberiabot.config.WhatsAppProperties;

@RestController
@RequestMapping("/webhook")
public class WebhookController {

    private static final Logger log = LoggerFactory.getLogger(WebhookController.class);

    private final WhatsAppProperties props;

    public WebhookController(WhatsAppProperties props) {
        this.props = props;
    }

    /**
     * Verificación: Meta llama a este GET una sola vez al configurar el webhook.
     * Si el verify token coincide, respondemos con el "challenge" que nos mandó.
     */
    @GetMapping
    public ResponseEntity<String> verificar(
            @RequestParam(name = "hub.mode", required = false) String mode,
            @RequestParam(name = "hub.verify_token", required = false) String token,
            @RequestParam(name = "hub.challenge", required = false) String challenge) {

        if ("subscribe".equals(mode) && token != null && token.equals(props.verifyToken())) {
            log.info("Webhook verificado correctamente por Meta");
            return ResponseEntity.ok(challenge);
        }

        log.warn("Intento de verificación rechazado (token incorrecto)");
        return ResponseEntity.status(403).build();
    }

    /**
     * Recepción: aquí llegan los mensajes de los clientes y los estados de envío.
     * Por ahora solo los mostramos en la terminal.
     */
    @PostMapping
    public ResponseEntity<Void> recibir(@RequestBody String body) {
        log.info("Evento recibido de WhatsApp: {}", body);
        return ResponseEntity.ok().build();
    }
}