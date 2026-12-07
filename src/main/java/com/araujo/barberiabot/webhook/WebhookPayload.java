package com.araujo.barberiabot.webhook;

import java.util.List;

/** Estructura del JSON que manda Meta (solo los campos que usamos). */
public record WebhookPayload(List<Entry> entry) {

    public record Entry(List<Change> changes) {
    }

    public record Change(String field, Value value) {
    }

    public record Value(List<Contact> contacts, List<Message> messages) {
        public String nombreContacto() {
            if (contacts == null || contacts.isEmpty() || contacts.get(0).profile() == null) {
                return null;
            }
            return contacts.get(0).profile().name();
        }
    }

    public record Contact(Profile profile) {
    }

    public record Profile(String name) {
    }

    public record Message(String from, String id, String type, Text text) {
    }

    public record Text(String body) {
    }
}