package com.araujo.barberiabot.bot;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.stereotype.Service;

import com.araujo.barberiabot.whatsapp.WhatsAppClient;

/**
 * Lógica de la conversación: menú principal y flujo para agendar citas.
 * Las citas se guardan en memoria (se pierden al reiniciar la app).
 */
@Service
public class BotService {

    private enum Paso {
        MENU, SERVICIO, DIA, HORA, CONFIRMAR
    }

    private static final class Conversacion {
        Paso paso = Paso.MENU;
        String servicio;
        LocalDate dia;
        String hora;
        List<LocalDate> diasOfrecidos = List.of();
        List<String> horasOfrecidas = List.of();
    }

    public record Cita(String telefono, String nombre, String servicio, LocalDate dia, String hora) {
    }

    private static final Locale ES = Locale.of("es", "MX");

    private static final List<String> SERVICIOS = List.of(
            "Corte de cabello - $150",
            "Arreglo de barba - $100",
            "Corte + barba - $220");

    private static final List<String> HORARIOS = List.of(
            "10:00", "11:00", "12:00", "16:00", "17:00", "18:00");

    private static final List<String> PALABRAS_MENU = List.of("hola", "menu", "menú", "inicio", "0");

    private static final String OPCIONES = """
            Escribe el número de una opción:
            1. Agendar cita
            2. Precios
            3. Horario y ubicación
            4. Mis citas
            5. Cancelar mi cita""";

    private final Map<String, Conversacion> conversaciones = new ConcurrentHashMap<>();
    private final List<Cita> citas = new CopyOnWriteArrayList<>();
    private final WhatsAppClient whatsApp;

    public BotService(WhatsAppClient whatsApp) {
        this.whatsApp = whatsApp;
    }

    /** Canal Meta (WhatsApp Cloud API): calcula la respuesta y la envía por la API de Meta. */
    public void procesarMensaje(String telefono, String nombre, String texto) {
        whatsApp.enviarTexto(telefono, responder(telefono, nombre, texto));
    }

    /**
     * Lógica del bot independiente del proveedor: recibe el mensaje del cliente
     * y devuelve el texto de respuesta. La usan tanto Meta como Twilio.
     */
    public String responder(String telefono, String nombre, String texto) {
        String entrada = texto == null ? "" : texto.trim().toLowerCase(ES);
        boolean esNuevo = !conversaciones.containsKey(telefono);
        Conversacion conv = conversaciones.computeIfAbsent(telefono, t -> new Conversacion());

        if (esNuevo || PALABRAS_MENU.contains(entrada)) {
            conv.paso = Paso.MENU;
            return menuPrincipal(nombre);
        }

        return switch (conv.paso) {
            case MENU -> opcionMenu(conv, telefono, entrada);
            case SERVICIO -> elegirServicio(conv, entrada);
            case DIA -> elegirDia(conv, entrada);
            case HORA -> elegirHora(conv, entrada);
            case CONFIRMAR -> confirmar(conv, telefono, nombre, entrada);
        };
    }

    // ---------- Menú ----------

    private String menuPrincipal(String nombre) {
        String saludo = (nombre == null || nombre.isBlank()) ? "¡Hola!" : "¡Hola, " + nombre + "!";
        return saludo + " 👋 Bienvenido a *Barbería Araujo* 💈\n\n" + OPCIONES;
    }

    private String opcionMenu(Conversacion conv, String telefono, String entrada) {
        return switch (entrada) {
            case "1" -> {
                conv.paso = Paso.SERVICIO;
                yield "✂️ ¿Qué servicio quieres?\n" + numerar(SERVICIOS);
            }
            case "2" -> "💈 *Precios*\n" + numerar(SERVICIOS) + "\n\nEscribe *menu* para volver.";
            case "3" ->
                "🕒 *Horario:* lunes a sábado de 10:00 a 19:00\n📍 *Barbería Araujo*\n\nEscribe *menu* para volver.";
            case "4" -> misCitas(telefono);
            case "5" -> cancelarCitas(telefono);
            default -> "No entendí tu respuesta 🤔\n\n" + OPCIONES;
        };
    }

    // ---------- Flujo para agendar ----------

    private String elegirServicio(Conversacion conv, String entrada) {
        Integer n = numero(entrada, SERVICIOS.size());
        if (n == null) {
            return "Escribe un número del 1 al " + SERVICIOS.size() + ":\n" + numerar(SERVICIOS);
        }
        conv.servicio = SERVICIOS.get(n - 1);
        conv.diasOfrecidos = proximosDias(5);
        conv.paso = Paso.DIA;
        List<String> dias = conv.diasOfrecidos.stream().map(this::formatoDia).toList();
        return "Elegiste: *" + conv.servicio + "*\n\n📅 ¿Qué día te acomoda?\n" + numerar(dias);
    }

    private String elegirDia(Conversacion conv, String entrada) {
        Integer n = numero(entrada, conv.diasOfrecidos.size());
        if (n == null) {
            return "Escribe un número del 1 al " + conv.diasOfrecidos.size() + ".";
        }
        LocalDate dia = conv.diasOfrecidos.get(n - 1);
        List<String> libres = HORARIOS.stream()
                .filter(h -> citas.stream().noneMatch(c -> c.dia().equals(dia) && c.hora().equals(h)))
                .toList();
        if (libres.isEmpty()) {
            return "😕 Ese día ya no hay horarios disponibles. Elige otro día.";
        }
        conv.dia = dia;
        conv.horasOfrecidas = libres;
        conv.paso = Paso.HORA;
        return "🕒 Horarios disponibles para el " + formatoDia(dia) + ":\n" + numerar(libres);
    }

    private String elegirHora(Conversacion conv, String entrada) {
        Integer n = numero(entrada, conv.horasOfrecidas.size());
        if (n == null) {
            return "Escribe un número del 1 al " + conv.horasOfrecidas.size() + ".";
        }
        conv.hora = conv.horasOfrecidas.get(n - 1);
        conv.paso = Paso.CONFIRMAR;
        return "Confirma tu cita:\n"
                + "✂️ " + conv.servicio + "\n"
                + "📅 " + formatoDia(conv.dia) + "\n"
                + "🕒 " + conv.hora + "\n\n"
                + "Responde *si* para confirmar o *no* para cancelar.";
    }

    private String confirmar(Conversacion conv, String telefono, String nombre, String entrada) {
        if (entrada.equals("si") || entrada.equals("sí")) {
            citas.add(new Cita(telefono, nombre, conv.servicio, conv.dia, conv.hora));
            conv.paso = Paso.MENU;
            return "✅ ¡Listo! Tu cita quedó agendada para el " + formatoDia(conv.dia)
                    + " a las " + conv.hora + ".\n\nTe esperamos en *Barbería Araujo* 💈\n"
                    + "Escribe *menu* para ver más opciones.";
        }
        if (entrada.equals("no")) {
            conv.paso = Paso.MENU;
            return "Cita no agendada. Escribe *menu* cuando quieras intentarlo de nuevo.";
        }
        return "Responde *si* para confirmar o *no* para cancelar.";
    }

    // ---------- Consultar y cancelar ----------

    private String misCitas(String telefono) {
        List<Cita> mias = citasDe(telefono);
        if (mias.isEmpty()) {
            return "No tienes citas agendadas. Escribe *1* para agendar una.";
        }
        StringBuilder sb = new StringBuilder("📋 *Tus citas:*\n");
        for (Cita c : mias) {
            sb.append("• ").append(formatoDia(c.dia())).append(" a las ").append(c.hora())
                    .append(" - ").append(c.servicio()).append("\n");
        }
        return sb.toString().trim();
    }

    private String cancelarCitas(String telefono) {
        List<Cita> mias = citasDe(telefono);
        if (mias.isEmpty()) {
            return "No tienes citas para cancelar.";
        }
        citas.removeAll(mias);
        return "🗑️ Se cancelaron " + mias.size() + " cita(s). Escribe *1* si quieres agendar otra.";
    }

    private List<Cita> citasDe(String telefono) {
        LocalDate hoy = LocalDate.now();
        return citas.stream()
                .filter(c -> c.telefono().equals(telefono) && !c.dia().isBefore(hoy))
                .sorted(Comparator.comparing(Cita::dia).thenComparing(Cita::hora))
                .toList();
    }

    // ---------- Utilidades ----------

    private List<LocalDate> proximosDias(int cantidad) {
        List<LocalDate> dias = new ArrayList<>();
        LocalDate d = LocalDate.now().plusDays(1);
        while (dias.size() < cantidad) {
            if (d.getDayOfWeek() != DayOfWeek.SUNDAY) {
                dias.add(d);
            }
            d = d.plusDays(1);
        }
        return dias;
    }

    private String formatoDia(LocalDate dia) {
        return dia.getDayOfWeek().getDisplayName(TextStyle.FULL, ES)
                + " " + dia.getDayOfMonth() + "/" + dia.getMonthValue();
    }

    private static String numerar(List<String> opciones) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < opciones.size(); i++) {
            sb.append(i + 1).append(". ").append(opciones.get(i)).append("\n");
        }
        return sb.toString().trim();
    }

    private static Integer numero(String entrada, int max) {
        try {
            int n = Integer.parseInt(entrada);
            return (n >= 1 && n <= max) ? n : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}