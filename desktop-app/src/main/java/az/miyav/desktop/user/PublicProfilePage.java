package az.miyav.desktop.user;

import az.miyav.desktop.admin.Components;
import az.miyav.domain.auth.AuthSession;
import az.miyav.domain.pet.Pet;
import az.miyav.domain.user.PublicProfile;
import az.miyav.domain.walk.MemberStats;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;

import java.util.List;
import java.util.UUID;

/**
 * Another member's public card. Email is never shown. The phone appears only when the owner published it
 * and the viewer is signed in — the server already strips it for guests.
 */
public final class PublicProfilePage extends UserPage {
    private static final double AVATAR = 132;
    private final StackPane avatar = new StackPane();
    private final Label name = Components.label("", "detail-title");
    private final Label city = Components.label("", "muted");
    private final Label bio = Components.wrapped("");
    private final Label rating = Components.label("", "stat-stars");
    private final Label completed = Components.label("", "stat-value");
    private final VBox stats = new VBox(8);
    private final VBox activity = new VBox(8);
    private final Label phone = Components.label("", "muted");
    private final FlowPane listings = new FlowPane(16, 16);
    private final Label listingsEmpty = Components.wrapped("", "muted");
    private final Label missing = Components.wrapped("", "muted");
    private final VBox content = new VBox(16);
    private UUID userId;
    private int generation;

    public PublicProfilePage(UserContext context) {
        super(context);
    }

    @Override
    public String id() {
        return "member";
    }

    @Override
    public String titleKey() {
        return "user.nav.profile";
    }

    @Override
    public String icon() {
        return "👤";
    }

    @Override
    protected Node build() {
        avatar.setMinSize(AVATAR, AVATAR);
        avatar.setMaxSize(AVATAR, AVATAR);
        Button back = new Button(text("user.member.back"));
        back.getStyleClass().add("ghost");
        back.setOnAction(event -> context.open("discover", null));
        HBox heading = new HBox(18, avatar, new VBox(6, name, city, bio));
        heading.setAlignment(Pos.CENTER_LEFT);
        stats.getChildren().setAll(rating, completed);
        phone.setVisible(false);
        phone.setManaged(false);
        VBox identity = Components.card(heading, stats, phone);
        activity.getStyleClass().add("card");
        listings.setPrefWrapLength(720);
        VBox listingCard = Components.card(text("user.member.listings"), listings, listingsEmpty);
        content.getChildren().setAll(identity, activity, listingCard);
        content.setMaxWidth(860);
        missing.setVisible(false);
        missing.setManaged(false);
        VBox column = new VBox(16, back, missing, content);
        ScrollPane scroll = new ScrollPane(column);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("detail-scroll");
        return scroll;
    }

    @Override
    public void refresh() {
        load();
    }

    @Override
    public void focus(UUID id) {
        userId = id;
        load();
    }

    private void load() {
        UUID id = userId;
        int token = ++generation;
        if (id == null) {
            showMissing();
            return;
        }
        context.load(() -> {
            AuthSession viewer = context.graph().session().viewer();
            PublicProfile profile = context.graph().discovery().publisher(viewer, id).orElse(null);
            List<Pet> pets = profile == null ? List.of() : context.graph().discovery().byPublisher(viewer, id);
            MemberStats figures = profile == null ? null : context.graph().walkListings().memberStats(viewer, id).orElse(null);
            return new Loaded(profile, pets, figures, viewer);
        }, loaded -> {
            if (token == generation) {
                render(loaded);
            }
        }, code -> {
            if (token == generation) {
                showMissing();
            }
        });
    }

    private void render(Loaded loaded) {
        if (loaded.profile == null) {
            showMissing();
            return;
        }
        missing.setVisible(false);
        missing.setManaged(false);
        content.setVisible(true);
        content.setManaged(true);
        PublicProfile profile = loaded.profile;
        name.setText(profile.fullName());
        city.setText(profile.city());
        city.setVisible(!profile.city().isBlank());
        city.setManaged(!profile.city().isBlank());
        bio.setText(profile.bio());
        bio.setVisible(!profile.bio().isBlank());
        bio.setManaged(!profile.bio().isBlank());
        boolean showRating = loaded.stats != null && loaded.stats.showRating();
        boolean showCompleted = loaded.stats != null && loaded.stats.showCompleted();
        rating.setVisible(showRating);
        rating.setManaged(showRating);
        completed.setVisible(showCompleted);
        completed.setManaged(showCompleted);
        stats.setVisible(showRating || showCompleted);
        stats.setManaged(showRating || showCompleted);
        if (showRating) {
            rating.setText(text("user.profile.stat_stars", loaded.stats.average().orElseThrow().toPlainString()));
        }
        if (showCompleted) {
            completed.setText(text("user.profile.stat_completed", loaded.stats.completed()));
        }
        boolean self = loaded.viewer != null && profile.id().equals(loaded.viewer.userId());
        boolean showPhone = !self && loaded.viewer != null && profile.contactDigits().isPresent();
        phone.setVisible(showPhone);
        phone.setManaged(showPhone);
        profile.contactDigits().ifPresent(digits -> phone.setText(text("user.member.phone", "+" + digits)));
        renderActivity(profile, loaded.pets.size());
        renderAvatar(null, profile.fullName());
        if (profile.avatarPath() != null) {
            context.load(() -> context.graph().users().avatar(profile),
                    bytes -> renderAvatar(Components.image(bytes, 400, 400), profile.fullName()), code -> {
                    });
        }
        listings.getChildren().clear();
        listingsEmpty.setVisible(loaded.pets.isEmpty());
        listingsEmpty.setManaged(loaded.pets.isEmpty());
        listingsEmpty.setText(text("user.member.empty"));
        for (Pet pet : loaded.pets) {
            listings.getChildren().add(listing(pet, loaded.viewer));
        }
    }

    private void renderActivity(PublicProfile profile, int listingCount) {
        activity.getChildren().clear();
        activity.getChildren().add(Components.label(text("user.member.activity"), "card-title"));
        if (profile.verified()) {
            activity.getChildren().add(Components.label(text("user.member.verified"), "muted"));
        }
        if (profile.memberSince() != null) {
            activity.getChildren().add(Components.label(
                    text("user.member.since", Components.date(profile.memberSince(), context.locale())), "muted"));
        }
        if (listingCount > 0) {
            activity.getChildren().add(Components.label(text("user.member.count", listingCount), "muted"));
        }
        boolean shown = activity.getChildren().size() > 1;
        activity.setVisible(shown);
        activity.setManaged(shown);
    }

    private Node listing(Pet pet, AuthSession viewer) {
        StackPane photo = new StackPane(Components.label(Components.speciesGlyph(pet.species().databaseValue()), "photo-glyph"));
        photo.getStyleClass().add("photo-placeholder");
        photo.setMinSize(280, 180);
        photo.setMaxSize(280, 180);
        Label title = Components.label(pet.name(), "card-title");
        Label meta = Components.label(pet.city(), "muted");
        VBox card = new VBox(10, photo, title, meta);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(12));
        card.setPrefWidth(304);
        Components.hoverLift(card);
        if (!pet.photoPaths().isEmpty()) {
            String path = pet.photoPaths().get(0);
            context.load(() -> Components.image(context.graph().discovery().photo(viewer, path), 560, 360), image -> {
                if (image != null) {
                    ImageView view = Components.cover(image, 280, 180);
                    photo.getChildren().setAll(view);
                }
            }, code -> {
            });
        }
        return card;
    }

    private void renderAvatar(Image image, String fullName) {
        if (image == null) {
            String trimmed = fullName == null ? "" : fullName.trim();
            avatar.getChildren().setAll(Components.avatar(trimmed.isEmpty() ? "🐾" : trimmed.substring(0, 1).toUpperCase(context.locale()), AVATAR));
            return;
        }
        ImageView view = Components.cover(image, AVATAR, AVATAR);
        view.setClip(new Circle(AVATAR / 2, AVATAR / 2, AVATAR / 2));
        avatar.getChildren().setAll(view);
    }

    private void showMissing() {
        missing.setText(text("user.member.missing"));
        missing.setVisible(true);
        missing.setManaged(true);
        content.setVisible(false);
        content.setManaged(false);
    }

    private record Loaded(PublicProfile profile, List<Pet> pets, MemberStats stats, AuthSession viewer) {
    }
}
