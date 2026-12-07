package com.edumanage.ui;

import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;

/** Habillage commun des formulaires de gestion. */
public final class InternalFormLayout {
    private static final String STYLESHEET =
            InternalFormLayout.class.getResource("/styles/internal-forms.css").toExternalForm();

    private InternalFormLayout() {}

    public static void install(Stage stage) {
        stage.sceneProperty().addListener((obs, previous, scene) -> {
            if (scene != null && !scene.getStylesheets().contains(STYLESHEET)) {
                scene.getStylesheets().add(STYLESHEET);
            }
        });
    }

    static <T> Dialog<T> dialog(Stage owner) {
        return configure(owner, new Dialog<>());
    }

    static TextInputDialog textInput(Stage owner) {
        return configure(owner, new TextInputDialog());
    }

    private static <D extends Dialog<?>> D configure(Stage owner, D dialog) {
        dialog.initOwner(owner);
        dialog.setResizable(true);
        DialogPane pane = dialog.getDialogPane();
        pane.getStyleClass().add("internal-dialog");
        pane.getStylesheets().addAll(DataListLayout.STYLESHEET, STYLESHEET);
        pane.setPrefWidth(550);
        dialog.setOnShowing(event -> {
            if (pane.getHeader() == null && (dialog.getHeaderText() == null || dialog.getHeaderText().isBlank())) {
                dialog.setHeaderText(dialog.getTitle());
            }
        });
        return dialog;
    }

    static GridPane grid() {
        GridPane grid = new GridPane();
        grid.getStyleClass().add("internal-form-grid");
        ColumnConstraints labels = new ColumnConstraints();
        labels.setPercentWidth(35);
        ColumnConstraints fields = new ColumnConstraints();
        fields.setPercentWidth(65);
        grid.getColumnConstraints().addAll(labels, fields);
        return grid;
    }
}
