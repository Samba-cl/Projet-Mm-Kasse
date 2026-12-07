package com.edumanage;

import com.edumanage.config.AppConfig;
import com.edumanage.ui.AppBrand;
import com.edumanage.ui.DataListLayout;
import com.edumanage.ui.InternalFormLayout;
import com.edumanage.ui.PublicHomeView;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class Main extends Application {
    @Override
    public void start(Stage stage) {
        AppConfig.init();
        PublicHomeView home = new PublicHomeView(stage);
        Scene scene = new Scene(home.build(), 1200, 780);
        DataListLayout.install(stage);
        InternalFormLayout.install(stage);
        stage.setTitle(AppBrand.NAME + " - Centre de formation");
        stage.setScene(scene);
        stage.setMinWidth(900);
        stage.setMinHeight(650);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
