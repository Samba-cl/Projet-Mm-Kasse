package com.edumanage.ui;

import com.edumanage.dao.FormationDAO;
import com.edumanage.model.Formation;
import com.edumanage.model.User;
import com.edumanage.util.Alerts;
import javafx.beans.property.ReadOnlyDoubleWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import java.text.NumberFormat;
import java.util.Locale;

public class FormationView {
    private final Stage stage; private final User user;
    private final FormationDAO dao=new FormationDAO();
    private final TableView<Formation> table=new TableView<>();
    private final TextField search=new TextField();

    public FormationView(Stage stage, User user){this.stage=stage;this.user=user;}

    public Parent build() {
        Button add = new Button("+ Ajouter une formation");
        Button edit = new Button("Modifier");
        Button delete = new Button("Supprimer");
        delete.getStyleClass().add("catalog-danger");
        search.setPromptText("Rechercher une formation...");

        TableColumn<Formation, String> name = new TableColumn<>("Formation");
        name.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().nom()));
        name.setPrefWidth(225);
        name.getStyleClass().add("catalog-key-column");
        DataListLayout.format(name, value -> value, false);

        TableColumn<Formation, String> description = new TableColumn<>("Description");
        description.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().description()));
        description.setPrefWidth(390);
        DataListLayout.format(description, value -> value.isBlank() ? "—" : value, false);

        TableColumn<Formation, Number> duration = new TableColumn<>("Durée");
        duration.setCellValueFactory(cell -> new ReadOnlyDoubleWrapper(cell.getValue().dureeHeures()));
        duration.setMinWidth(95);
        duration.setPrefWidth(112);
        NumberFormat hours = NumberFormat.getNumberInstance(Locale.FRANCE);
        DataListLayout.format(duration, value -> hours.format(value) + " h", true);

        TableColumn<Formation, Number> price = new TableColumn<>("Prix");
        price.setCellValueFactory(cell -> new ReadOnlyDoubleWrapper(cell.getValue().prix()));
        price.setMinWidth(110);
        price.setPrefWidth(130);
        NumberFormat fcfa = NumberFormat.getIntegerInstance(Locale.FRANCE);
        DataListLayout.format(price, value -> value.doubleValue() <= 0 ? "À fixer" : fcfa.format(value) + " FCFA", true);

        TableColumn<Formation, String> capacity = new TableColumn<>("Capacité");
        capacity.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                cell.getValue().capacite() == null ? "Illimitée" : cell.getValue().capacite() + " places"));
        capacity.setMinWidth(95);
        capacity.setPrefWidth(112);
        DataListLayout.format(capacity, value -> value, true);

        table.getColumns().setAll(java.util.List.of(name, description, duration, price, capacity));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        search.textProperty().addListener((obs, oldValue, newValue) -> load());
        add.setOnAction(event -> openForm(null));
        edit.setOnAction(event -> editSelected());
        delete.setOnAction(event -> deleteSelected());
        table.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2 && !edit.isDisabled()) editSelected();
        });

        Parent root = DataListLayout.catalog(stage, user, "Formations", table, search, add, edit, delete);
        load();
        return root;
    }

    private void load() {
        try {
            table.getItems().setAll(dao.search(search.getText()));
            table.sort();
        } catch (Exception ex) {
            Alerts.error("Formations", ex.getMessage());
        }
    }

    private void openForm(Formation old){
        Dialog<ButtonType> d=InternalFormLayout.dialog(stage);
        d.setTitle(old==null?"Ajouter une formation":"Modifier une formation");
        ButtonType save=new ButtonType("Enregistrer",ButtonBar.ButtonData.OK_DONE);
        d.getDialogPane().getButtonTypes().addAll(save,ButtonType.CANCEL);

        TextField nom=new TextField(), duree=new TextField(), prix=new TextField(), capacite=new TextField();
        TextArea desc=new TextArea();
        nom.setPromptText("Ex : Développement Web"); duree.setPromptText("Ex : 240"); prix.setPromptText("Ex : 150000");
        capacite.setPromptText("Ex : 25 (vide = illimitée)");
        desc.setPromptText("Description de la formation"); desc.setPrefRowCount(4);

        if(old!=null){nom.setText(old.nom());desc.setText(old.description()==null?"":old.description());duree.setText(String.valueOf(old.dureeHeures()));if(old.prix()>0)prix.setText(String.valueOf(Math.round(old.prix())));if(old.capacite()!=null)capacite.setText(String.valueOf(old.capacite()));}

        GridPane g=InternalFormLayout.grid(); g.setHgap(10);g.setVgap(10);g.setPadding(new Insets(15));
        g.addRow(0,new Label("Nom *"),nom);g.addRow(1,new Label("Description"),desc);g.addRow(2,new Label("Durée (heures) *"),duree);g.addRow(3,new Label("Prix (FCFA) *"),prix);
        g.addRow(4,new Label("Capacité (places)"),capacite);
        d.getDialogPane().setContent(g);

        d.setResultConverter(bt->{
            if(bt!=save)return null;
            String n=nom.getText().trim(), ds=duree.getText().trim();
            if(n.isEmpty()){Alerts.error("Validation","Le nom est obligatoire.");return null;}
            double h;
            try{h=Double.parseDouble(ds.replace(',','.'));}catch(Exception ex){Alerts.error("Validation","La durée doit être un nombre.");return null;}
            if(h<=0){Alerts.error("Validation","La durée doit être supérieure à 0.");return null;}
            double px;
            try{px=Double.parseDouble(prix.getText().trim().replace(" ","").replace(',','.'));}catch(Exception ex){Alerts.error("Validation","Le prix doit être un nombre (en FCFA).");return null;}
            if(px<100){Alerts.error("Validation","Le prix de la formation doit être d'au moins 100 FCFA (minimum accepté par PayTech).");return null;}
            Integer cap=null;
            String cs=capacite.getText().trim().replace(" ","");
            if(!cs.isEmpty()){
                try{cap=Integer.parseInt(cs);}catch(Exception ex){Alerts.error("Validation","La capacité doit être un nombre entier de places.");return null;}
                if(cap<=0){Alerts.error("Validation","La capacité doit être supérieure à 0 (laissez vide pour une capacité illimitée).");return null;}
                if(old!=null){
                    try{
                        int occupees=dao.placesOccupees(old.id());
                        if(cap<occupees&&!Alerts.confirm("Capacité",
                                occupees+" place(s) sont déjà occupées dans cette formation, plus que la nouvelle capacité ("+cap+").\n"
                                +"Les candidats déjà acceptés sont conservés, mais aucune nouvelle candidature ne pourra être validée.\n\nContinuer ?"))return null;
                    }catch(Exception ex){Alerts.error("Formation",ex.getMessage());return null;}
                }
            }
            try{dao.save(new Formation(old==null?0:old.id(),n,desc.getText().trim(),h,px,cap));}
            catch(java.sql.SQLIntegrityConstraintViolationException ex){Alerts.error("Validation","Cette formation existe déjà.");}
            catch(Exception ex){Alerts.error("Formation",ex.getMessage());}
            return bt;
        });
        d.showAndWait(); load();
    }

    private void editSelected(){
        Formation f=table.getSelectionModel().getSelectedItem();
        if(f==null){Alerts.info("Formation","Sélectionnez une formation.");return;}
        openForm(f);
    }

    private void deleteSelected(){
        Formation f=table.getSelectionModel().getSelectedItem();
        if(f==null){Alerts.info("Formation","Sélectionnez une formation.");return;}
        if(!Alerts.confirm("Suppression","Supprimer « "+f.nom()+" » ?"))return;
        try{dao.delete(f.id());load();}
        catch(java.sql.SQLIntegrityConstraintViolationException ex){Alerts.error("Suppression","Cette formation est utilisée par une cohorte.");}
        catch(Exception ex){Alerts.error("Suppression",ex.getMessage());}
    }

}
