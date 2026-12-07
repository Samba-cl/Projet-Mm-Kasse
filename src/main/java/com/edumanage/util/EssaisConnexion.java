package com.edumanage.util;

import java.time.Duration;
import java.util.function.LongSupplier;

/**
 * Compteur des essais de connexion (nbEssais).
 *
 * Après {@link #MAX_ESSAIS} échecs consécutifs, la connexion est bloquée pendant
 * {@link #DUREE_BLOCAGE}. Le compteur repart de zéro après une connexion réussie
 * ou à la fin du blocage.
 *
 * Il est gardé en mémoire, pour toute l'application : quitter puis rouvrir l'écran
 * de connexion ne le remet pas à zéro.
 */
public final class EssaisConnexion {

    public static final int MAX_ESSAIS = 3;
    public static final Duration DUREE_BLOCAGE = Duration.ofMinutes(5);

    private static final EssaisConnexion INSTANCE = new EssaisConnexion(System::nanoTime);

    /** Horloge en nanosecondes, insensible à un changement de l'heure du poste. */
    private final LongSupplier horloge;
    private int nbEssais;
    private long debutBlocage;

    EssaisConnexion(LongSupplier horloge) {
        this.horloge = horloge;
    }

    public static EssaisConnexion instance() {
        return INSTANCE;
    }

    /** Enregistre un échec et renvoie le nombre d'essais restants (0 = connexion bloquée). */
    public synchronized int echec() {
        if (estBloque()) {
            return 0;
        }
        nbEssais++;
        if (nbEssais >= MAX_ESSAIS) {
            debutBlocage = horloge.getAsLong();
        }
        return MAX_ESSAIS - nbEssais;
    }

    /** Connexion réussie : le compteur repart de zéro. */
    public synchronized void reussite() {
        nbEssais = 0;
    }

    public synchronized boolean estBloque() {
        return secondesRestantes() > 0;
    }

    /** Secondes avant la fin du blocage (0 si la connexion est possible). */
    public synchronized long secondesRestantes() {
        if (nbEssais < MAX_ESSAIS) {
            return 0;
        }
        long restant = DUREE_BLOCAGE.toNanos() - (horloge.getAsLong() - debutBlocage);
        if (restant <= 0) {
            nbEssais = 0;
            return 0;
        }
        return Math.ceilDiv(restant, 1_000_000_000L);
    }
}
