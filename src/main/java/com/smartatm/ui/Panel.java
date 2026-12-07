package com.smartatm.ui;

import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

/** Base class for every screen inside the dashboard. */
abstract class Panel extends VBox {

    protected final Session s;

    Panel(Session s) {
        super(18);
        this.s = s;
    }

    /** Called each time the customer opens this panel; refresh data and play entrance effects here. */
    void onShow() { }

    protected static VBox heading(String title, String subtitle) {
        Label description = Ui.label(subtitle, "sa-muted");
        description.setWrapText(true);
        return new VBox(4, Ui.label(title, "sa-title"), description);
    }
}
