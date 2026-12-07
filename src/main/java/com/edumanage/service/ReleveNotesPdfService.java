package com.edumanage.service;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import com.edumanage.config.Database;
import com.itextpdf.io.font.constants.StandardFonts;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;

/**
 * Génération professionnelle du relevé de notes.
 *
 * Format :
 * - Noir et blanc
 * - Un seul semestre
 * - Sans logo universitaire
 * - Sans UFR
 * - Sans département
 * - Sans nom d'université
 * - Nom / prénom
 * - Matricule
 * - Formation
 * - Cohorte
 * - Matières
 * - Notes
 * - Coefficients
 * - Moyenne générale
 * - Appréciation
 * - Décision du jury
 */
public final class ReleveNotesPdfService {

    private ReleveNotesPdfService() {
    }

    /**
     * Génère le relevé de notes d'un apprenant.
     *
     * @param studentId identifiant de l'apprenant
     * @param output fichier PDF de sortie
     */
    public static void generate(
            int studentId,
            Path output
    ) throws Exception {

        PdfFont regular =
                PdfFontFactory.createFont(
                        StandardFonts.HELVETICA
                );

        PdfFont bold =
                PdfFontFactory.createFont(
                        StandardFonts.HELVETICA_BOLD
                );

        try (
                PdfWriter writer =
                        new PdfWriter(output.toFile());

                PdfDocument pdf =
                        new PdfDocument(writer);

                Document document =
                        new Document(pdf)
        ) {

            /*
             * Marges du document
             */
            document.setMargins(
                    35,
                    40,
                    35,
                    40
            );

            /*
             * =========================================================
             * INFORMATIONS DE L'APPRENANT
             * =========================================================
             */

            StudentInfo student =
                    loadStudent(studentId);

            if (student == null) {
                throw new Exception(
                        "Apprenant introuvable."
                );
            }

            /*
             * =========================================================
             * EN-TÊTE
             * =========================================================
             */

            Paragraph brand =
                    new Paragraph("EDUMANAGER")
                            .setFont(bold)
                            .setFontSize(22)
                            .setTextAlignment(
                                    TextAlignment.CENTER
                            )
                            .setMarginBottom(3);

            document.add(brand);

            Paragraph title =
                    new Paragraph("RELEVÉ DE NOTES")
                            .setFont(bold)
                            .setFontSize(15)
                            .setTextAlignment(
                                    TextAlignment.CENTER
                            )
                            .setMarginBottom(3);

            document.add(title);

            Paragraph year =
                    new Paragraph(
                            "Année académique : 2025 - 2026"
                    )
                            .setFont(regular)
                            .setFontSize(9)
                            .setTextAlignment(
                                    TextAlignment.CENTER
                            )
                            .setMarginBottom(18);

            document.add(year);

            /*
             * =========================================================
             * IDENTITÉ DE L'APPRENANT
             * =========================================================
             */

            Table infoTable =
                    new Table(
                            UnitValue.createPercentArray(
                                    new float[]{50, 50}
                            )
                    );

            infoTable.setWidth(
                    UnitValue.createPercentValue(100)
            );

            infoTable.addCell(
                    createInfoCell(
                            "NOM ET PRÉNOM",
                            student.prenom
                                    + " "
                                    + student.nom,
                            bold,
                            regular
                    )
            );

            infoTable.addCell(
                    createInfoCell(
                            "MATRICULE",
                            student.matricule,
                            bold,
                            regular
                    )
            );

            infoTable.addCell(
                    createInfoCell(
                            "FORMATION",
                            student.formation,
                            bold,
                            regular
                    )
            );

            infoTable.addCell(
                    createInfoCell(
                            "COHORTE",
                            student.cohorte,
                            bold,
                            regular
                    )
            );

            document.add(infoTable);

            /*
             * =========================================================
             * SEMESTRE
             * =========================================================
             */

            Paragraph semestre =
                    new Paragraph(
                            "SEMESTRE UNIQUE"
                    )
                            .setFont(bold)
                            .setFontSize(11)
                            .setTextAlignment(
                                    TextAlignment.CENTER
                            )
                            .setMarginTop(18)
                            .setMarginBottom(8);

            document.add(semestre);

            /*
             * =========================================================
             * TABLEAU DES NOTES
             * =========================================================
             */

            Table notesTable =
                    new Table(
                            UnitValue.createPercentArray(
                                    new float[]{
                                            50,
                                            25,
                                            25
                                    }
                            )
                    );

            notesTable.setWidth(
                    UnitValue.createPercentValue(100)
            );

            /*
             * En-tête
             */

            notesTable.addHeaderCell(
                    createHeaderCell(
                            "MATIÈRE",
                            bold
                    )
            );

            notesTable.addHeaderCell(
                    createHeaderCell(
                            "NOTE /20",
                            bold
                    )
            );

            notesTable.addHeaderCell(
                    createHeaderCell(
                            "COEFFICIENT",
                            bold
                    )
            );

            /*
             * Calcul de la moyenne
             */

            double totalPoints = 0;
            double totalCoefficients = 0;

            boolean hasNotes = false;

            /*
             * =========================================================
             * RÉCUPÉRATION DES NOTES
             * =========================================================
             */

            try (
                    Connection cn =
                            Database.getConnection()
            ) {

                String sql = """
                        SELECT
                            matiere,
                            note,
                            coefficient
                        FROM notes
                        WHERE student_id = ?
                        ORDER BY matiere
                        """;

                try (
                        PreparedStatement ps =
                                cn.prepareStatement(sql)
                ) {

                    ps.setInt(
                            1,
                            studentId
                    );

                    try (
                            ResultSet rs =
                                    ps.executeQuery()
                    ) {

                        while (rs.next()) {

                            hasNotes = true;

                            String matiere =
                                    rs.getString(
                                            "matiere"
                                    );

                            double note =
                                    rs.getDouble(
                                            "note"
                                    );

                            double coefficient =
                                    rs.getDouble(
                                            "coefficient"
                                    );

                            /*
                             * Calcul de la moyenne pondérée
                             */

                            totalPoints +=
                                    note * coefficient;

                            totalCoefficients +=
                                    coefficient;

                            /*
                             * Matière
                             */

                            notesTable.addCell(
                                    createBodyCell(
                                            matiere,
                                            regular,
                                            TextAlignment.LEFT
                                    )
                            );

                            /*
                             * Note
                             */

                            notesTable.addCell(
                                    createBodyCell(
                                            String.format(
                                                    "%.2f",
                                                    note
                                            ),
                                            regular,
                                            TextAlignment.CENTER
                                    )
                            );

                            /*
                             * Coefficient
                             */

                            notesTable.addCell(
                                    createBodyCell(
                                            String.format(
                                                    "%.0f",
                                                    coefficient
                                            ),
                                            regular,
                                            TextAlignment.CENTER
                                    )
                            );
                        }
                    }
                }
            }

            /*
             * Aucune note
             */

            if (!hasNotes) {

                Cell emptyCell =
                        new Cell(
                                1,
                                3
                        )
                                .setPadding(15)
                                .setBorder(
                                        new SolidBorder(
                                                ColorConstants.BLACK,
                                                0.7f
                                        )
                                );

                emptyCell.add(
                        new Paragraph(
                                "Aucune note enregistrée pour cet apprenant."
                        )
                                .setFont(regular)
                                .setFontSize(9)
                                .setTextAlignment(
                                        TextAlignment.CENTER
                                )
                );

                notesTable.addCell(
                        emptyCell
                );
            }

            document.add(
                    notesTable
            );

            /*
             * =========================================================
             * CALCUL DE LA MOYENNE
             * =========================================================
             */

            double moyenne = 0;

            if (totalCoefficients > 0) {

                moyenne =
                        totalPoints
                                / totalCoefficients;
            }

            String appreciation =
                    getAppreciation(
                            moyenne
                    );

            String decision =
                    getDecision(
                            moyenne
                    );

            /*
             * =========================================================
             * MOYENNE ET APPRECIATION
             * =========================================================
             */

            Table resultTable =
                    new Table(
                            UnitValue.createPercentArray(
                                    new float[]{
                                            50,
                                            50
                                    }
                            )
                    );

            resultTable.setWidth(
                    UnitValue.createPercentValue(100)
            );

            resultTable.setMarginTop(
                    18
            );

            resultTable.addCell(
                    createResultCell(
                            "MOYENNE GÉNÉRALE",
                            String.format(
                                    "%.2f / 20",
                                    moyenne
                            ),
                            bold
                    )
            );

            resultTable.addCell(
                    createResultCell(
                            "APPRÉCIATION",
                            appreciation,
                            bold
                    )
            );

            document.add(
                    resultTable
            );

            /*
             * =========================================================
             * DÉCISION DU JURY
             * =========================================================
             */

            Table decisionTable =
                    new Table(
                            UnitValue.createPercentArray(
                                    new float[]{100}
                            )
                    );

            decisionTable.setWidth(
                    UnitValue.createPercentValue(100)
            );

            decisionTable.setMarginTop(
                    10
            );

            Cell decisionCell =
                    new Cell()
                            .setPadding(10)
                            .setBorder(
                                    new SolidBorder(
                                            ColorConstants.BLACK,
                                            1
                                    )
                            );

            decisionCell.add(
                    new Paragraph(
                            "DÉCISION DU JURY"
                    )
                            .setFont(bold)
                            .setFontSize(8)
                            .setTextAlignment(
                                    TextAlignment.CENTER
                            )
            );

            decisionCell.add(
                    new Paragraph(
                            decision
                    )
                            .setFont(bold)
                            .setFontSize(12)
                            .setTextAlignment(
                                    TextAlignment.CENTER
                            )
                            .setMarginTop(4)
            );

            decisionTable.addCell(
                    decisionCell
            );

            document.add(
                    decisionTable
            );

            /*
             * =========================================================
             * DATE ET SIGNATURE
             * =========================================================
             */

            Table footerTable =
                    new Table(
                            UnitValue.createPercentArray(
                                    new float[]{
                                            50,
                                            50
                                    }
                            )
                    );

            footerTable.setWidth(
                    UnitValue.createPercentValue(100)
            );

            footerTable.setMarginTop(
                    35
            );

            Cell dateCell =
                    new Cell()
                            .setBorder(
                                    Border.NO_BORDER
                            );

            String date =
                    LocalDate.now()
                            .format(
                                    DateTimeFormatter.ofPattern(
                                            "dd/MM/yyyy"
                                    )
                            );

            dateCell.add(
                    new Paragraph(
                            "Fait le : " + date
                    )
                            .setFont(regular)
                            .setFontSize(9)
            );

            Cell signatureCell =
                    new Cell()
                            .setBorder(
                                    Border.NO_BORDER
                            );

            signatureCell.add(
                    new Paragraph(
                            "Signature du responsable"
                    )
                            .setFont(bold)
                            .setFontSize(9)
                            .setTextAlignment(
                                    TextAlignment.CENTER
                            )
            );

            footerTable.addCell(
                    dateCell
            );

            footerTable.addCell(
                    signatureCell
            );

            document.add(
                    footerTable
            );

            /*
             * =========================================================
             * PIED DE PAGE
             * =========================================================
             */

            Paragraph footer =
                    new Paragraph(
                            "Document généré automatiquement par EduManager."
                    )
                            .setFont(regular)
                            .setFontSize(8)
                            .setTextAlignment(
                                    TextAlignment.CENTER
                            )
                            .setMarginTop(25);

            document.add(
                    footer
            );
        }
    }

    /*
     * =============================================================
     * RÉCUPÉRATION DE L'APPRENANT
     * =============================================================
     */

    private static StudentInfo loadStudent(
            int studentId
    ) throws Exception {

        String sql = """
                SELECT
                    s.matricule,
                    s.nom,
                    s.prenom,
                    c.nom AS cohorte,
                    'Formation' AS formation
                FROM apprenants s
                LEFT JOIN cohortes c
                    ON c.id = s.cohort_id
                WHERE s.id = ?
                """;

        try (
                Connection cn =
                        Database.getConnection();

                PreparedStatement ps =
                        cn.prepareStatement(sql)
        ) {

            ps.setInt(
                    1,
                    studentId
            );

            try (
                    ResultSet rs =
                            ps.executeQuery()
            ) {

                if (!rs.next()) {
                    return null;
                }

                return new StudentInfo(
                        rs.getString(
                                "matricule"
                        ),
                        rs.getString(
                                "nom"
                        ),
                        rs.getString(
                                "prenom"
                        ),
                        rs.getString(
                                "cohorte"
                        ),
                        rs.getString(
                                "formation"
                        )
                );
            }
        }
    }

    /*
     * =============================================================
     * APPRÉCIATION
     * =============================================================
     */

    private static String getAppreciation(
            double moyenne
    ) {

        if (moyenne >= 16) {
            return "Très bien";
        }

        if (moyenne >= 14) {
            return "Bien";
        }

        if (moyenne >= 12) {
            return "Assez bien";
        }

        if (moyenne >= 10) {
            return "Passable";
        }

        return "Insuffisant";
    }

    /*
     * =============================================================
     * DÉCISION
     * =============================================================
     */

    private static String getDecision(
            double moyenne
    ) {

        if (moyenne >= 10) {
            return "ADMIS";
        }

        return "AJOURNÉ";
    }

    /*
     * =============================================================
     * CELLULE INFORMATIONS
     * =============================================================
     */

    private static Cell createInfoCell(
            String label,
            String value,
            PdfFont bold,
            PdfFont regular
    ) {

        Cell cell =
                new Cell()
                        .setPadding(8)
                        .setBorder(
                                new SolidBorder(
                                        ColorConstants.BLACK,
                                        0.8f
                                )
                        );

        cell.add(
                new Paragraph(label)
                        .setFont(bold)
                        .setFontSize(7)
                        .setMarginBottom(2)
        );

        cell.add(
                new Paragraph(
                        value == null
                                ? "-"
                                : value
                )
                        .setFont(regular)
                        .setFontSize(10)
        );

        return cell;
    }

    /*
     * =============================================================
     * CELLULE EN-TÊTE TABLEAU
     * =============================================================
     */

    private static Cell createHeaderCell(
            String text,
            PdfFont bold
    ) {

        return new Cell()
                .setPadding(7)
                .setBorder(
                        new SolidBorder(
                                ColorConstants.BLACK,
                                1
                        )
                )
                .add(
                        new Paragraph(text)
                                .setFont(bold)
                                .setFontSize(8)
                                .setTextAlignment(
                                        TextAlignment.CENTER
                                )
                );
    }

    /*
     * =============================================================
     * CELLULE CORPS TABLEAU
     * =============================================================
     */

    private static Cell createBodyCell(
            String text,
            PdfFont font,
            TextAlignment alignment
    ) {

        return new Cell()
                .setPadding(6)
                .setBorder(
                        new SolidBorder(
                                ColorConstants.BLACK,
                                0.7f
                        )
                )
                .add(
                        new Paragraph(
                                text == null
                                        ? "-"
                                        : text
                        )
                                .setFont(font)
                                .setFontSize(9)
                                .setTextAlignment(
                                        alignment
                                )
                );
    }

    /*
     * =============================================================
     * CELLULE RÉSULTAT
     * =============================================================
     */

    private static Cell createResultCell(
            String label,
            String value,
            PdfFont bold
    ) {

        Cell cell =
                new Cell()
                        .setPadding(9)
                        .setBorder(
                                new SolidBorder(
                                        ColorConstants.BLACK,
                                        0.8f
                                )
                        );

        cell.add(
                new Paragraph(label)
                        .setFont(bold)
                        .setFontSize(7)
        );

        cell.add(
                new Paragraph(value)
                        .setFont(bold)
                        .setFontSize(11)
                        .setMarginTop(3)
        );

        return cell;
    }

    /*
     * =============================================================
     * OBJET APPRENANT
     * =============================================================
     */

    private record StudentInfo(
            String matricule,
            String nom,
            String prenom,
            String cohorte,
            String formation
    ) {
    }
}