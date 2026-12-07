package com.edumanage.service;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import com.edumanage.model.Cohort;
import com.edumanage.model.Grade;
import com.edumanage.model.Student;
import com.itextpdf.io.font.constants.StandardFonts;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;

public final class TranscriptPdfService {

    private TranscriptPdfService() {
    }

    public static void generate(
            Student student,
            Cohort cohort,
            List<Grade> grades,
            double average,
            Path output
    ) throws Exception {

        // Polices
        PdfFont regular =
                PdfFontFactory.createFont(StandardFonts.HELVETICA);

        PdfFont bold =
                PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);

        // Couleurs
        DeviceRgb black = new DeviceRgb(0, 0, 0);
        DeviceRgb darkGray = new DeviceRgb(45, 45, 45);
        DeviceRgb lightGray = new DeviceRgb(242, 242, 242);
        DeviceRgb white = new DeviceRgb(255, 255, 255);

        try (
                PdfWriter writer = new PdfWriter(output.toFile());
                PdfDocument pdf = new PdfDocument(writer);
                Document doc = new Document(pdf, PageSize.A4)
        ) {

            doc.setMargins(35, 40, 35, 40);

            /*
             * =========================================================
             *                    EN-TÊTE
             * =========================================================
             */

            Paragraph title = new Paragraph("EDUMANAGER")
                    .setFont(bold)
                    .setFontSize(20)
                    .setFontColor(black)
                    .setCharacterSpacing(2)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginBottom(3);

            doc.add(title);

            Paragraph subtitle = new Paragraph(
                    "RELEVÉ DE NOTES"
            )
                    .setFont(bold)
                    .setFontSize(11)
                    .setFontColor(darkGray)
                    .setCharacterSpacing(1)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginBottom(18);

            doc.add(subtitle);

            /*
             * =========================================================
             *              INFORMATIONS APPRENANT
             * =========================================================
             */

            Table info = new Table(
                    UnitValue.createPercentArray(
                            new float[]{1, 1}
                    )
            ).useAllAvailableWidth();

            info.addCell(
                    infoCell(
                            "APPRENANT",
                            student.prenom() + " " + student.nom(),
                            bold,
                            black,
                            lightGray
                    )
            );

            info.addCell(
                    infoCell(
                            "MATRICULE",
                            student.matricule(),
                            bold,
                            black,
                            lightGray
                    )
            );

            info.addCell(
                    infoCell(
                            "FORMATION",
                            formationName(cohort),
                            bold,
                            black,
                            lightGray
                    )
            );

            info.addCell(
                    infoCell(
                            "COHORTE",
                            cohort == null ? "—" : cohort.nom(),
                            bold,
                            black,
                            lightGray
                    )
            );

            doc.add(
                    info.setMarginBottom(18)
            );

            /*
             * =========================================================
             *                    TABLEAU DES NOTES
             * =========================================================
             */

            Table table = new Table(
                    UnitValue.createPercentArray(
                            new float[]{5, 2, 2, 2}
                    )
            ).useAllAvailableWidth();

            header(
                    table,
                    "Matière",
                    bold,
                    black,
                    black
            );

            header(
                    table,
                    "Note /20",
                    bold,
                    black,
                    black
            );

            header(
                    table,
                    "Coefficient",
                    bold,
                    black,
                    black
            );

            header(
                    table,
                    "Points",
                    bold,
                    black,
                    black
            );

            /*
             * Ajout des notes
             */
            for (Grade g : grades) {

                table.addCell(
                        body(
                                g.matiere(),
                                regular,
                                black
                        )
                );

                table.addCell(
                        body(
                                String.format(
                                        Locale.US,
                                        "%.2f",
                                        g.note()
                                ),
                                regular,
                                black
                        ).setTextAlignment(
                                TextAlignment.CENTER
                        )
                );

                table.addCell(
                        body(
                                String.format(
                                        Locale.US,
                                        "%.2f",
                                        g.coefficient()
                                ),
                                regular,
                                black
                        ).setTextAlignment(
                                TextAlignment.CENTER
                        )
                );

                double points =
                        g.note() * g.coefficient();

                table.addCell(
                        body(
                                String.format(
                                        Locale.US,
                                        "%.2f",
                                        points
                                ),
                                regular,
                                black
                        ).setTextAlignment(
                                TextAlignment.CENTER
                        )
                );
            }

            /*
             * Aucune note
             */
            if (grades.isEmpty()) {

                Cell empty = new Cell(1, 4)
                        .add(
                                new Paragraph(
                                        "Aucune note enregistrée pour cet apprenant."
                                )
                                        .setFont(regular)
                                        .setFontSize(9)
                                        .setFontColor(darkGray)
                                        .setTextAlignment(
                                                TextAlignment.CENTER
                                        )
                        )
                        .setPadding(12);

                table.addCell(empty);
            }

            doc.add(
                    table.setMarginBottom(18)
            );

            /*
             * =========================================================
             *                RÉSULTATS
             * =========================================================
             */

            Table result = new Table(
                    UnitValue.createPercentArray(
                            new float[]{1, 1}
                    )
            ).useAllAvailableWidth();

            result.addCell(
                    infoCell(
                            "MOYENNE GÉNÉRALE",
                            String.format(
                                    Locale.US,
                                    "%.2f / 20",
                                    average
                            ),
                            bold,
                            black,
                            lightGray
                    )
            );

            result.addCell(
                    infoCell(
                            "APPRÉCIATION",
                            appreciation(average),
                            bold,
                            black,
                            lightGray
                    )
            );

            doc.add(
                    result.setMarginBottom(25)
            );

            /*
             * =========================================================
             *            CACHET ET SIGNATURE DE L'ÉCOLE
             * =========================================================
             */

            doc.add(signatureEcole(regular, bold, black, darkGray, signature(student)));

            /*
             * =========================================================
             *                       PIED DE PAGE
             * =========================================================
             */

            Paragraph footer = new Paragraph(
                    "Document généré automatiquement par EduManager."
            )
                    .setFont(regular)
                    .setFontSize(8)
                    .setFontColor(darkGray)
                    .setTextAlignment(TextAlignment.CENTER);

            doc.add(footer);
        }
    }

    /*
     * =============================================================
     *                     NOM FORMATION
     * =============================================================
     */

    private static String formationName(Cohort cohort) {

        if (cohort == null) {
            return "—";
        }

        // Nom réel de la formation (au lieu de « Formation #id »).
        try (java.sql.Connection c = com.edumanage.config.Database.getConnection();
             java.sql.PreparedStatement ps = c.prepareStatement("SELECT nom FROM formations WHERE id = ?")) {
            ps.setInt(1, cohort.formationId());
            try (java.sql.ResultSet r = ps.executeQuery()) {
                if (r.next() && r.getString(1) != null && !r.getString(1).isBlank()) {
                    return r.getString(1);
                }
            }
        } catch (Exception ignored) {
            // Base indisponible : on garde l'identifiant ci-dessous.
        }
        return "Formation #" + cohort.formationId();
    }

    /*
     * =============================================================
     *            CACHET ET SIGNATURE DE L'ÉCOLE
     * =============================================================
     *
     * Réglages facultatifs dans application.properties :
     *   ecole.ville       ville affichée dans « Fait à …, le … »
     *   ecole.signataire  fonction du signataire (par défaut « La Direction des études »)
     *   ecole.signature   chemin d'une image de la signature (PNG/JPG)
     *   ecole.cachet      chemin d'une image du cachet de l'école (PNG/JPG)
     * Sans image, un emplacement est laissé pour signer et tamponner à la main.
     */

    private static Table signatureEcole(PdfFont regular, PdfFont bold, DeviceRgb black, DeviceRgb gray,
                                        com.edumanage.dao.ReleveSignatureDAO.Signature signe) {
        String ville = com.edumanage.config.AppConfig.get("ecole.ville", "");
        String signataire = com.edumanage.config.AppConfig.get("ecole.signataire", "La Direction des études");
        // Date de signature du relevé ; à défaut (aperçu non signé), date du jour.
        java.time.LocalDate jour = signe == null ? java.time.LocalDate.now() : signe.dateSignature().toLocalDate();
        String date = jour.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        DeviceRgb violet = new DeviceRgb(91, 63, 168);

        Table bloc = new Table(UnitValue.createPercentArray(new float[]{1, 1})).useAllAvailableWidth();

        // À gauche : cachet de l'école
        Cell cachet = new Cell()
                .setBorder(com.itextpdf.layout.borders.Border.NO_BORDER)
                .setPaddingRight(20);
        cachet.add(new Paragraph("CACHET DE L'ÉTABLISSEMENT")
                .setFont(bold).setFontSize(8).setFontColor(gray).setTextAlignment(TextAlignment.CENTER)
                .setMarginBottom(6));
        com.itextpdf.layout.element.Image imageCachet = image(com.edumanage.config.AppConfig.get("ecole.cachet", ""), 65);
        if (imageCachet != null) {
            cachet.add(imageCachet.setHorizontalAlignment(com.itextpdf.layout.properties.HorizontalAlignment.CENTER));
        } else {
            // Tampon rond aux couleurs de l'école.
            com.itextpdf.layout.element.Div rond = new com.itextpdf.layout.element.Div()
                    // La marge intérieure s'ajoute à la hauteur : 50 + 20 = 70, comme la largeur.
                    .setWidth(70).setHeight(50)
                    .setBorder(new SolidBorder(violet, 1.6f))
                    .setBorderRadius(new com.itextpdf.layout.properties.BorderRadius(35))
                    .setHorizontalAlignment(com.itextpdf.layout.properties.HorizontalAlignment.CENTER)
                    .setPaddingTop(20);
            rond.add(new Paragraph("EDUMANAGER").setFont(bold).setFontSize(7.5f).setFontColor(violet)
                    .setTextAlignment(TextAlignment.CENTER).setMargin(0));
            rond.add(new Paragraph("Centre de formation").setFont(regular).setFontSize(5.5f).setFontColor(violet)
                    .setTextAlignment(TextAlignment.CENTER).setMargin(0));
            rond.add(new Paragraph("Cachet officiel").setFont(regular).setFontSize(4.5f).setFontColor(violet)
                    .setTextAlignment(TextAlignment.CENTER).setMarginTop(2));
            cachet.add(rond);
        }
        bloc.addCell(cachet);

        // À droite : lieu, date et signature de la direction
        Cell signature = new Cell()
                .setBorder(com.itextpdf.layout.borders.Border.NO_BORDER)
                .setPaddingLeft(20);
        signature.add(new Paragraph((ville.isBlank() ? "Fait" : "Fait à " + ville) + ", le " + date)
                .setFont(regular).setFontSize(9).setFontColor(black).setTextAlignment(TextAlignment.CENTER));
        signature.add(new Paragraph(signataire)
                .setFont(bold).setFontSize(10).setFontColor(black).setTextAlignment(TextAlignment.CENTER)
                .setMarginBottom(4));
        com.itextpdf.layout.element.Image imageSignature = signe == null ? null
                : image(com.edumanage.config.AppConfig.get("ecole.signature", ""), 55);
        if (imageSignature != null) {
            signature.add(imageSignature.setHorizontalAlignment(com.itextpdf.layout.properties.HorizontalAlignment.CENTER));
        } else if (signe != null) {
            // Signature électronique : nom du gestionnaire qui a signé le relevé.
            signature.add(new Paragraph("Signé électroniquement par")
                    .setFont(regular).setFontSize(7).setFontColor(gray).setTextAlignment(TextAlignment.CENTER)
                    .setMarginTop(8).setMarginBottom(0));
            signature.add(new Paragraph(signe.signataire())
                    .setFont(com.edumanage.service.TranscriptPdfService.italique()).setFontSize(15)
                    .setFontColor(violet).setTextAlignment(TextAlignment.CENTER).setMarginTop(0).setMarginBottom(4));
        } else {
            signature.add(new Paragraph(" ").setHeight(45));
        }
        String legende = signe == null ? "Signature"
                : "Signature — " + signe.dateSignature().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy à HH:mm"));
        signature.add(new Paragraph(legende)
                .setFont(regular).setFontSize(8).setFontColor(gray).setTextAlignment(TextAlignment.CENTER)
                .setBorderTop(new SolidBorder(new DeviceRgb(120, 120, 120), 0.7f))
                .setPaddingTop(3).setMarginLeft(30).setMarginRight(30));
        bloc.addCell(signature);

        return bloc.setMarginBottom(20);
    }

    /** Signature du relevé de l'apprenant, ou null s'il n'est pas signé. */
    private static com.edumanage.dao.ReleveSignatureDAO.Signature signature(Student student) {
        try {
            return student == null ? null : new com.edumanage.dao.ReleveSignatureDAO().find(student.id());
        } catch (Exception ex) {
            return null;
        }
    }

    /** Police italique utilisée pour la signature électronique. */
    static PdfFont italique() {
        try {
            return PdfFontFactory.createFont(StandardFonts.TIMES_BOLDITALIC);
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    /** Image facultative (signature ou cachet) ; null si le chemin est vide ou le fichier absent. */
    private static com.itextpdf.layout.element.Image image(String chemin, float hauteur) {
        if (chemin == null || chemin.isBlank() || !java.nio.file.Files.exists(java.nio.file.Path.of(chemin))) {
            return null;
        }
        try {
            com.itextpdf.layout.element.Image img = new com.itextpdf.layout.element.Image(
                    com.itextpdf.io.image.ImageDataFactory.create(chemin));
            img.setHeight(hauteur);
            img.setAutoScaleWidth(true);
            return img;
        } catch (Exception ex) {
            return null;
        }
    }

    /*
     * =============================================================
     *                     APPRÉCIATION
     * =============================================================
     */

    private static String appreciation(double note) {

        if (note >= 16) {
            return "Très bien";
        }

        if (note >= 14) {
            return "Bien";
        }

        if (note >= 12) {
            return "Assez bien";
        }

        if (note >= 10) {
            return "Passable";
        }

        return "Insuffisant";
    }

    /*
     * =============================================================
     *                     EN-TÊTE TABLEAU
     * =============================================================
     */

    private static void header(
            Table table,
            String text,
            PdfFont bold,
            DeviceRgb textColor,
            DeviceRgb borderColor
    ) {

        Cell cell = new Cell()
                .add(
                        new Paragraph(text)
                                .setFont(bold)
                                .setFontSize(9)
                                .setFontColor(textColor)
                                .setTextAlignment(
                                        TextAlignment.CENTER
                                )
                )
                .setBackgroundColor(
                        new DeviceRgb(230, 230, 230)
                )
                .setPadding(7)
                .setBorder(
                        new SolidBorder(
                                borderColor,
                                0.8f
                        )
                );

        table.addHeaderCell(cell);
    }

    /*
     * =============================================================
     *                     CELLULE NORMALE
     * =============================================================
     */

    private static Cell body(
            String text,
            PdfFont font,
            DeviceRgb textColor
    ) {

        return new Cell()
                .add(
                        new Paragraph(text)
                                .setFont(font)
                                .setFontSize(9)
                                .setFontColor(textColor)
                )
                .setPadding(6)
                .setBorder(
                        new SolidBorder(
                                new DeviceRgb(180, 180, 180),
                                0.5f
                        )
                );
    }

    /*
     * =============================================================
     *                 CELLULE INFORMATIONS
     * =============================================================
     */

    private static Cell infoCell(
            String label,
            String value,
            PdfFont bold,
            DeviceRgb textColor,
            DeviceRgb background
    ) {

        Cell cell = new Cell()
                .setBackgroundColor(background)
                .setPadding(9)
                .setBorder(
                        new SolidBorder(
                                new DeviceRgb(120, 120, 120),
                                0.7f
                        )
                );

        cell.add(
                new Paragraph(label)
                        .setFont(bold)
                        .setFontSize(7)
                        .setFontColor(textColor)
                        .setMarginBottom(2)
        );

        cell.add(
                new Paragraph(value)
                        .setFont(bold)
                        .setFontSize(10)
                        .setFontColor(textColor)
        );

        return cell;
    }
}