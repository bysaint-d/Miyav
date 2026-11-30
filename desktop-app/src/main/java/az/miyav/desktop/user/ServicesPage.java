package az.miyav.desktop.user;

import az.miyav.application.PlacesService;
import az.miyav.desktop.admin.Components;
import az.miyav.domain.location.ListingLocation;
import az.miyav.domain.place.Place;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The desktop Services directory backed by the same admin-managed Places rows as Android. */
public final class ServicesPage extends UserPage {
    private static final double CITY_RADIUS_METERS = 50_000;
    private final ComboBox<Place.Kind> category = new ComboBox<>();
    private final ComboBox<City> city = new ComboBox<>();
    private final TextField search = new TextField();
    private final VBox cards = new VBox(14);
    private final Label empty = Components.wrapped("", "muted");
    private List<PlacesService.Nearby> loaded = List.of();

    public ServicesPage(UserContext context) {
        super(context);
    }

    @Override
    public String id() {
        return "services";
    }

    @Override
    public String titleKey() {
        return "user.nav.services";
    }

    @Override
    public String icon() {
        return "✚";
    }

    @Override
    protected Node build() {
        category.getItems().setAll(Place.Kind.values());
        category.setConverter(new StringConverter<>() {
            @Override public String toString(Place.Kind value) {
                return value == null ? text("filter.all") : text("places.kind." + value.databaseValue());
            }
            @Override public Place.Kind fromString(String value) { return null; }
        });
        category.getSelectionModel().select(Place.Kind.VET);

        city.getItems().setAll(
                new City("Bakı", 40.4093, 49.8671),
                new City("Sumqayıt", 40.5897, 49.6686),
                new City("Gəncə", 40.6828, 46.3606),
                new City("Lənkəran", 38.7543, 48.8506));
        city.setConverter(new StringConverter<>() {
            @Override public String toString(City value) { return value == null ? "" : value.name(); }
            @Override public City fromString(String value) { return null; }
        });
        city.getSelectionModel().selectFirst();

        search.setPromptText(text("user.services.search"));
        search.textProperty().addListener((observable, before, after) -> render(loaded));
        category.setOnAction(event -> refresh());
        city.setOnAction(event -> refresh());

        Button reload = new Button(text("action.refresh"));
        reload.getStyleClass().add("ghost");
        reload.setOnAction(event -> refresh());
        search.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(search, Priority.ALWAYS);
        HBox filters = new HBox(10, search, category, city, reload);
        filters.setPadding(new Insets(2, 0, 2, 0));

        empty.getStyleClass().add("card");
        empty.setPadding(new Insets(18));
        cards.setFillWidth(true);
        ScrollPane scroll = new ScrollPane(cards);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("detail-scroll");
        VBox.setVgrow(scroll, Priority.ALWAYS);
        VBox page = new VBox(14, Components.wrapped(text("user.services.lead"), "muted"), filters, scroll);
        VBox.setVgrow(page, Priority.ALWAYS);
        refresh();
        return page;
    }

    @Override
    public void refresh() {
        if (category.getValue() == null || city.getValue() == null) return;
        Place.Kind selectedKind = category.getValue();
        City selectedCity = city.getValue();
        context.load(() -> context.graph().places().nearest(selectedKind, selectedCity.latitude(), selectedCity.longitude()),
                nearby -> {
                    if (category.getValue() != selectedKind || city.getValue() != selectedCity) return;
                    loaded = nearby.stream().filter(item -> item.meters() <= CITY_RADIUS_METERS).toList();
                    render(loaded);
                }, code -> {
                    loaded = List.of();
                    render(loaded);
                    context.status(text(code));
                });
    }

    private void render(List<PlacesService.Nearby> source) {
        String query = search.getText() == null ? "" : search.getText().trim().toLowerCase(Locale.ROOT);
        List<PlacesService.Nearby> visible = new ArrayList<>();
        for (PlacesService.Nearby item : source) {
            String searchable = (item.place().name() + " " + item.place().address().orElse(""))
                    .toLowerCase(Locale.ROOT);
            if (searchable.contains(query)) visible.add(item);
        }
        cards.getChildren().clear();
        if (visible.isEmpty()) {
            empty.setText(text(source.isEmpty() && query.isEmpty() ? "user.services.empty" : "user.services.empty"));
            cards.getChildren().add(empty);
            return;
        }
        for (PlacesService.Nearby nearby : visible) {
            cards.getChildren().add(card(nearby));
        }
    }

    private Node card(PlacesService.Nearby nearby) {
        Place place = nearby.place();
        Label mark = Components.label(glyph(place.kind()), "service-glyph");
        StackPane tile = new StackPane(mark);
        tile.getStyleClass().add("service-mark");
        tile.setMinSize(112, 112);
        tile.setMaxSize(112, 112);

        VBox details = new VBox(6);
        HBox.setHgrow(details, Priority.ALWAYS);
        details.getChildren().add(Components.label(place.name(), "service-name"));
        details.getChildren().add(Components.label(text("places.kind." + place.kind().databaseValue()), "caption"));
        place.address().ifPresent(address -> details.getChildren().add(Components.wrapped(address)));
        String hours = place.open24h() ? "24/7" : place.openingHours().orElse("");
        String distance = nearby.meters() < 1000
                ? Math.round(nearby.meters()) + " m"
                : String.format(Locale.ROOT, "%.1f km", nearby.meters() / 1000.0);
        String meta = hours.isBlank() ? distance : distance + "  ·  " + hours;
        details.getChildren().add(Components.label(meta, "caption"));
        place.phone().ifPresent(phone -> details.getChildren().add(Components.label(phone, "muted")));
        place.description().ifPresent(description -> details.getChildren().add(Components.wrapped(description, "muted")));

        HBox actions = new HBox(8);
        actions.setAlignment(Pos.CENTER_LEFT);
        place.phone().ifPresent(phone -> actions.getChildren().add(action(text("user.services.call"), "ghost",
                "tel:" + phone.replaceAll("[^+0-9]", ""), phone)));
        place.whatsapp().ifPresent(number -> actions.getChildren().add(action(text("places.whatsapp"), "ghost",
                "https://wa.me/" + number.replaceAll("[^0-9]", ""), null)));
        String map = mapUrl(place);
        if (map != null) {
            actions.getChildren().add(action(text("user.services.map"), "ghost", map, null));
        }
        String directions = directionsUrl(place);
        if (directions != null) {
            actions.getChildren().add(action(text("user.services.directions"), "primary", directions, null));
        }
        if (!actions.getChildren().isEmpty()) {
            details.getChildren().add(actions);
        }

        HBox row = new HBox(16, tile, details);
        row.setAlignment(Pos.CENTER_LEFT);
        VBox card = new VBox(row);
        card.getStyleClass().addAll("card", "service-card");
        Components.hoverLift(card);
        return card;
    }

    private Button action(String title, String style, String url, String tip) {
        Button button = new Button(title);
        button.getStyleClass().add(style);
        button.setOnAction(event -> context.openUrl(url));
        if (tip != null && !tip.isBlank()) {
            button.setTooltip(new Tooltip(tip));
        }
        return button;
    }

    /** Coordinates when they fall in the service area; otherwise the published address. Hidden when neither exists. */
    private static String mapUrl(Place place) {
        if (ListingLocation.inArea(place.latitude(), place.longitude())) {
            return "https://www.google.com/maps/search/?api=1&query=" + place.latitude() + "," + place.longitude();
        }
        return place.address().map(address -> "https://www.google.com/maps/search/?api=1&query=" + encode(address)).orElse(null);
    }

    private static String directionsUrl(Place place) {
        if (ListingLocation.inArea(place.latitude(), place.longitude())) {
            return "https://www.google.com/maps/dir/?api=1&destination=" + place.latitude() + "," + place.longitude();
        }
        return place.address().map(address -> "https://www.google.com/maps/dir/?api=1&destination=" + encode(address)).orElse(null);
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private static String glyph(Place.Kind kind) {
        return switch (kind) {
            case VET -> "✚";
            case PET_SHOP -> "🛒";
            case GROOMING -> "✂";
            case TRAINING -> "🎓";
            case HOSPITAL -> "🏥";
            case PHARMACY -> "💊";
            case HOTEL -> "🏨";
            case TRANSPORT -> "🚐";
        };
    }

    private record City(String name, double latitude, double longitude) {
        @Override public String toString() { return name; }
    }
}
