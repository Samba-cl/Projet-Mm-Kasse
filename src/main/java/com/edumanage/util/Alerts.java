package com.edumanage.util;

import com.edumanage.ui.MaterialDialog;

/** Alertes de l'application, affichées dans le style Material (voir {@link MaterialDialog}). */
public final class Alerts {
    private Alerts() {}

    public static void info(String title, String msg) {
        MaterialDialog.info(title, msg);
    }

    public static void error(String title, String msg) {
        MaterialDialog.error(title, msg);
    }

    public static boolean confirm(String title, String msg) {
        return MaterialDialog.confirm(title, msg);
    }
}
