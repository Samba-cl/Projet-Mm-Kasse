package com.edumanage.ui;

import com.edumanage.config.Database;
import com.edumanage.dao.CohortDAO;
import com.edumanage.dao.SessionDAO;
import com.edumanage.model.Cohort;
import com.edumanage.model.Session;
import com.edumanage.model.User;
import com.edumanage.util.Alerts;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import java.sql.*;
import java.time.*;

public class SessionView {
 private final Stage stage; private final User user; private final SessionDAO dao=new SessionDAO(); private final CohortDAO cohortDAO=new CohortDAO();
 private final TableView<Row> table=new TableView<>(); private final TextField search=new TextField();
 public SessionView(Stage stage,User user){this.stage=stage;this.user=user;}
 public Parent build(){
  VBox root=new VBox(12);root.setPadding(new Insets(15));root.setStyle("-fx-background-color:#fcfbff;");
  HBox h=new HBox(10);Button back=new Button("← Retour au tableau de bord");back.setOnAction(e->dashboard());
  Label title=new Label("Gestion des sessions");title.setStyle("-fx-font-size:22px;-fx-font-weight:bold;");
  h.setAlignment(javafx.geometry.Pos.CENTER_LEFT);h.getChildren().addAll(back,title);
  // Même disposition que les autres pages : Recherche · Ajouter · Modifier · Supprimer, alignés sur une ligne.
  Button add=ActionButtons.primary(new Button("+  Ajouter une session"));add.setOnAction(e->form(null));
  search.setPromptText("Rechercher par sujet ou description...");
  Button edit=ActionButtons.edit(new Button("✎  Modifier")),del=ActionButtons.danger(new Button("✕  Supprimer"));
  HBox bar=new HBox(10,search,add,edit,del);bar.setAlignment(javafx.geometry.Pos.CENTER_LEFT);HBox.setHgrow(search,Priority.ALWAYS);
  table.getColumns().addAll(col("Date",Row::date),col("Début",Row::debut),col("Fin",Row::fin),col("Cohorte",Row::cohorte),col("Sujet",Row::sujet),col("Description",Row::description));
  table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);table.setPlaceholder(new Label("Aucune session enregistrée"));
  search.textProperty().addListener((a,b,c)->load());edit.setOnAction(e->edit());del.setOnAction(e->delete());table.setOnMouseClicked(e->{if(e.getClickCount()==2)edit();});
  load();root.getChildren().addAll(h,bar,table);VBox.setVgrow(table,Priority.ALWAYS);return root;
 }
 private TableColumn<Row,String> col(String t,java.util.function.Function<Row,String> f){TableColumn<Row,String> c=new TableColumn<>(t);c.setCellValueFactory(x->new javafx.beans.property.SimpleStringProperty(f.apply(x.getValue())));return c;}
 private void load(){try{var rows=FXCollections.<Row>observableArrayList();for(Session s:dao.search(search.getText()))rows.add(new Row(s.id(),s.cohortId(),s.dateSession().toString(),s.heureDebut().toString(),s.heureFin().toString(),cohortName(s.cohortId()),s.sujet(),s.description()==null?"":s.description()));table.setItems(rows);}catch(Exception e){Alerts.error("Sessions",e.getMessage());}}
 private String cohortName(int id)throws Exception{try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement("SELECT nom FROM cohortes WHERE id=?")){p.setInt(1,id);try(ResultSet r=p.executeQuery()){return r.next()?r.getString(1):"Cohorte inconnue";}}}
 private void form(Row old){
  Dialog<ButtonType>d=InternalFormLayout.dialog(stage);d.setTitle(old==null?"Ajouter une session":"Modifier une session");ButtonType save=new ButtonType("Enregistrer",ButtonBar.ButtonData.OK_DONE);d.getDialogPane().getButtonTypes().addAll(save,ButtonType.CANCEL);
  ComboBox<Cohort> cohort=new ComboBox<>();DatePicker date=new DatePicker();TextField debut=new TextField(),fin=new TextField(),sujet=new TextField();TextArea desc=new TextArea();
  debut.setPromptText("HH:mm");fin.setPromptText("HH:mm");sujet.setPromptText("Ex : Introduction à Java");desc.setPromptText("Contenu de la session");desc.setPrefRowCount(3);
  try{cohort.setItems(FXCollections.observableArrayList(cohortDAO.search("")));}catch(Exception e){Alerts.error("Chargement",e.getMessage());return;}
  if(cohort.getItems().isEmpty()){Alerts.error("Sessions","Aucune cohorte n'existe encore.");return;}
  if(old!=null){cohort.getItems().stream().filter(c->c.id()==old.cohortId()).findFirst().ifPresent(cohort::setValue);date.setValue(LocalDate.parse(old.date()));debut.setText(old.debut());fin.setText(old.fin());sujet.setText(old.sujet());desc.setText(old.description());}
  GridPane g=InternalFormLayout.grid();g.setHgap(10);g.setVgap(10);g.setPadding(new Insets(15));g.addRow(0,new Label("Cohorte *"),cohort);g.addRow(1,new Label("Date *"),date);g.addRow(2,new Label("Heure début *"),debut);g.addRow(3,new Label("Heure fin *"),fin);g.addRow(4,new Label("Sujet *"),sujet);g.addRow(5,new Label("Description"),desc);d.getDialogPane().setContent(g);
  d.setResultConverter(b->{if(b!=save)return null;if(cohort.getValue()==null||date.getValue()==null){Alerts.error("Validation","La cohorte et la date sont obligatoires.");return null;}LocalTime st,en;try{st=LocalTime.parse(debut.getText().trim());en=LocalTime.parse(fin.getText().trim());}catch(Exception e){Alerts.error("Validation","Les heures doivent être au format HH:mm.");return null;}if(!en.isAfter(st)){Alerts.error("Validation","L'heure de fin doit être après l'heure de début.");return null;}if(sujet.getText().trim().isEmpty()){Alerts.error("Validation","Le sujet est obligatoire.");return null;}try{dao.save(new Session(old==null?0:old.id(),cohort.getValue().id(),date.getValue(),st,en,sujet.getText().trim(),desc.getText().trim()));}catch(Exception e){Alerts.error("Session",e.getMessage());return null;}return b;});d.showAndWait();load();
 }
 private void edit(){Row r=table.getSelectionModel().getSelectedItem();if(r==null){Alerts.info("Session","Sélectionnez une session.");return;}form(r);}
 private void delete(){Row r=table.getSelectionModel().getSelectedItem();if(r==null){Alerts.info("Session","Sélectionnez une session.");return;}if(!Alerts.confirm("Suppression","Supprimer « "+r.sujet()+" » ?"))return;try{dao.delete(r.id());load();}catch(Exception e){Alerts.error("Suppression",e.getMessage());}}
 private void dashboard(){DashboardNavigation.showHome(stage, user);}
 public record Row(int id,int cohortId,String date,String debut,String fin,String cohorte,String sujet,String description){}
}
