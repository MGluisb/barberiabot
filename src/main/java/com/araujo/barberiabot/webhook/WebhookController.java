package com.araujo.barberiabot.webhook;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.araujo.barberiabot.bot.BotService;
import com.araujo.barberiabot.config.WhatsAppProperties;

@RestController
@RequestMapping("/webhook")
public class WebhookController {

    private static final Logger log = LoggerFactory.getLogger(WebhookController.class);

    private final WhatsAppProperties props;
    private final BotService bot;

    public WebhookController(WhatsAppProperties props, BotService bot) {
        this.props = props;
        this.bot = bot;
    }

    /** Verificación: Meta llama a este GET al configurar el webhook. */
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

    /** Recepción: lee cada mensaje del JSON y se lo pasa al bot. */
    @PostMapping
    public ResponseEntity<Void> recibir(@RequestBody WebhookPayload payload) {
        try {
            for (WebhookPayload.Entry entry : noNulo(payload.entry())) {
                for (WebhookPayload.Change change : noNulo(entry.changes())) {
                    WebhookPayload.Value value = change.value();
                    if (value == null) {
                        continue;
                    }
                    String nombre = value.nombreContacto();
                    for (WebhookPayload.Message msg : noNulo(value.messages())) {
                        String texto = msg.text() != null ? msg.text().body() : null;
                        log.info("Mensaje de {} ({}): {}", nombre, msg.from(), texto);
                        bot.procesarMensaje(msg.from(), nombre, texto);
                    }
                }
            }
        } catch (Exception e) {
            log.error("Error procesando el evento de WhatsApp", e);
        }
        // Siempre respondemos 200 para que Meta no reintente el envío
        return ResponseEntity.ok().build();
    }

    private static <T> List<T> noNulo(List<T> lista) {
        return lista == null ? List.of() : lista;
    }
}