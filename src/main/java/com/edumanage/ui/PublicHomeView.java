package com.edumanage.ui;

import com.edumanage.dao.FormationDAO;
import com.edumanage.dao.FormationDAO.Programme;
import javafx.concurrent.Task;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.text.NumberFormat;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Page d'accueil publique affichée avant la connexion. */
public class PublicHomeView {
    private final Stage stage;
    private ScrollPane pageScroll;
    private HBox hero;
    private VBox formations;
    private VBox benefits;

    public PublicHomeView(Stage stage) {
        this.stage = stage;
    }

    public Parent build() {
        hero = hero();
        formations = formationsSection();
        benefits = benefitsSection();

        StackPane heroBand = band(hero, "home-hero-band");
        Region gradient = new Region();
        gradient.getStyleClass().add("home-hero-gradient");
        StackPane photo = new StackPane(gradient);
        photo.getStyleClass().add("home-hero-photo");
        photo.setMouseTransparent(true);
        photo.maxWidthProperty().bind(heroBand.widthProperty().multiply(0.45));
        StackPane.setAlignment(photo, Pos.CENTER_RIGHT);
        heroBand.getChildren().add(0, photo);

        VBox content = new VBox(heroBand, band(formations, "home-catalog-band"),
                band(benefits, "home-benefits-band"), band(footer(), "home-footer-band"));

        pageScroll = new ScrollPane(content);
        pageScroll.getStyleClass().add("home-scroll");
        pageScroll.setFitToWidth(true);
        pageScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        pageScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);

        BorderPane page = new BorderPane(pageScroll);
        page.getStyleClass().add("public-home");
        page.getStylesheets().add(PublicHomeView.class.getResource("/styles/public-home.css").toExternalForm());
        page.setTop(band(header(), "home-header-band"));
        return page;
    }

    private StackPane band(Region content, String styleClass) {
        content.setMaxWidth(1280);
        StackPane band = new StackPane(content);
        band.getStyleClass().add(styleClass);
        return band;
    }

    private HBox header() {
        HBox brand = new HBox(12, icon("E", "home-brand-icon"), label(AppBrand.NAME, "home-brand-name"));
        brand.setAlignment(Pos.CENTER_LEFT);

        HBox navigation = new HBox(4,
                button("Accueil", "home-text-button", () -> scrollTo(hero)),
                button("Formations", "home-text-button", () -> scrollTo(formations)),
                button("À propos", "home-text-button", () -> scrollTo(benefits)),
                button("Contact", "home-text-button", this::showContactMessage));
        navigation.setAlignment(Pos.CENTER);

        HBox header = new HBox(16, brand, spacer(), navigation, spacer(),
                button("Se connecter", "home-outline-button", this::showLogin));
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("home-header");
        return header;
    }

    private HBox hero() {
        Label title = label("Construisez votre avenir", "home-hero-title");
        Label description = label("Développez vos compétences avec des formations pratiques et préparez-vous aux métiers de demain.", "home-hero-description");
        description.setMaxWidth(510);

        FlowPane actions = new FlowPane(12, 10,
                button("Découvrir les formations  ↓", "home-filled-button", () -> scrollTo(formations)),
                button("Candidater", "home-outline-button", this::showCandidature));
        actions.setAlignment(Pos.CENTER_LEFT);

        VBox copy = new VBox(14, label("CENTRE DE FORMATION", "home-eyebrow"), title, description, actions);
        VBox.setMargin(actions, new Insets(10, 0, 0, 0));
        copy.setAlignment(Pos.CENTER_LEFT);
        copy.setMinWidth(0);
        HBox.setHgrow(copy, Priority.ALWAYS);

        HBox section = new HBox(copy);
        copy.maxWidthProperty().bind(section.widthProperty().multiply(0.58));
        section.setAlignment(Pos.CENTER_LEFT);
        section.getStyleClass().add("home-hero");
        return section;
    }

    private VBox formationsSection() {
        GridPane cards = cardGrid(Arrays.stream(PublicTrainingDomain.values())
                .filter(domain -> domain != PublicTrainingDomain.AUTRES)
                .map(this::domainCard)
                .toArray(Button[]::new));

        VBox section = new VBox(10, label("Nos formations", "home-section-title"),
                label("Choisissez un domaine pour découvrir les parcours et leurs modules.", "home-description"),
                cards);
        VBox.setMargin(cards, new Insets(12, 0, 0, 0));
        section.getStyleClass().add("home-section");
        return section;
    }

    private Button domainCard(PublicTrainingDomain domain) {
        VBox content = new VBox(8,
                icon(domain.icon, "home-icon-" + domain.color),
                label(domain.title, "home-card-title"),
                label(domain.description, "home-card-description"),
                label("Voir les parcours  →", "home-category-link"));
        Button button = button("", "home-category", () -> showDomain(domain));
        button.setGraphic(content);
        button.setAccessibleText("Voir les parcours : " + domain.title);
        button.setAlignment(Pos.TOP_LEFT);
        button.setMinWidth(0);
        button.setPrefHeight(182);
        button.setMaxSize(Double.MAX_VALUE, Region.USE_PREF_SIZE);
        return button;
    }

    private void showDomain(PublicTrainingDomain domain) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(stage);
        dialog.setTitle(domain.title + " · " + AppBrand.NAME);
        DialogPane pane = dialog.getDialogPane();
        pane.getStyleClass().addAll("public-home", "home-catalog-dialog");
        pane.getStylesheets().add(PublicHomeView.class.getResource("/styles/public-home.css").toExternalForm());
        pane.setPrefWidth(650);
        VBox heading = new VBox(6, label(domain.title, "home-dialog-title"),
                label(domain.description, "home-description"));
        heading.getStyleClass().add("home-dialog-heading");
        pane.setHeader(heading);
        pane.getButtonTypes().add(ButtonType.CLOSE);
        pane.lookupButton(ButtonType.CLOSE).getStyleClass().addAll("home-button", "home-filled-button");

        VBox programmes = new VBox(12, label("Chargement des formations du centre…", "home-description"));
        programmes.getStyleClass().add("home-dialog-programmes");
        ScrollPane scroll = new ScrollPane(programmes);
        scroll.getStyleClass().add("home-scroll");
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setPrefViewportHeight(365);
        pane.setContent(scroll);

        Task<List<Programme>> load = new Task<>() {
            @Override
            protected List<Programme> call() throws Exception {
                return new FormationDAO().programmes().stream()
                        .filter(programme -> PublicTrainingDomain.forTitle(programme.formation().nom()) == domain)
                        .toList();
            }
        };
        load.setOnSucceeded(event -> showProgrammes(programmes, domain, load.getValue(), true));
        load.setOnFailed(event -> showProgrammes(programmes, domain, List.of(), false));
        dialog.setOnHidden(event -> load.cancel());
        dialog.show();

        Thread worker = new Thread(load, "catalogue-formations");
        worker.setDaemon(true);
        worker.start();
    }

    private void showProgrammes(VBox container, PublicTrainingDomain domain, List<Programme> programmes,
                                boolean catalogueAvailable) {
        container.getChildren().clear();
        if (!programmes.isEmpty()) {
            NumberFormat hours = NumberFormat.getNumberInstance(Locale.FRANCE);
            for (Programme programme : programmes) {
                var formation = programme.formation();
                String duration = formation.dureeHeures() > 0 ? hours.format(formation.dureeHeures()) + " h" : "";
                boolean hasModules = !programme.modules().isEmpty();
                List<String> modules = hasModules ? programme.modules() : domain.exampleModules(formation.nom());
                container.getChildren().add(programmeCard(formation.nom(), formation.description(), duration,
                        hasModules ? "Modules" : "Exemples de modules", modules));
            }
            return;
        }

        if (!catalogueAvailable) {
            container.getChildren().add(label("Le catalogue du centre est indisponible pour le moment.", "home-description"));
        } else if (domain.examples.isEmpty()) {
            container.getChildren().add(label("Aucune autre formation n’est renseignée.", "home-description"));
        }
        if (!domain.examples.isEmpty()) {
            container.getChildren().add(label("Exemples de parcours", "home-dialog-modules"));
            for (PublicTrainingDomain.Exemple example : domain.examples) {
                container.getChildren().add(programmeCard(example.title(), example.description(), "", "Modules", example.modules()));
            }
        }
    }

    private VBox programmeCard(String title, String description, String duration, String moduleHeading, List<String> modules) {
        VBox card = new VBox(8, label(title, "home-card-title"));
        card.getStyleClass().addAll("home-card", "home-programme");
        if (!duration.isEmpty()) {
            card.getChildren().add(label(duration, "home-programme-duration"));
        }
        if (description != null && !description.isBlank()) {
            card.getChildren().add(label(description, "home-card-description"));
        }
        if (modules.isEmpty()) {
            card.getChildren().add(label("Modules non renseignés.", "home-card-description"));
        } else {
            VBox list = new VBox(4);
            for (String module : modules) {
                list.getChildren().add(label("•  " + module, "home-card-description"));
            }
            card.getChildren().addAll(label(moduleHeading, "home-dialog-modules"), list);
        }
        return card;
    }

    private VBox benefitsSection() {
        GridPane cards = cardGrid(
                card("✓", "home-icon-indigo", "Suivi pédagogique", "Suivez les cours, les notes et les présences."),
                card("✓", "home-icon-indigo", "Équipe encadrante", "Facilitez la coordination entre apprenants et formateurs."),
                card("✓", "home-icon-indigo", "Espace personnel", "Retrouvez les informations utiles depuis votre espace."));

        VBox section = new VBox(10, label("Un accompagnement à chaque étape", "home-section-title"), cards);
        VBox.setMargin(cards, new Insets(12, 0, 0, 0));
        section.getStyleClass().add("home-section");
        return section;
    }

    private GridPane cardGrid(Region... cards) {
        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(16);
        for (int column = 0; column < 3; column++) {
            ColumnConstraints width = new ColumnConstraints();
            width.setPercentWidth(100.0 / 3);
            grid.getColumnConstraints().add(width);
        }
        for (int index = 0; index < cards.length; index++) {
            grid.add(cards[index], index % 3, index / 3);
        }
        return grid;
    }

    private VBox card(String symbol, String iconStyle, String title, String description) {
        VBox card = new VBox(10, icon(symbol, iconStyle), label(title, "home-card-title"),
                label(description, "home-card-description"));
        card.getStyleClass().add("home-card");
        card.setMinWidth(0);
        return card;
    }

    private HBox footer() {
        HBox footer = new HBox(12,
                label("© " + AppBrand.NAME + " · Plateforme de gestion et de formation", "home-footer-text"),
                spacer(), button("Connexion", "home-text-button", this::showLogin));
        footer.setAlignment(Pos.CENTER_LEFT);
        footer.getStyleClass().add("home-footer");
        return footer;
    }

    private Label label(String text, String styleClass) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.getStyleClass().add(styleClass);
        return label;
    }

    private Label icon(String symbol, String styleClass) {
        Label icon = new Label(symbol);
        icon.setAlignment(Pos.CENTER);
        icon.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        icon.getStyleClass().addAll("home-icon", styleClass);
        return icon;
    }

    private Button button(String text, String styleClass, Runnable action) {
        Button button = new Button(text);
        button.getStyleClass().addAll("home-button", styleClass);
        button.setOnAction(event -> action.run());
        return button;
    }

    private Region spacer() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return spacer;
    }

    private void scrollTo(Node section) {
        Node content = pageScroll.getContent();
        double scrollableHeight = content.getLayoutBounds().getHeight() - pageScroll.getViewportBounds().getHeight();
        if (scrollableHeight <= 0) {
            return;
        }

        Bounds sectionBounds = content.sceneToLocal(section.localToScene(section.getLayoutBounds()));
        double offset = Math.max(0, Math.min(1, sectionBounds.getMinY() / scrollableHeight));
        pageScroll.setVvalue(pageScroll.getVmin() + offset * (pageScroll.getVmax() - pageScroll.getVmin()));
    }

    private void showCandidature() {
        stage.getScene().setRoot(new CandidaturePublicView(stage).build());
        stage.setTitle(AppBrand.NAME + " - Candidature");
    }

    private void showLogin() {
        stage.getScene().setRoot(new LoginView(stage).build());
        stage.setTitle(AppBrand.NAME + " - Connexion");
    }

    /**
     * Coordonnées du centre : celles saisies par l'administrateur (« Coordonnées du centre »),
     * sinon celles du fichier contact.properties (UTF-8).
     */
    private void showContactMessage() {
        java.util.Properties contact = new java.util.Properties();
        try (var in = PublicHomeView.class.getResourceAsStream("/contact.properties")) {
            if (in != null) {
                contact.load(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
            }
        } catch (Exception ignored) {
            // Fichier absent ou illisible : on affiche le message par défaut ci-dessous.
        }
        try {
            var enBase = new com.edumanage.dao.ParametreDAO().all();
            boolean saisiParAdmin = enBase.keySet().stream().anyMatch(k -> k.startsWith("contact."));
            if (saisiParAdmin) {
                contact.clear();
                enBase.forEach((cle, v) -> {
                    if (cle.startsWith("contact.") && v != null) contact.setProperty(cle.substring("contact.".length()), v);
                });
            }
        } catch (Exception ignored) {
            // Base indisponible : on garde les coordonnées du fichier.
        }

        java.util.List<String> lignes = new java.util.ArrayList<>();
        // Téléphones : telephone.1, telephone.2, … (autant que renseignés)
        for (int i = 1; i <= 20; i++) {
            String tel = valeur(contact, "telephone." + i);
            if (tel != null) lignes.add("Téléphone : " + tel);
        }
        String email = valeur(contact, "email");
        if (email != null) lignes.add("E-mail : " + email);
        String adresse = valeur(contact, "adresse");
        if (adresse != null) lignes.add("Adresse : " + adresse);
        String horaires = valeur(contact, "horaires");
        if (horaires != null) lignes.add("Horaires : " + horaires);

        MaterialDialog.builder(MaterialDialog.Kind.INFO, "Contactez votre centre de formation")
                .owner(stage)
                .symbol("✉")
                .message(lignes.isEmpty()
                        ? "Les coordonnées du centre ne sont pas encore renseignées."
                        : "Notre équipe est à votre écoute :")
                .items(lignes)
                .show();
    }

    private static String valeur(java.util.Properties props, String cle) {
        String v = props.getProperty(cle);
        return v == null || v.isBlank() ? null : v.trim();
    }
}
