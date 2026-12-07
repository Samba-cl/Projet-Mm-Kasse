package com.edumanage.ui;

import com.edumanage.model.Cohort;
import com.edumanage.model.User;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.util.Locale;
import java.util.function.Consumer;

/** Centralise le retour vers le tableau de bord correspondant au rôle connecté. */
public final class DashboardNavigation {
    private DashboardNavigation() {}

    private record Workspace(Runnable dashboard, Runnable cohorts, Consumer<Cohort> cohortDetails) {}

    static void registerWorkspace(Parent root, Runnable dashboard) {
        registerWorkspace(root, dashboard, null, null);
    }

    static void registerWorkspace(Parent root, Runnable dashboard, Runnable cohorts, Consumer<Cohort> cohortDetails) {
        root.getProperties().put(Workspace.class, new Workspace(dashboard, cohorts, cohortDetails));
    }

    static boolean hasWorkspace(Stage stage) {
        return workspace(stage) != null;
    }

    private static Workspace workspace(Stage stage) {
        Scene scene = stage.getScene();
        return scene == null ? null : (Workspace) scene.getRoot().getProperties().get(Workspace.class);
    }

    public static Parent home(Stage stage, User user) {
        String role = user == null || user.role() == null
                ? "" : user.role().trim().toUpperCase(Locale.ROOT);
        if ("GESTIONNAIRE_INSCRIPTIONS".equals(role) || "DIRECTEUR_PEDAGOGIQUE".equals(role)) {
            return new GestionnaireInscriptionsDashboardView(stage, user).build();
        }
        if ("COMPTABLE".equals(role)) {
            return new ComptableDashboardView(stage, user).build();
        }
        if ("FORMATEUR".equals(role)) {
            return new FormateurDashboardView(stage, user).build();
        }
        if ("APPRENANT".equals(role)) {
            return new ApprenantDashboardView(stage, user).build();
        }
        return new DashboardView(stage, user).build();
    }

    public static void showHome(Stage stage, User user) {
        Workspace workspace = workspace(stage);
        if (workspace != null) {
            workspace.dashboard().run();
            return;
        }
        stage.setScene(new Scene(home(stage, user), 1200, 750));
    }

    static void showCohorts(Stage stage, User user) {
        Workspace workspace = workspace(stage);
        if (workspace != null && workspace.cohorts() != null) {
            workspace.cohorts().run();
        } else {
            stage.setScene(new Scene(new CohortView(stage, user).build(), 1200, 750));
        }
    }

    static void showCohortDetails(Stage stage, User user, Cohort cohort) {
        Workspace workspace = workspace(stage);
        if (workspace != null && workspace.cohortDetails() != null) {
            workspace.cohortDetails().accept(cohort);
        } else {
            stage.setScene(new Scene(new CohortDetailsView(stage, user, cohort).build(), 1200, 750));
        }
    }
}
