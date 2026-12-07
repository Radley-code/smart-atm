package com.smartatm.ui;

import javafx.application.Application;

/**
 * Entry point. It is a separate class from SmartAtmApp on purpose: a main class that
 * extends Application makes the JVM insist on JavaFX being on the module path.
 */
public final class Launcher {

    private Launcher() { }

    public static void main(String[] args) {
        Application.launch(SmartAtmApp.class, args);
    }
}
