package hr.kvizarena.backend.service;

import java.util.UUID;

/** Dvoboj je završen ili mu je istekao rok; turnir na to pomiče pobjednika dalje. */
public record DuelDecidedEvent(UUID duelId) {
}
