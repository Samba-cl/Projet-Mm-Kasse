package com.edumanage.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;

import com.edumanage.model.Certificate;
import com.itextpdf.barcodes.BarcodeQRCode;
import com.itextpdf.io.font.constants.StandardFonts;
import com.itextpdf.kernel.colors.Color;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfPage;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.kernel.pdf.canvas.PdfCanvas;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Image;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.properties.TextAlignment;

/**
 * ============================================================
 * CERTIFICATE PDF SERVICE
 * ============================================================
 *
 * Génération des certificats PDF EDUDUMANAGER.
 *
 * Le certificat est construit entièrement avec Java/iText.
 *
 * Informations dynamiques :
 * - Nom et prénom
 * - Formation
 * - Numéro du certificat
 * - Date
 * - Matricule
 * - QR Code
 *
 * ============================================================
 */
public final class CertificatePdfService {

    private CertificatePdfService() {
    }

    /*
     * ============================================================
     * DIMENSIONS
     * ============================================================
     */

    private static final PageSize PAGE_SIZE = PageSize.A4.rotate();

    private static final float W = PAGE_SIZE.getWidth();
    private static final float H = PAGE_SIZE.getHeight();

    /*
     * ============================================================
     * COULEURS
     * ============================================================
     */

    private static final Color NAVY =
            new DeviceRgb(7, 24, 52);

    private static final Color NAVY_LIGHT =
            new DeviceRgb(20, 42, 78);

    private static final Color GOLD =
            new DeviceRgb(194, 139, 24);

    private static final Color GOLD_LIGHT =
            new DeviceRgb(244, 213, 126);

    private static final Color CREAM =
            new DeviceRgb(250, 248, 240);

    private static final Color WHITE =
            new DeviceRgb(255, 255, 255);

    private static final Color TEXT =
            new DeviceRgb(20, 34, 61);

    private static final Color GREY =
            new DeviceRgb(105, 111, 122);


    /*
     * ============================================================
     * GÉNÉRATION DU PDF
     * ============================================================
     */

    public static void generate(
            Certificate certificate,
            Path output
    ) throws Exception {

        if (certificate == null) {
            throw new IllegalArgumentException(
                    "Le certificat est obligatoire."
            );
        }

        if (output == null) {
            throw new IllegalArgumentException(
                    "Le fichier de sortie est obligatoire."
            );
        }

        /*
         * Création du dossier de sortie
         */
        Path parent =
                output.toAbsolutePath().getParent();

        if (parent != null) {
            Files.createDirectories(parent);
        }

        /*
         * ========================================================
         * POLICES
         * ========================================================
         */

        PdfFont regular =
                PdfFontFactory.createFont(
                        StandardFonts.HELVETICA
                );

        PdfFont bold =
                PdfFontFactory.createFont(
                        StandardFonts.HELVETICA_BOLD
                );

        PdfFont italic =
                PdfFontFactory.createFont(
                        StandardFonts.TIMES_ITALIC
                );

        PdfFont boldItalic =
                PdfFontFactory.createFont(
                        StandardFonts.TIMES_BOLDITALIC
                );

        PdfFont serifBold =
                PdfFontFactory.createFont(
                        StandardFonts.TIMES_BOLD
                );


        /*
         * ========================================================
         * PDF
         * ========================================================
         */

        try (
                PdfWriter writer =
                        new PdfWriter(output.toFile());

                PdfDocument pdf =
                        new PdfDocument(writer);

                Document document =
                        new Document(pdf, PAGE_SIZE)
        ) {

            document.setMargins(
                    0,
                    0,
                    0,
                    0
            );

            /*
             * Une seule page A4 paysage
             */
            PdfPage page =
                    pdf.addNewPage(PAGE_SIZE);

            PdfCanvas canvas =
                    new PdfCanvas(page);


            /*
             * ====================================================
             * 1. ARRIÈRE-PLAN
             * ====================================================
             */

            drawBackground(canvas);

            drawHeader(
                    canvas,
                    regular,
                    bold
            );


            /*
             * ====================================================
             * 2. TITRE
             * ====================================================
             */

            drawCentered(
                    document,
                    "CERTIFICAT",
                    serifBold,
                    43,
                    NAVY,
                    0,
                    409,
                    W,
                    55
            );

            drawCentered(
                    document,
                    "DE FORMATION",
                    serifBold,
                    24,
                    GOLD,
                    0,
                    379,
                    W,
                    32
            );

            drawOrnament(
                    canvas,
                    W / 2f,
                    366
            );


            /*
             * ====================================================
             * 3. INTRODUCTION
             * ====================================================
             */

            drawCentered(
                    document,
                    "CE CERTIFICAT EST DÉCERNÉ À",
                    bold,
                    12,
                    NAVY,
                    0,
                    338,
                    W,
                    20
            );


            /*
             * Nom complet
             */

            String fullName =
                    (
                            safe(certificate.prenom())
                                    + " "
                                    + safe(certificate.nom())
                    ).trim();


            drawCentered(
                    document,
                    fullName.toUpperCase(),
                    boldItalic,
                    calculateNameSize(fullName),
                    NAVY,
                    100,
                    287,
                    W - 200,
                    48
            );


            /*
             * Ligne sous le nom
             */

            drawGoldLine(
                    canvas,
                    245,
                    280,
                    W - 245
            );


            /*
             * ====================================================
             * 4. PHRASE PRINCIPALE
             * ====================================================
             */

            drawCentered(
                    document,
                    "pour avoir suivi avec succès et satisfait aux exigences de la formation",
                    regular,
                    12,
                    GREY,
                    70,
                    253,
                    W - 140,
                    20
            );


            /*
             * ====================================================
             * 5. FORMATION
             * ====================================================
             */

            String formation =
                    normalizeFormation(
                            certificate.formation()
                    );


            drawRoundedRect(
                    canvas,
                    125,
                    212,
                    W - 250,
                    40,
                    GOLD,
                    1.2f,
                    CREAM
            );


            drawCentered(
                    document,
                    formation,
                    bold,
                    calculateFormationSize(formation),
                    NAVY,
                    145,
                    220,
                    W - 290,
                    27
            );


            /*
             * Texte explicatif
             */

            drawCentered(
                    document,
                    "Ce certificat atteste de la participation et de la réussite du titulaire à la formation",
                    regular,
                    10.5f,
                    TEXT,
                    65,
                    188,
                    W - 130,
                    17
            );


            drawCentered(
                    document,
                    "suivie au sein d’EDUDUMANAGER.",
                    regular,
                    10.5f,
                    TEXT,
                    65,
                    173,
                    W - 130,
                    17
            );


            /*
             * ====================================================
             * 6. INFORMATIONS
             * ====================================================
             */

            drawInfoBox(
                    canvas,
                    document,
                    certificate,
                    regular,
                    bold
            );


            /*
             * ====================================================
             * 7. PHRASE JURIDIQUE
             * ====================================================
             */

            drawCentered(
                    document,
                    "En foi de quoi, le présent certificat est délivré pour servir et valoir ce que de droit.",
                    italic,
                    9.5f,
                    TEXT,
                    90,
                    111,
                    W - 180,
                    18
            );


            /*
             * ====================================================
             * 8. SIGNATURES + SCEAU
             * ====================================================
             */

            drawSignatureArea(
                    canvas,
                    document,
                    regular,
                    bold
            );


            /*
             * ====================================================
             * 9. QR CODE
             * ====================================================
             */

            addQrCode(
                    document,
                    certificate,
                    W - 118,
                    43,
                    68
            );


            /*
             * ====================================================
             * 10. FOOTER
             * ====================================================
             */

            drawCentered(
                    document,
                    "EDUDUMANAGER • GESTION SCOLAIRE • FORMATION PROFESSIONNELLE",
                    bold,
                    7.5f,
                    GREY,
                    170,
                    23,
                    W - 340,
                    12
            );
        }
    }


    /*
     * ============================================================
     * ARRIÈRE-PLAN
     * ============================================================
     */

    private static void drawBackground(
            PdfCanvas canvas
    ) {

        /*
         * Fond principal
         */

        canvas.setFillColor(CREAM);

        canvas.rectangle(
                0,
                0,
                W,
                H
        );

        canvas.fill();


        /*
         * Bande bleu nuit supérieure gauche
         */

        canvas.setFillColor(NAVY);

        canvas.moveTo(0, H);

        canvas.lineTo(
                410,
                H
        );

        canvas.lineTo(
                300,
                H - 82
        );

        canvas.lineTo(
                0,
                H - 145
        );

        canvas.closePath();

        canvas.fill();


        /*
         * Bande dorée
         */

        canvas.setFillColor(GOLD);

        canvas.moveTo(
                285,
                H
        );

        canvas.lineTo(
                355,
                H
        );

        canvas.lineTo(
                240,
                H - 105
        );

        canvas.lineTo(
                0,
                H - 160
        );

        canvas.lineTo(
                0,
                H - 175
        );

        canvas.closePath();

        canvas.fill();


        /*
         * Bande bleu secondaire
         */

        canvas.setFillColor(NAVY_LIGHT);

        canvas.moveTo(
                0,
                H - 182
        );

        canvas.lineTo(
                220,
                H - 112
        );

        canvas.lineTo(
                350,
                H
        );

        canvas.lineTo(
                375,
                H
        );

        canvas.lineTo(
                250,
                H - 125
        );

        canvas.lineTo(
                0,
                H - 198
        );

        canvas.closePath();

        canvas.fill();


        /*
         * Décoration dorée bas droite
         */

        canvas.setFillColor(GOLD);

        canvas.moveTo(W, 0);

        canvas.lineTo(
                W,
                95
        );

        canvas.lineTo(
                W - 145,
                0
        );

        canvas.closePath();

        canvas.fill();


        /*
         * Bleu bas droite
         */

        canvas.setFillColor(NAVY);

        canvas.moveTo(W, 0);

        canvas.lineTo(
                W,
                48
        );

        canvas.lineTo(
                W - 78,
                0
        );

        canvas.closePath();

        canvas.fill();


        /*
         * ========================================================
         * CADRES
         * ========================================================
         */

        canvas.setStrokeColor(GOLD);

        canvas.setLineWidth(2.2f);

        canvas.rectangle(
                17,
                17,
                W - 34,
                H - 34
        );

        canvas.stroke();


        canvas.setStrokeColor(NAVY);

        canvas.setLineWidth(0.8f);

        canvas.rectangle(
                26,
                26,
                W - 52,
                H - 52
        );

        canvas.stroke();


        /*
         * Coins
         */

        drawCorner(
                canvas,
                29,
                H - 29,
                true,
                true
        );

        drawCorner(
                canvas,
                29,
                29,
                true,
                false
        );

        drawCorner(
                canvas,
                W - 29,
                H - 29,
                false,
                true
        );

        drawCorner(
                canvas,
                W - 29,
                29,
                false,
                false
        );


        /*
         * Filigrane
         */

        drawWatermarkCap(
                canvas,
                W / 2f,
                326
        );
    }


    /*
     * ============================================================
     * HEADER
     * ============================================================
     */

    private static void drawHeader(
            PdfCanvas canvas,
            PdfFont regular,
            PdfFont bold
    ) {

        /*
         * Logo supérieur gauche
         */

        float lx = 47;
        float ly = H - 50;

        canvas.saveState();

        canvas.setFillColor(
                GOLD_LIGHT
        );

        /*
         * Mortier
         */

        canvas.moveTo(
                lx,
                ly + 13
        );

        canvas.lineTo(
                lx + 40,
                ly + 25
        );

        canvas.lineTo(
                lx + 80,
                ly + 13
        );

        canvas.lineTo(
                lx + 40,
                ly + 1
        );

        canvas.closePath();

        canvas.fill();


        canvas.setFillColor(GOLD);

        canvas.rectangle(
                lx + 18,
                ly - 10,
                45,
                10
        );

        canvas.fill();


        /*
         * Pompon
         */

        canvas.setStrokeColor(
                GOLD_LIGHT
        );

        canvas.setLineWidth(
                1.3f
        );

        canvas.moveTo(
                lx + 80,
                ly + 13
        );

        canvas.lineTo(
                lx + 80,
                ly - 4
        );

        canvas.stroke();

        canvas.restoreState();


        /*
         * Nom EDUDUMANAGER
         */

        drawCanvasText(
                canvas,
                "EDUDUMANAGER",
                bold,
                24,
                WHITE,
                137,
                H - 48
        );


        drawCanvasText(
                canvas,
                "GESTION SCOLAIRE",
                regular,
                8.5f,
                WHITE,
                139,
                H - 67
        );


        drawCanvasText(
                canvas,
                "FORMATION PROFESSIONNELLE",
                regular,
                8.5f,
                WHITE,
                139,
                H - 81
        );


        /*
         * ========================================================
         * RÉPUBLIQUE DU SÉNÉGAL
         * ========================================================
         *
         * IMPORTANT :
         * On utilise maintenant la largeur réelle de la police.
         */

        drawCanvasTextRight(
                canvas,
                "RÉPUBLIQUE DU SÉNÉGAL",
                bold,
                9.5f,
                NAVY,
                W - 42,
                H - 39
        );


        /*
         * Drapeau
         */

        drawSenegalFlag(
                canvas,
                W - 105,
                H - 72,
                63,
                24
        );


        /*
         * Devise
         */

        drawCanvasTextRight(
                canvas,
                "UN PEUPLE • UN BUT • UNE FOI",
                regular,
                7.5f,
                NAVY,
                W - 42,
                H - 91
        );
    }


    /*
     * ============================================================
     * DRAPEAU DU SÉNÉGAL
     * ============================================================
     */

    private static void drawSenegalFlag(
            PdfCanvas canvas,
            float x,
            float y,
            float width,
            float height
    ) {

        float part =
                width / 3f;


        /*
         * Vert
         */

        canvas.setFillColor(
                new DeviceRgb(
                        0,
                        133,
                        69
                )
        );

        canvas.rectangle(
                x,
                y,
                part,
                height
        );

        canvas.fill();


        /*
         * Jaune
         */

        canvas.setFillColor(
                new DeviceRgb(
                        255,
                        210,
                        0
                )
        );

        canvas.rectangle(
                x + part,
                y,
                part,
                height
        );

        canvas.fill();


        /*
         * Rouge
         */

        canvas.setFillColor(
                new DeviceRgb(
                        206,
                        17,
                        38
                )
        );

        canvas.rectangle(
                x + 2 * part,
                y,
                part,
                height
        );

        canvas.fill();


        /*
         * Étoile
         */

        canvas.setStrokeColor(
                new DeviceRgb(
                        0,
                        133,
                        69
                )
        );

        canvas.setLineWidth(
                1.2f
        );


        float cx =
                x + width / 2f;

        float cy =
                y + height / 2f;


        for (int i = 0; i < 5; i++) {

            double a1 =
                    Math.toRadians(
                            -90 + i * 72
                    );

            double a2 =
                    Math.toRadians(
                            -90 + (i + 0.5) * 72
                    );


            float r1 = 5;
            float r2 = 2;


            float px1 =
                    cx +
                            (float)
                                    Math.cos(a1)
                                    * r1;

            float py1 =
                    cy +
                            (float)
                                    Math.sin(a1)
                                    * r1;


            float px2 =
                    cx +
                            (float)
                                    Math.cos(a2)
                                    * r2;

            float py2 =
                    cy +
                            (float)
                                    Math.sin(a2)
                                    * r2;


            if (i == 0) {
                canvas.moveTo(
                        px1,
                        py1
                );
            } else {
                canvas.lineTo(
                        px1,
                        py1
                );
            }

            canvas.lineTo(
                    px2,
                    py2
            );
        }

        canvas.closePath();

        canvas.stroke();
    }


    /*
     * ============================================================
     * FILIGRANE
     * ============================================================
     */

    private static void drawWatermarkCap(
            PdfCanvas canvas,
            float cx,
            float cy
    ) {

        canvas.saveState();

        canvas.setFillColor(
                new DeviceRgb(
                        244,
                        240,
                        224
                )
        );


        canvas.moveTo(
                cx - 68,
                cy + 7
        );

        canvas.lineTo(
                cx,
                cy + 27
        );

        canvas.lineTo(
                cx + 68,
                cy + 7
        );

        canvas.lineTo(
                cx,
                cy - 13
        );

        canvas.closePath();

        canvas.fill();


        canvas.rectangle(
                cx - 31,
                cy - 28,
                62,
                8
        );

        canvas.fill();


        canvas.setStrokeColor(
                new DeviceRgb(
                        239,
                        232,
                        212
                )
        );

        canvas.setLineWidth(
                1.1f
        );

        canvas.moveTo(
                cx + 67,
                cy + 7
        );

        canvas.lineTo(
                cx + 67,
                cy - 20
        );

        canvas.stroke();

        canvas.restoreState();
    }


    /*
     * ============================================================
     * COINS
     * ============================================================
     */

    private static void drawCorner(
            PdfCanvas canvas,
            float x,
            float y,
            boolean left,
            boolean top
    ) {

        float sx =
                left ? 1 : -1;

        float sy =
                top ? 1 : -1;


        canvas.setStrokeColor(GOLD);

        canvas.setLineWidth(
                1.3f
        );


        canvas.moveTo(
                x,
                y
        );

        canvas.lineTo(
                x + sx * 22,
                y
        );

        canvas.stroke();


        canvas.moveTo(
                x,
                y
        );

        canvas.lineTo(
                x,
                y + sy * 22
        );

        canvas.stroke();


        canvas.setLineWidth(
                0.6f
        );


        canvas.moveTo(
                x + sx * 5,
                y
        );

        canvas.lineTo(
                x,
                y + sy * 5
        );

        canvas.stroke();
    }


    /*
     * ============================================================
     * ORNEMENT
     * ============================================================
     */

    private static void drawOrnament(
            PdfCanvas canvas,
            float x,
            float y
    ) {

        canvas.saveState();

        canvas.setStrokeColor(GOLD);

        canvas.setLineWidth(
                1.2f
        );


        canvas.moveTo(
                x - 48,
                y
        );

        canvas.lineTo(
                x - 15,
                y
        );

        canvas.stroke();


        canvas.moveTo(
                x + 15,
                y
        );

        canvas.lineTo(
                x + 48,
                y
        );

        canvas.stroke();


        canvas.setFillColor(GOLD);


        canvas.circle(
                x - 8,
                y,
                3
        );

        canvas.fill();


        canvas.circle(
                x,
                y,
                4
        );

        canvas.fill();


        canvas.circle(
                x + 8,
                y,
                3
        );

        canvas.fill();


        canvas.restoreState();
    }


    /*
     * ============================================================
     * LIGNE DORÉE
     * ============================================================
     */

    private static void drawGoldLine(
            PdfCanvas canvas,
            float x1,
            float y,
            float x2
    ) {

        canvas.saveState();

        canvas.setStrokeColor(GOLD);

        canvas.setLineWidth(
                1.1f
        );


        canvas.moveTo(
                x1,
                y
        );

        canvas.lineTo(
                x2,
                y
        );

        canvas.stroke();

        canvas.restoreState();
    }


    /*
     * ============================================================
     * RECTANGLE ARRONDI
     * ============================================================
     */

    private static void drawRoundedRect(
            PdfCanvas canvas,
            float x,
            float y,
            float width,
            float height,
            Color stroke,
            float lineWidth,
            Color fill
    ) {

        canvas.saveState();

        canvas.setFillColor(fill);

        canvas.setStrokeColor(stroke);

        canvas.setLineWidth(lineWidth);


        canvas.roundRectangle(
                x,
                y,
                width,
                height,
                7
        );


        canvas.fillStroke();

        canvas.restoreState();
    }


    /*
     * ============================================================
     * BLOC INFORMATIONS
     * ============================================================
     */

    private static void drawInfoBox(
            PdfCanvas canvas,
            Document document,
            Certificate certificate,
            PdfFont regular,
            PdfFont bold
    ) {

        float x = 83;

        float y = 132;

        float width =
                W - 166;

        float height = 42;


        drawRoundedRect(
                canvas,
                x,
                y,
                width,
                height,
                GOLD,
                1.1f,
                new DeviceRgb(
                        255,
                        252,
                        242
                )
        );


        float col =
                width / 3f;


        canvas.setStrokeColor(GOLD);

        canvas.setLineWidth(
                0.7f
        );


        canvas.moveTo(
                x + col,
                y + 5
        );

        canvas.lineTo(
                x + col,
                y + height - 5
        );

        canvas.stroke();


        canvas.moveTo(
                x + 2 * col,
                y + 5
        );

        canvas.lineTo(
                x + 2 * col,
                y + height - 5
        );

        canvas.stroke();


        String date =
                certificate.dateGeneration() == null
                        ? ""
                        : certificate.dateGeneration()
                                .format(
                                        DateTimeFormatter.ofPattern(
                                                "dd/MM/yyyy"
                                        )
                                );


        /*
         * Numéro
         */

        drawCentered(
                document,
                "NUMÉRO DU CERTIFICAT",
                bold,
                6.5f,
                GOLD,
                x,
                y + 25,
                col,
                10
        );


        drawCentered(
                document,
                safe(certificate.numero()),
                bold,
                10,
                NAVY,
                x,
                y + 11,
                col,
                13
        );


        /*
         * Date
         */

        drawCentered(
                document,
                "DATE DE GÉNÉRATION",
                bold,
                6.5f,
                GOLD,
                x + col,
                y + 25,
                col,
                10
        );


        drawCentered(
                document,
                date,
                bold,
                10,
                NAVY,
                x + col,
                y + 11,
                col,
                13
        );


        /*
         * Matricule
         */

        drawCentered(
                document,
                "MATRICULE",
                bold,
                6.5f,
                GOLD,
                x + 2 * col,
                y + 25,
                col,
                10
        );


        drawCentered(
                document,
                safe(certificate.matricule()),
                bold,
                10,
                NAVY,
                x + 2 * col,
                y + 11,
                col,
                13
        );
    }


    /*
     * ============================================================
     * SIGNATURES + SCEAU
     * ============================================================
     */

    private static void drawSignatureArea(
            PdfCanvas canvas,
            Document document,
            PdfFont regular,
            PdfFont bold
    ) {

        float leftX = 105;

        float rightX =
                W - 275;

        float lineWidth = 125;

        float lineY = 73;


        canvas.setStrokeColor(NAVY);

        canvas.setLineWidth(
                0.8f
        );


        /*
         * Signature gauche
         */

        canvas.moveTo(
                leftX,
                lineY
        );

        canvas.lineTo(
                leftX + lineWidth,
                lineY
        );

        canvas.stroke();


        /*
         * Signature droite
         */

        canvas.moveTo(
                rightX,
                lineY
        );

        canvas.lineTo(
                rightX + lineWidth,
                lineY
        );

        canvas.stroke();


        /*
         * Libellés
         */

        drawCanvasTextCentered(
                canvas,
                "SIGNATURE",
                regular,
                7.5f,
                GREY,
                leftX + lineWidth / 2f,
                lineY + 10
        );


        drawCanvasTextCentered(
                canvas,
                "SIGNATURE",
                regular,
                7.5f,
                GREY,
                rightX + lineWidth / 2f,
                lineY + 10
        );


        drawCanvasTextCentered(
                canvas,
                "Direction pédagogique",
                bold,
                8,
                NAVY,
                leftX + lineWidth / 2f,
                lineY - 14
        );


        drawCanvasTextCentered(
                canvas,
                "Responsable général",
                bold,
                8,
                NAVY,
                rightX + lineWidth / 2f,
                lineY - 14
        );


        /*
         * ========================================================
         * SCEAU CENTRAL
         * ========================================================
         */

        drawSeal(
                canvas,
                W / 2f,
                65,
                50,
                bold
        );
    }


    /*
     * ============================================================
     * SCEAU CENTRAL
     * ============================================================
     *
     * IMPORTANT :
     *
     * Le logo contient uniquement :
     *
     *       🎓
     *
     *   EDUDUMANAGER
     *
     * Le texte est centré avec la largeur réelle
     * de la police.
     *
     * ============================================================
     */

    private static void drawSeal(
            PdfCanvas canvas,
            float cx,
            float cy,
            float radius,
            PdfFont logoFont
    ) {

        canvas.saveState();


        /*
         * ========================================================
         * 1. CERCLE EXTÉRIEUR
         * ========================================================
         */

        canvas.setFillColor(
                GOLD_LIGHT
        );

        canvas.circle(
                cx,
                cy,
                radius
        );

        canvas.fill();


        canvas.setStrokeColor(
                GOLD
        );

        canvas.setLineWidth(
                2f
        );

        canvas.circle(
                cx,
                cy,
                radius
        );

        canvas.stroke();


        /*
         * ========================================================
         * 2. CERCLE DORÉ
         * ========================================================
         */

        canvas.setFillColor(
                GOLD
        );

        canvas.circle(
                cx,
                cy,
                radius - 8
        );

        canvas.fill();


        /*
         * ========================================================
         * 3. CERCLE BLEU
         * ========================================================
         */

        canvas.setFillColor(
                NAVY
        );

        canvas.circle(
                cx,
                cy,
                radius - 12
        );

        canvas.fill();


        /*
         * ========================================================
         * 4. CERCLE INTÉRIEUR
         * ========================================================
         */

        canvas.setFillColor(
                GOLD_LIGHT
        );

        canvas.circle(
                cx,
                cy,
                radius - 15
        );

        canvas.fill();


        /*
         * ========================================================
         * 5. CHAPEAU / MORTIER
         * ========================================================
         *
         * Positionné exactement au centre.
         */

        canvas.setFillColor(
                NAVY
        );


        /*
         * Partie supérieure du chapeau
         */

        canvas.moveTo(
                cx - 18,
                cy + 10
        );

        canvas.lineTo(
                cx,
                cy + 16
        );

        canvas.lineTo(
                cx + 18,
                cy + 10
        );

        canvas.lineTo(
                cx,
                cy + 4
        );

        canvas.closePath();

        canvas.fill();


        /*
         * Partie inférieure
         */

        canvas.rectangle(
                cx - 9,
                cy - 5,
                18,
                6
        );

        canvas.fill();


        /*
         * ========================================================
         * 6. NOM EDUDUMANAGER
         * ========================================================
         *
         * Ici nous ne faisons PLUS :
         *
         * text.length() * 0.48
         *
         * On récupère la largeur réelle avec :
         *
         * logoFont.getWidth(...)
         *
         * ========================================================
         */

        String logoText =
                "EDUDUMANAGER";


        float logoSize =
                6.2f;


        /*
         * Largeur réelle
         */

        float textWidth =
                logoFont.getWidth(
                        logoText,
                        logoSize
                );


        /*
         * Largeur maximale autorisée
         * dans le cercle intérieur.
         */

        float maxWidth =
                (radius - 18f) * 2f;


        /*
         * Si le texte est trop grand,
         * on réduit automatiquement sa taille.
         */

        if (textWidth > maxWidth) {

            logoSize =
                    logoSize *
                            (maxWidth / textWidth);

        }


        /*
         * Nouvelle largeur après réduction
         */

        float finalTextWidth =
                logoFont.getWidth(
                        logoText,
                        logoSize
                );


        /*
         * Centrage horizontal EXACT
         */

        float textX =
                cx -
                        (finalTextWidth / 2f);


        /*
         * Position verticale
         */

        float textY =
                cy - 18;


        drawCanvasText(
                canvas,
                logoText,
                logoFont,
                logoSize,
                NAVY,
                textX,
                textY
        );


        canvas.restoreState();
    }


    /*
     * ============================================================
     * NORMALISATION FORMATION
     * ============================================================
     */

    private static String normalizeFormation(
            String formation
    ) {

        String value =
                safe(formation).trim();


        /*
         * Correction de l'ancien libellé
         */

        if (
                value.equalsIgnoreCase(
                        "gstion et comptable"
                )
                ||
                value.equalsIgnoreCase(
                        "gestion et comptable"
                )
        ) {

            return "GESTION ET COMPTABILITÉ";
        }


        return value;
    }


    /*
     * ============================================================
     * QR CODE
     * ============================================================
     */

    private static void addQrCode(
            Document document,
            Certificate certificate,
            float x,
            float y,
            float size
    ) throws IOException {


        String data =
                "EDUDUMANAGER\n"
                        + "CERTIFICAT\n"
                        + "Numero: "
                        + safe(certificate.numero())
                        + "\n"
                        + "Matricule: "
                        + safe(certificate.matricule())
                        + "\n"
                        + "Apprenant: "
                        + safe(certificate.prenom())
                        + " "
                        + safe(certificate.nom())
                        + "\n"
                        + "Formation: "
                        + safe(certificate.formation());


        BarcodeQRCode qrCode =
                new BarcodeQRCode(data);


        Image qrImage =
                new Image(
                        qrCode.createFormXObject(
                                NAVY,
                                1f,
                                document.getPdfDocument()
                        )
                );


        qrImage
                .setWidth(size)
                .setHeight(size)
                .setFixedPosition(
                        1,
                        x,
                        y
                );


        document.add(qrImage);


        /*
         * Texte sous QR
         */

        drawCentered(
                document,
                "Vérifier l’authenticité",
                PdfFontFactory.createFont(
                        StandardFonts.HELVETICA_BOLD
                ),
                6.5f,
                NAVY,
                x - 10,
                y - 12,
                size + 20,
                10
        );
    }


    /*
     * ============================================================
     * TEXTE CENTRÉ - DOCUMENT
     * ============================================================
     */

    private static void drawCentered(
            Document document,
            String text,
            PdfFont font,
            float size,
            Color color,
            float x,
            float y,
            float width,
            float height
    ) {

        Paragraph paragraph =
                new Paragraph(
                        safe(text)
                )
                        .setFont(font)
                        .setFontSize(size)
                        .setFontColor(color)
                        .setTextAlignment(
                                TextAlignment.CENTER
                        )
                        .setMargin(0)
                        .setPadding(0);


        paragraph.setFixedPosition(
                1,
                x,
                y,
                width
        );


        document.add(paragraph);
    }


    /*
     * ============================================================
     * TEXTE CANVAS
     * ============================================================
     */

    private static void drawCanvasText(
            PdfCanvas canvas,
            String text,
            PdfFont font,
            float size,
            Color color,
            float x,
            float y
    ) {

        canvas.saveState();

        canvas.beginText();

        canvas.setFontAndSize(
                font,
                size
        );

        canvas.setFillColor(
                color
        );

        canvas.moveText(
                x,
                y
        );

        canvas.showText(
                safe(text)
        );

        canvas.endText();

        canvas.restoreState();
    }


    /*
     * ============================================================
     * TEXTE ALIGNÉ À DROITE
     * ============================================================
     *
     * CORRECTION IMPORTANTE :
     *
     * On utilise la largeur réelle de la police.
     *
     * Cela évite que :
     *
     * RÉPUBLIQUE DU SÉNÉGAL
     *
     * soit trop proche ou trop loin du cadre.
     *
     * ============================================================
     */

    private static void drawCanvasTextRight(
            PdfCanvas canvas,
            String text,
            PdfFont font,
            float size,
            Color color,
            float rightX,
            float y
    ) {

        String value =
                safe(text);


        float textWidth =
                font.getWidth(
                        value,
                        size
                );


        float x =
                rightX -
                        textWidth;


        drawCanvasText(
                canvas,
                value,
                font,
                size,
                color,
                x,
                y
        );
    }


    /*
     * ============================================================
     * TEXTE CENTRÉ CANVAS
     * ============================================================
     *
     * CORRECTION IMPORTANTE :
     *
     * Plus d'approximation avec :
     *
     * text.length() * size * 0.48
     *
     * La vraie largeur de la police est utilisée.
     *
     * ============================================================
     */

    private static void drawCanvasTextCentered(
            PdfCanvas canvas,
            String text,
            PdfFont font,
            float size,
            Color color,
            float centerX,
            float y
    ) {

        String value =
                safe(text);


        float textWidth =
                font.getWidth(
                        value,
                        size
                );


        float x =
                centerX -
                        (textWidth / 2f);


        drawCanvasText(
                canvas,
                value,
                font,
                size,
                color,
                x,
                y
        );
    }


    /*
     * ============================================================
     * TAILLE DU NOM
     * ============================================================
     */

    private static float calculateNameSize(
            String name
    ) {

        int length =
                name == null
                        ? 0
                        : name.length();


        if (length <= 18) {
            return 29;
        }

        if (length <= 25) {
            return 26;
        }

        if (length <= 32) {
            return 23;
        }

        if (length <= 40) {
            return 20;
        }

        return 17;
    }


    /*
     * ============================================================
     * TAILLE FORMATION
     * ============================================================
     */

    private static float calculateFormationSize(
            String formation
    ) {

        int length =
                formation == null
                        ? 0
                        : formation.length();


        if (length <= 20) {
            return 20;
        }

        if (length <= 30) {
            return 18;
        }

        if (length <= 40) {
            return 16;
        }

        if (length <= 55) {
            return 14;
        }

        return 12;
    }


    /*
     * ============================================================
     * SAFE STRING
     * ============================================================
     */

    private static String safe(
            String value
    ) {

        return value == null
                ? ""
                : value.trim();
    }
}