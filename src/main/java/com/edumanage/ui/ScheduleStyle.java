package com.edumanage.ui;

import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

final class ScheduleStyle {
    private static final DateTimeFormatter DAY_DATE = DateTimeFormatter.ofPattern("d MMM", Locale.FRENCH);
    private static final DateTimeFormatter WEEK_DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.FRENCH);

    private ScheduleStyle() {}

    static void install(Region root) {
        root.getStyleClass().add("schedule-view");
        root.getStylesheets().add(ScheduleStyle.class.getResource("/styles/schedule.css").toExternalForm());
    }

    static VBox header(Button back, String title, String subtitle) {
        Label description = label(subtitle, "schedule-muted");
        description.setWrapText(true);
        VBox header = new VBox(7, back, label(title, "schedule-title"), description);
        header.getStyleClass().add("schedule-heading");
        return header;
    }

    static FlowPane toolbar() {
        FlowPane bar = new FlowPane(8, 8);
        bar.getStyleClass().add("schedule-toolbar");
        return bar;
    }

    static Button button(String text, Runnable action) {
        Button button = new Button(text);
        button.getStyleClass().add("schedule-button");
        button.setOnAction(e -> action.run());
        return button;
    }

    static VBox dayHeader(String dayName, LocalDate date) {
        VBox header = new VBox(4, label(dayName, "schedule-day-name"), label(date.format(DAY_DATE), "schedule-day-date"));
        header.getStyleClass().add("schedule-day-header");
        if (date.equals(LocalDate.now())) {
            header.getStyleClass().add("schedule-day-current");
            header.getChildren().add(label("Aujourd’hui", "schedule-today-marker"));
        }
        return header;
    }

    static Label label(String text, String styleClass) {
        Label label = new Label(text);
        label.getStyleClass().add(styleClass);
        return label;
    }

    static String weekRange(LocalDate monday) {
        LocalDate saturday = monday.plusDays(5);
        return "Du " + monday.format(monday.getYear() == saturday.getYear() ? DAY_DATE : WEEK_DATE)
                + " au " + saturday.format(WEEK_DATE);
    }
}
