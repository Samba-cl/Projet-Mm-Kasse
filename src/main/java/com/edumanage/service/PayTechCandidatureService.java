package com.edumanage.service;

import com.edumanage.dao.CandidatureDAO;
import com.edumanage.dao.PaiementCandidatureDAO;
import com.edumanage.dao.PaymentObligationDAO;
import com.edumanage.dao.PaymentTransactionDAO;
import com.edumanage.model.PaymentTransaction;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Paiement d'une candidature par PayTech, sans serveur :
 *
 *  1. {@link #creerLien} : crée l'obligation (paiements / OBLIGATION), demande un lien
 *     à PayTech et enregistre la tentative (paiements / TRANSACTION, reference = token PayTech).
 *  2. Le candidat paie sur la page PayTech.
 *  3. {@link #verifier} : interroge PayTech pour chaque tentative EN ATTENTE ; si elle est payée,
 *     la tentative et l'obligation passent à PAYÉ et un versement PAYTECH est enregistré
 *     (ce qui fait passer la candidature à PAYEE quand le total est atteint).
 */
public class PayTechCandidatureService {

    public record ResultatVerification(int payes, int annules, int enAttente, List<String> problemes) {}

    private final PaymentObligationDAO obligationDAO = new PaymentObligationDAO();
    private final PaymentTransactionDAO transactionDAO = new PaymentTransactionDAO();
    private final PaiementCandidatureDAO paiementDAO = new PaiementCandidatureDAO();

    /**
     * Crée un lien de paiement PayTech pour un montant de la candidature.
     * Refuse s'il existe déjà un paiement PayTech en attente (pour éviter de payer deux fois).
     */
    public PayTechService.DemandePaiement creerLien(CandidatureDAO.Candidature c, double montant)
            throws SQLException, IOException, InterruptedException {

        if (!PayTechService.estConfigure()) {
            throw new IllegalStateException(
                    "PayTech n'est pas configuré : renseignez PAYTECH_API_KEY et PAYTECH_API_SECRET "
                            + "dans le fichier paytech.properties.");
        }

        if (!"VALIDEE".equals(c.statut)) {
            throw new IllegalArgumentException("Seules les candidatures validées peuvent être payées.");
        }

        long montantEntier = Math.round(montant);
        if (montantEntier < PayTechService.MONTANT_MINIMUM) {
            throw new IllegalArgumentException(
                    "PayTech n'accepte pas les paiements inférieurs à " + PayTechService.MONTANT_MINIMUM
                            + " FCFA (montant demandé : " + montantEntier + " FCFA).\n"
                            + "Corrigez le prix de la formation, ou enregistrez ce montant "
                            + "manuellement (espèces, Wave…).");
        }

        double reste = paiementDAO.resteAPayer(c.id);
        if (montantEntier > reste + 0.001) {
            throw new IllegalArgumentException("Le montant dépasse le solde restant (" + reste + " FCFA).");
        }

        if (!transactionDAO.findEnAttenteParApprenant(c.id).isEmpty()) {
            throw new IllegalStateException(
                    "Un paiement PayTech est déjà en attente pour ce candidat. "
                            + "Vérifiez-le ou annulez-le avant d'en créer un nouveau.");
        }

        String reference = "EDU-C" + c.id + "-" + System.currentTimeMillis();
        int obligationId = obligationDAO.save(reference, c.id, BigDecimal.valueOf(montantEntier));

        PayTechService.DemandePaiement demande;
        try {
            demande = PayTechService.demanderPaiement(
                    reference,
                    "Inscription - " + c.formation,
                    montantEntier,
                    "Inscription de " + c.prenom + " " + c.nom + " - " + c.formation,
                    c.id);
        } catch (IOException | RuntimeException e) {
            obligationDAO.updateStatut(obligationId, "ÉCHOUÉ");
            throw e;
        }

        transactionDAO.save(new PaymentTransaction(
                0, obligationId, demande.token(), BigDecimal.valueOf(montantEntier),
                null, "EN ATTENTE", LocalDateTime.now(), null));

        return demande;
    }

    /** Adresse de la page de paiement PayTech correspondant à un token. */
    public static String lienDepuisToken(String token) {
        return "https://paytech.sn/payment/checkout/" + token;
    }

    /**
     * Lien de paiement du reste à payer d'une candidature validée :
     * réutilise le lien PayTech encore en attente s'il existe, sinon en crée un.
     */
    public String lienPaiement(CandidatureDAO.Candidature c)
            throws SQLException, IOException, InterruptedException {

        List<PaymentTransaction> enAttente = transactionDAO.findEnAttenteParApprenant(c.id);
        if (!enAttente.isEmpty()) {
            return lienDepuisToken(enAttente.get(0).reference());
        }

        // Le prix de la formation a pu être corrigé depuis la validation.
        c.montant = new CandidatureDAO().actualiserMontantSiAucunVersement(c.id);

        double reste = paiementDAO.resteAPayer(c.id);
        if (reste <= 0.001) {
            throw new IllegalArgumentException("Cette candidature est déjà intégralement payée.");
        }
        return creerLien(c, reste).lienPaiement();
    }

    /**
     * Vérifie auprès de PayTech les paiements en attente de tous les candidats.
     * Appelée à l'ouverture de l'espace comptable pour le notifier des nouveaux paiements.
     */
    public ResultatVerification verifierTous(Integer utilisateurId)
            throws SQLException, InterruptedException {

        int payes = 0;
        int annules = 0;
        int enAttente = 0;
        List<String> problemes = new ArrayList<>();

        if (!PayTechService.estConfigure()) {
            return new ResultatVerification(0, 0, 0, problemes);
        }

        for (int id : transactionDAO.apprenantsAvecPaiementEnAttente()) {
            ResultatVerification r = verifier(id, utilisateurId);
            payes += r.payes();
            annules += r.annules();
            enAttente += r.enAttente();
            problemes.addAll(r.problemes());
        }

        return new ResultatVerification(payes, annules, enAttente, problemes);
    }

    /** Vérifie auprès de PayTech toutes les tentatives en attente d'un candidat. */
    public ResultatVerification verifier(int candidatureId, Integer utilisateurId)
            throws SQLException, InterruptedException {

        int payes = 0;
        int annules = 0;
        int enAttente = 0;
        List<String> problemes = new ArrayList<>();

        for (PaymentTransaction t : transactionDAO.findEnAttenteParApprenant(candidatureId)) {
            PayTechService.StatutPaiement statut;
            try {
                statut = PayTechService.verifierStatut(t.reference());
            } catch (IOException | RuntimeException e) {
                problemes.add("Paiement " + t.reference() + " : " + e.getMessage());
                enAttente++;
                continue;
            }

            switch (statut.etat()) {
                case PAYE -> {
                    // updateStatut ne modifie que les lignes EN ATTENTE : le versement
                    // n'est donc enregistré qu'une seule fois.
                    if (transactionDAO.updateStatut(t.reference(), "PAYÉ", statut.moyenPaiement())) {
                        obligationDAO.updateStatut(t.obligationId(), "PAYÉ");
                        try {
                            paiementDAO.enregistrer(candidatureId, t.montant().doubleValue(),
                                    "PAYTECH", t.reference(), utilisateurId);
                            payes++;
                        } catch (SQLException | RuntimeException e) {
                            problemes.add("ATTENTION : PayTech a encaissé " + t.montant()
                                    + " FCFA (token " + t.reference() + ") mais le versement n'a pas pu "
                                    + "être enregistré : " + e.getMessage()
                                    + ". Enregistrez-le manuellement.");
                        }
                    }
                }
                case ANNULE -> {
                    if (transactionDAO.updateStatut(t.reference(), "ANNULÉ", statut.moyenPaiement())) {
                        obligationDAO.updateStatut(t.obligationId(), "ANNULÉ");
                        annules++;
                    }
                }
                default -> enAttente++;
            }
        }

        return new ResultatVerification(payes, annules, enAttente, problemes);
    }

    /**
     * Annule localement les paiements PayTech encore en attente (lien abandonné).
     * Une vérification est faite d'abord pour ne pas annuler un paiement déjà encaissé.
     */
    public ResultatVerification annulerEnAttente(int candidatureId, Integer utilisateurId)
            throws SQLException, InterruptedException {

        ResultatVerification avant = verifier(candidatureId, utilisateurId);
        if (!avant.problemes().isEmpty()) {
            // État inconnu chez PayTech : on n'annule rien à l'aveugle.
            return avant;
        }
        int annules = avant.annules();

        for (PaymentTransaction t : transactionDAO.findEnAttenteParApprenant(candidatureId)) {
            if (transactionDAO.updateStatut(t.reference(), "ANNULÉ", null)) {
                obligationDAO.updateStatut(t.obligationId(), "ANNULÉ");
                annules++;
            }
        }

        return new ResultatVerification(avant.payes(), annules, 0, avant.problemes());
    }
}
