package hr.kvizarena.backend.service;

/** ELO izračun za dvoboj dvaju igrača. */
public final class EloCalculator {

    public static final int K = 32;

    private EloCalculator() {
    }

    /** Očekivani rezultat igrača A protiv B (0 do 1). */
    public static double expected(int ratingA, int ratingB) {
        return 1.0 / (1.0 + Math.pow(10, (ratingB - ratingA) / 400.0));
    }

    /**
     * Promjena rejtinga igrača A. scoreA je 1 za pobjedu, 0.5 za neriješeno, 0 za poraz.
     * Igrač B dobiva suprotnu promjenu, pa je zbroj uvijek 0.
     */
    public static int change(int ratingA, int ratingB, double scoreA) {
        return (int) Math.round(K * (scoreA - expected(ratingA, ratingB)));
    }
}
