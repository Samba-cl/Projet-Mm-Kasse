package com.edumanage.service;

import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.kernel.pdf.canvas.draw.SolidLine;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.LineSeparator;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;

import java.io.File;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.Locale;

/**
 * Reçu de paiement PDF, identique pour le comptable et pour l'apprenant.
 */
public final class ReceiptPdfService {

    /** Données imprimées sur le reçu. */
    public record Recu(
            String numero,
            String matricule,
            String nom,
            String prenom,
            String objet,
            String datePaiement,
            double montantDu,
            double montantPaye,
            String mode,
            String statut,
            String comptable
    ) {
        public double reste() {
            return Math.max(0, montantDu - montantPaye);
        }
    }

    private ReceiptPdfService() {}

    public static void generate(File file, Recu r) throws Exception {
        NumberFormat money = NumberFormat.getNumberInstance(Locale.FRANCE);
        money.setMaximumFractionDigits(0);

        DeviceRgb blue = new DeviceRgb(37, 99, 235);
        DeviceRgb dark = new DeviceRgb(23, 32, 51);
        DeviceRgb gray = new DeviceRgb(107, 114, 128);
        DeviceRgb lightBlue = new DeviceRgb(239, 246, 255);

        try (Document document = new Document(new PdfDocument(new PdfWriter(file.getAbsolutePath())))) {
            // Marges compactes pour que le reçu tienne sur une seule page
            document.setMargins(25, 25, 20, 25);

            // En-tête
            document.add(new Paragraph("EDUMANAGER").setFontSize(22).setFontColor(dark)
                    .setTextAlignment(TextAlignment.CENTER).setMarginBottom(4));
            document.add(new Paragraph("GESTION SCOLAIRE").setFontSize(10)
                    .setTextAlignment(TextAlignment.CENTER).setMarginBottom(6));
            document.add(new Paragraph("REÇU DE PAIEMENT").setFontSize(17).setFontColor(blue)
                    .setTextAlignment(TextAlignment.CENTER).setMarginBottom(6));
            document.add(new LineSeparator(new SolidLine(0.8f)).setMarginTop(3).setMarginBottom(5));

            // Informations du reçu
            Table infos = table(1, 1);
            infos.addCell("N° du reçu");
            infos.addCell(texte(r.numero()));
            infos.addCell("Date d'émission");
            infos.addCell(LocalDate.now().toString());
            infos.addCell("Objet");
            infos.addCell(texte(r.objet()));
            document.add(infos);

            // Apprenant
            document.add(new Paragraph("INFORMATIONS DE L'APPRENANT").setFontSize(13)
                    .setMarginTop(8).setMarginBottom(5));
            Table apprenant = table(1, 2);
            apprenant.addCell("Matricule");
            apprenant.addCell(texte(r.matricule()));
            apprenant.addCell("Nom");
            apprenant.addCell(texte(r.nom()));
            apprenant.addCell("Prénom");
            apprenant.addCell(texte(r.prenom()));
            document.add(apprenant);

            document.add(new Paragraph("Date du paiement : " + texte(r.datePaiement())).setMarginTop(4));
            document.add(new LineSeparator(new SolidLine(0.8f)).setMarginTop(4).setMarginBottom(4));

            // Détails du paiement
            document.add(new Paragraph("DÉTAILS DU PAIEMENT").setFontSize(12).setMarginTop(6).setMarginBottom(5));
            Table details = table(2, 2);
            details.addCell(new Paragraph("Élément").setFontSize(11));
            details.addCell(new Paragraph("Montant").setFontSize(11));
            details.addCell("Montant dû");
            details.addCell(money.format(r.montantDu()) + " FCFA");
            details.addCell("Montant payé");
            details.addCell(money.format(r.montantPaye()) + " FCFA");
            details.addCell("Reste à payer");
            details.addCell(money.format(r.reste()) + " FCFA");
            details.addCell("Mode de paiement");
            details.addCell(texte(r.mode()));
            details.addCell("Statut");
            details.addCell(texte(r.statut()));
            document.add(details);

            document.add(new LineSeparator(new SolidLine(0.8f)).setMarginTop(6).setMarginBottom(4));

            // Pied de page
            document.add(new Paragraph("Paiement reçu par EduManager.")
                    .setTextAlignment(TextAlignment.CENTER).setMarginTop(5));
            document.add(new Paragraph("Merci pour votre paiement.").setTextAlignment(TextAlignment.CENTER));

            // Signature du comptable
            Table signature = table(1);
            signature.setMarginTop(10);
            signature.addCell(new Cell()
                    .add(new Paragraph("SIGNATURE DU COMPTABLE").setFontSize(9).setFontColor(blue)
                            .setTextAlignment(TextAlignment.CENTER).setMargin(0))
                    .add(new Paragraph("____________________________").setFontSize(10).setFontColor(dark)
                            .setTextAlignment(TextAlignment.CENTER).setMarginTop(8).setMarginBottom(3))
                    .add(new Paragraph(texte(r.comptable())).setFontSize(10).setFontColor(dark)
                            .setTextAlignment(TextAlignment.CENTER).setMargin(0))
                    .add(new Paragraph("Comptable EduManager").setFontSize(8).setFontColor(gray)
                            .setTextAlignment(TextAlignment.CENTER).setMarginTop(2))
                    .setBackgroundColor(lightBlue)
                    .setBorder(new SolidBorder(blue, 0.8f))
                    .setPadding(8));
            document.add(signature);

            document.add(new Paragraph("Reçu généré par EduManager").setFontSize(9)
                    .setTextAlignment(TextAlignment.CENTER).setMarginTop(8));
        }
    }

    private static Table table(float... columns) {
        Table table = new Table(UnitValue.createPercentArray(columns));
        table.setWidth(UnitValue.createPercentValue(100));
        return table;
    }

    private static String texte(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }
}
