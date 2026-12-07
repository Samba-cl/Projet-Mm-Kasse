package com.edumanage.ui;

import com.edumanage.model.User;
import javafx.beans.binding.Bindings;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.util.function.Function;

/** Style commun des listes et mise en page des catalogues. */
public final class DataListLayout {
    static final String STYLESHEET = DataListLayout.class.getResource("/styles/data-lists.css").toExternalForm();

    private DataListLayout() {}

    public static void install(Stage stage) {
        stage.sceneProperty().addListener((obs, previous, scene) -> {
            if (scene != null && !scene.getStylesheets().contains(STYLESHEET)) {
                scene.getStylesheets().add(STYLESHEET);
            }
        });
    }

    static VBox catalog(Stage stage, User user, String name, TableView<?> table, TextField search,
                        Button add, Button... rowActions) {
        VBox root = new VBox(16);
        root.getStyleClass().add("catalog-page");
        if (!DashboardNavigation.hasWorkspace(stage)) {
            Button back = new Button("← Retour au tableau de bord");
            back.setOnAction(event -> DashboardNavigation.showHome(stage, user));
            root.getChildren().add(back);
        }

        Label title = new Label(name);
        title.getStyleClass().add("catalog-title");
        HBox header = new HBox(12, title);
        header.setAlignment(Pos.CENTER_LEFT);

        // Même disposition que les autres pages : Recherche · Ajouter · actions, sur une ligne.
        ActionButtons.primary(add);
        search.setPrefWidth(220);
        HBox.setHgrow(search, Priority.ALWAYS);
        HBox toolbar = new HBox(10, search, add);
        toolbar.getStyleClass().add("catalog-toolbar");
        toolbar.setAlignment(Pos.CENTER_LEFT);
        for (Button action : rowActions) {
            action.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
            toolbar.getChildren().add(action);
        }

        Label empty = new Label();
        empty.textProperty().bind(Bindings.when(search.textProperty().isEmpty())
                .then("Aucun élément enregistré")
                .otherwise("Aucun résultat pour cette recherche"));
        table.setPlaceholder(empty);
        table.setMinHeight(160);

        Label count = new Label();
        count.getStyleClass().add("catalog-count");
        count.textProperty().bind(Bindings.createStringBinding(() -> {
            int size = table.getItems().size();
            return size + (size == 1 ? " résultat" : " résultats");
        }, table.getItems()));

        VBox surface = new VBox(toolbar, table, count);
        surface.getStyleClass().add("catalog-surface");
        VBox.setVgrow(table, Priority.ALWAYS);
        VBox.setVgrow(surface, Priority.ALWAYS);
        root.getChildren().addAll(header, surface);
        return root;
    }

    static <S, T> void format(TableColumn<S, T> column, Function<T, String> format, boolean badge) {
        column.setCellFactory(ignored -> new TableCell<>() {
            private final Label chip = badge ? new Label() : null;
            private final Tooltip fullText = new Tooltip();
            {
                if (chip != null) chip.getStyleClass().add("catalog-chip");
            }

            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                String value = empty || item == null ? null : format.apply(item);
                setText(badge ? null : value);
                if (chip != null) {
                    chip.setText(value);
                    setGraphic(value == null ? null : chip);
                    setAccessibleText(value);
                }
                fullText.setText(value);
                setTooltip(value == null ? null : fullText);
            }
        });
    }
}
