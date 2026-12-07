package com.araujo.barberiabot.twilio;

import java.nio.charset.StandardCharsets;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.araujo.barberiabot.bot.BotService;

/**
 * Canal Twilio (WhatsApp Sandbox).
 * Twilio manda cada mensaje como formulario (From, Body, ProfileName) y
 * espera la respuesta en formato TwiML (XML). No hace falta llamar a ninguna API
 * para contestar: la respuesta va en el mismo HTTP response.
 */
@RestController
@RequestMapping("/twilio")
public class TwilioWebhookController {

    private static final Logger log = LoggerFactory.getLogger(TwilioWebhookController.class);

    private static final MediaType XML_UTF8 = new MediaType("application", "xml", StandardCharsets.UTF_8);

    private final BotService bot;

    public TwilioWebhookController(BotService bot) {
        this.bot = bot;
    }

    @PostMapping("/webhook")
    public ResponseEntity<String> recibir(
            @RequestParam(name = "From", required = false) String from,
            @RequestParam(name = "Body", required = false) String body,
            @RequestParam(name = "ProfileName", required = false) String nombre) {

        // Twilio manda el número como "whatsapp:+5214771234567"
        String telefono = from == null ? "desconocido" : from.replace("whatsapp:", "").replace("+", "");
        log.info("Twilio - mensaje de {} ({}): {}", nombre, telefono, body);

        String respuesta;
        try {
            respuesta = bot.responder(telefono, nombre, body);
        } catch (Exception e) {
            log.error("Error procesando el mensaje de Twilio", e);
            respuesta = "Ocurrió un error, intenta de nuevo escribiendo *menu*.";
        }
        log.info("BOT (Twilio) -> respuesta para {}:\n{}\n", telefono, respuesta);

        String twiml = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<Response><Message>" + escaparXml(respuesta) + "</Message></Response>";
        return ResponseEntity.ok().contentType(XML_UTF8).body(twiml);
    }

    private static String escaparXml(String texto) {
        return texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
