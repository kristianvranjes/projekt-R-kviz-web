package hr.kvizarena.backend.service;

import java.util.UUID;

/** Objavljuje se kad pokušaj završi (zadnji odgovor ili isteklo vrijeme). */
public record AttemptCompletedEvent(UUID attemptId) {
}
