package hr.kvizarena.backend.entity;

public enum DuelStatus {
    /** turnirska utakmica koja još čeka igrače iz prethodne runde */
    WAITING,
    /** izazov poslan, protivnik ga još nije prihvatio */
    OPEN,
    ACCEPTED,
    COMPLETED,
    /** rok je istekao prije nego što su oba igrača odigrala */
    EXPIRED
}
