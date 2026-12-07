package com.edumanage.ui;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

enum PublicTrainingDomain {
    NUMERIQUE("Informatique et numérique", "Développement, réseaux et données.", "⌨", "indigo",
            "informatique|numerique|web|java|python|reseau|reseaux|bureautique|base de donnees|bases de donnees|cybersecurite|logiciel|programmation|developpement logiciel|data",
            example("Développement web", "Créer et publier des sites et applications web.",
                    "HTML et CSS", "JavaScript", "PHP", "Publication d’un site"),
            example("Java", "Développer des applications en Java.",
                    "Programmation orientée objet", "JavaFX", "Accès aux données avec JDBC"),
            example("Réseau", "Installer et entretenir un réseau local.",
                    "Adressage IP", "Configuration des équipements", "Maintenance du réseau"),
            example("Base de données", "Structurer des données et les interroger.",
                    "Modélisation des données", "Requêtes SQL", "Administration MySQL et sauvegarde")),
    GESTION("Gestion et comptabilité", "Comptabilité, administration et gestion de projet.", "∑", "mint",
            "gestion|comptabilite|finance|finances|audit|banque|paie|ressources humaines|administration|secretariat|entrepreneuriat",
            example("Comptabilité générale", "Enregistrer les opérations et préparer les états financiers.",
                    "Écritures comptables", "Journal et grand livre", "Bilan et compte de résultat"),
            example("Gestion de projet", "Planifier le travail d’une équipe et suivre l’avancement.",
                    "Cadrage d’un projet", "Planification et budget", "Suivi des risques et des résultats")),
    COMMERCE("Commerce et communication", "Vente, relation client et marketing.", "↗", "rose",
            "commerce|commercial|vente|marketing|communication|publicite|negociation|relation client|distribution",
            example("Marketing et vente", "Construire une offre et la présenter au bon public.",
                    "Étude de marché", "Communication commerciale", "Techniques de vente", "Relation client")),
    LANGUES("Langues", "Expression orale et écrite en contexte professionnel.", "A", "indigo",
            "langue|langues|anglais|francais|espagnol|allemand|arabe|portugais|italien|wolof|traduction",
            example("Anglais professionnel", "Utiliser l’anglais dans des échanges de travail courants.",
                    "Conversation", "Vocabulaire professionnel", "Courriels et présentations")),
    TECHNIQUE("Métiers techniques", "Bâtiment, maintenance et production.", "⚙", "rose",
            "electricite|mecanique|maintenance|batiment|plomberie|soudure|menuiserie|electrotechnique|automatisme|industrie|production|genie civil",
            example("Électricité du bâtiment", "Découvrir les bases d’une installation électrique.",
                    "Lecture de schémas", "Équipements électriques", "Montage et vérification encadrés")),
    SERVICES("Santé et services", "Accompagnement, accueil et services à la personne.", "✚", "mint",
            "sante|service|services|accompagnement|social|sociale|soins|hygiene|accueil|hotellerie|restauration|tourisme|petite enfance",
            example("Accompagnement à la personne", "Développer les compétences relationnelles utiles à l’accompagnement.",
                    "Communication et écoute", "Accompagnement au quotidien", "Hygiène et prévention"),
            example("Accueil et relation usager", "Accueillir, renseigner et orienter les usagers.",
                    "Techniques d’accueil", "Gestion des demandes", "Communication professionnelle")),
    AUTRES("Autres formations", "Parcours du centre qui ne figurent pas dans les domaines ci-dessus.",
            "", "indigo", "");

    record Exemple(String title, String description, List<String> modules) {}

    final String title;
    final String description;
    final String icon;
    final String color;
    final List<Exemple> examples;
    private final List<String> keywords;

    PublicTrainingDomain(String title, String description, String icon, String color,
                         String keywords, Exemple... examples) {
        this.title = title;
        this.description = description;
        this.icon = icon;
        this.color = color;
        this.examples = List.of(examples);
        this.keywords = keywords.isEmpty() ? List.of() : List.of(keywords.split("\\|"));
    }

    static PublicTrainingDomain forTitle(String title) {
        String normalized = " " + normalize(title) + " ";
        return Arrays.stream(values())
                .filter(domain -> domain.keywords.stream().anyMatch(keyword -> normalized.contains(" " + keyword + " ")))
                .findFirst().orElse(AUTRES);
    }

    List<String> exampleModules(String title) {
        String normalized = normalize(title);
        return examples.stream()
                .filter(example -> normalize(example.title()).equals(normalized))
                .findFirst().map(Exemple::modules).orElse(List.of());
    }

    private static String normalize(String text) {
        return Normalizer.normalize(text == null ? "" : text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").strip();
    }

    private static Exemple example(String title, String description, String... modules) {
        return new Exemple(title, description, List.of(modules));
    }
}
