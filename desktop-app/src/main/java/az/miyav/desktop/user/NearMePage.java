package az.miyav.desktop.user;

import az.miyav.application.PlacesService;
import az.miyav.desktop.admin.Components;
import az.miyav.domain.place.Place;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Nearby businesses. The list is the live directory; empty categories stay empty. */
public final class NearMePage extends UserPage {
    private final ListView<PlacesService.Nearby> list = new ListView<>();
    private final Label empty = Components.wrapped("", "muted");
    private Place.Kind kind = Place.Kind.VET;

    public NearMePage(UserContext context) {
        super(context);
    }

    @Override
    public String id() {
        return "nearme";
    }

    @Override
    public String titleKey() {
        return "user.nav.nearme";
    }

    @Override
    public String icon() {
        return "📍";
    }

    @Override
    protected Node build() {
        ToggleGroup group = new ToggleGroup();
        HBox kinds = new HBox(8);
        for (Place.Kind option : Place.Kind.values()) {
            ToggleButton button = new ToggleButton(text("places.kind." + option.databaseValue()));
            button.getStyleClass().add("chip");
            button.setToggleGroup(group);
            button.setSelected(option == kind);
            button.setOnAction(event -> {
                kind = option;
                refresh();
            });
            kinds.getChildren().add(button);
        }
        list.setCellFactory(view -> new javafx.scene.control.ListCell<>() {
            @Override
            protected void updateItem(PlacesService.Nearby item, boolean emptyRow) {
                super.updateItem(item, emptyRow);
                setText(emptyRow || item == null ? null : item.place().name()
                        + (item.place().address().map(address -> " · " + address).orElse("")));
            }
        });
        VBox.setVgrow(list, Priority.ALWAYS);
        return new VBox(16, Components.wrapped(text("user.services.lead"), "muted"), kinds, empty, list);
    }

    @Override
    public void refresh() {
        context.load(() -> context.graph().places().nearest(kind, PlacesService.DEFAULT_LATITUDE, PlacesService.DEFAULT_LONGITUDE),
                nearby -> {
                    list.getItems().setAll(nearby);
                    empty.setText(nearby.isEmpty() ? text("user.services.empty") : "");
                });
    }
}
