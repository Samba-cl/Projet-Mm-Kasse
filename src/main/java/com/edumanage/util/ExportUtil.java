
package com.edumanage.util;

import com.edumanage.model.Payment;
import com.edumanage.model.Student;

import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.ss.usermodel.*;

import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;
import java.util.Map;

public final class ExportUtil {

    private ExportUtil() {
    }

    // ==========================================
    // EXPORTER LES APPRENANTS EN EXCEL
    // ==========================================

    public static void exportStudentsExcel(
            File file,
            List<Student> students
    ) throws Exception {

        try (XSSFWorkbook wb = new XSSFWorkbook()) {

            Sheet sh = wb.createSheet("Apprenants");

            String[] cols = {
                    "Matricule",
                    "Nom",
                    "Prénom",
                    "Email",
                    "Téléphone",
                    "Cohorte"
            };

            Row header = sh.createRow(0);

            CellStyle headerStyle = wb.createCellStyle();
            Font font = wb.createFont();
            font.setBold(true);
            headerStyle.setFont(font);

            for (int i = 0; i < cols.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(cols[i]);
                cell.setCellStyle(headerStyle);
            }

            int r = 1;

            for (Student s : students) {
                Row row = sh.createRow(r++);

                row.createCell(0).setCellValue(s.matricule());
                row.createCell(1).setCellValue(s.nom());
                row.createCell(2).setCellValue(s.prenom());
                row.createCell(3).setCellValue(s.email());
                row.createCell(4).setCellValue(s.telephone());
                row.createCell(5).setCellValue(s.cohortId());
            }

            for (int i = 0; i < cols.length; i++) {
                sh.autoSizeColumn(i);
            }

            try (FileOutputStream out = new FileOutputStream(file)) {
                wb.write(out);
            }
        }
    }

    // ==========================================
    // EXPORTER LES PAIEMENTS EN EXCEL
    // ==========================================

    /**
     * Exporte les paiements avec les informations des apprenants.
     *
     * La clé de la Map est l'identifiant de l'apprenant.
     * Chaque tableau String contient :
     * [0] matricule, [1] nom, [2] prénom.
     */
    public static void exportPaymentsExcel(
            File file,
            List<Payment> payments,
            Map<Integer, String[]> students
    ) throws Exception {

        try (XSSFWorkbook wb = new XSSFWorkbook()) {

            Sheet sh = wb.createSheet("Paiements");

            String[] cols = {
                    "Matricule",
                    "Nom",
                    "Prénom",
                    "Montant dû (FCFA)",
                    "Montant payé (FCFA)",
                    "Reste à payer (FCFA)",
                    "Date de paiement",
                    "Mode de paiement",
                    "Statut"
            };

            // Style de l'en-tête
            CellStyle headerStyle = wb.createCellStyle();
            Font headerFont = wb.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);

            Row header = sh.createRow(0);

            for (int i = 0; i < cols.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(cols[i]);
                cell.setCellStyle(headerStyle);
            }

            int r = 1;

            double totalDu = 0;
            double totalPaye = 0;
            double totalReste = 0;

            for (Payment p : payments) {

                String[] student = students.get(p.studentId());

                String matricule =
                        student == null ? "" : student[0];

                String nom =
                        student == null ? "Inconnu" : student[1];

                String prenom =
                        student == null ? "" : student[2];

                Row row = sh.createRow(r++);

                row.createCell(0).setCellValue(matricule);
                row.createCell(1).setCellValue(nom);
                row.createCell(2).setCellValue(prenom);
                row.createCell(3).setCellValue(p.montantDu());
                row.createCell(4).setCellValue(p.montantPaye());
                row.createCell(5).setCellValue(p.reste());

                row.createCell(6).setCellValue(
                        p.datePaiement() == null
                                ? ""
                                : p.datePaiement().toString()
                );

                row.createCell(7).setCellValue(
                        p.modePaiement() == null
                                ? ""
                                : p.modePaiement()
                );

                row.createCell(8).setCellValue(p.statut());

                totalDu += p.montantDu();
                totalPaye += p.montantPaye();
                totalReste += p.reste();
            }

            // Ligne des totaux
            int totalRowIndex = r;
            Row totalRow = sh.createRow(totalRowIndex);

            CellStyle totalStyle = wb.createCellStyle();
            Font totalFont = wb.createFont();
            totalFont.setBold(true);
            totalStyle.setFont(totalFont);

            Cell totalLabel = totalRow.createCell(2);
            totalLabel.setCellValue("TOTAUX");
            totalLabel.setCellStyle(totalStyle);

            Cell dueCell = totalRow.createCell(3);
            dueCell.setCellValue(totalDu);
            dueCell.setCellStyle(totalStyle);

            Cell paidCell = totalRow.createCell(4);
            paidCell.setCellValue(totalPaye);
            paidCell.setCellStyle(totalStyle);

            Cell remainingCell = totalRow.createCell(5);
            remainingCell.setCellValue(totalReste);
            remainingCell.setCellStyle(totalStyle);

            // Ajustement automatique des colonnes
            for (int i = 0; i < cols.length; i++) {
                sh.autoSizeColumn(i);
            }

            try (FileOutputStream out = new FileOutputStream(file)) {
                wb.write(out);
            }
        }
    }

    // ==========================================
    // EXPORTER LES APPRENANTS EN PDF
    // ==========================================

    public static void exportStudentsPdf(
            File file,
            List<Student> students
    ) throws Exception {

        PdfWriter writer = new PdfWriter(file);
        PdfDocument pdf = new PdfDocument(writer);
        Document doc = new Document(pdf);

        doc.add(
                new Paragraph("EduManager - Liste des apprenants")
        );

        for (Student s : students) {
            doc.add(
                    new Paragraph(
                            s.matricule()
                                    + " | "
                                    + s.prenom()
                                    + " "
                                    + s.nom()
                                    + " | "
                                    + s.email()
                                    + " | "
                                    + s.telephone()
                    )
            );
        }

        doc.close();
    }
}
