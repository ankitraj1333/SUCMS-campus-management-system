package com.sucms.ui;

import com.sucms.model.Role;
import com.sucms.model.User;
import com.sucms.service.CampusSystem;
import javafx.scene.Node;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;

/**
 * Base class for each functional screen (tab) of the dashboard.
 * Subclasses build their controls in build() and reload data in refresh().
 * GUI classes only collect input and display results: all business rules are
 * in the service classes.
 */
public abstract class ModuleView {

    protected final CampusSystem system;
    protected final User user;
    private Tab tab;

    protected ModuleView(CampusSystem system, User user) {
        this.system = system;
        this.user = user;
    }

    public abstract String getTitle();

    protected abstract Node build();

    /** Reloads the data shown on this screen from the services. */
    public abstract void refresh();

    public Tab getTab() {
        if (tab == null) {
            tab = new Tab(getTitle());
            tab.setClosable(false);
            ScrollPane scroll = new ScrollPane(build());
            scroll.setFitToWidth(true);
            scroll.getStyleClass().add("module-scroll");
            tab.setContent(scroll);
        }
        return tab;
    }

    /** True if the logged-in user has one of the given roles. */
    protected boolean is(Role... roles) {
        for (Role r : roles) {
            if (user.getRole() == r) {
                return true;
            }
        }
        return false;
    }
}
