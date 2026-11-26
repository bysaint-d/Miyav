package az.miyav.desktop.user;

import az.miyav.desktop.admin.Components;
import az.miyav.domain.marketplace.CommissionSchedule;
import az.miyav.domain.marketplace.MatingListing;
import az.miyav.domain.marketplace.MoneyQuote;
import az.miyav.domain.marketplace.TestPaymentGateway;
import az.miyav.domain.pet.PetGender;
import az.miyav.domain.pet.PetSpecies;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.io.File;
import java.math.BigDecimal;
import java.util.List;

/** Mating listing and the same commission quote the Android domain calculates. */
public final class ServicesPage extends UserPage {
    private final TextField name = new TextField();
    private final TextField breed = new TextField();
    private final TextField age = new TextField("24");
    private final TextField weight = new TextField("18");
    private final TextArea description = new TextArea();
    private final TextArea health = new TextArea();
    private final TextField price = new TextField("30");
    private final Label photo = Components.label("", "muted");
    private final Label quote = Components.wrapped("", "muted");
    private final Label status = Components.wrapped("", "muted");
    private File picture;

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
        return "✂";
    }

    @Override
    protected Node build() {
        description.setPrefRowCount(3);
        description.setWrapText(true);
        health.setPrefRowCount(2);
        health.setWrapText(true);
        Button pick = new Button(text("user.services.photo"));
        pick.getStyleClass().add("ghost");
        pick.setOnAction(event -> {
            File chosen = Jpeg.pick(context.window(), text("user.services.photo"));
            if (chosen != null) {
                picture = chosen;
                photo.setText(chosen.getName());
            }
        });
        Button publish = new Button(text("user.services.publish"));
        publish.getStyleClass().add("primary");
        publish.setOnAction(event -> publish());
        Button priceButton = new Button(text("user.services.quote"));
        priceButton.getStyleClass().add("ghost");
        priceButton.setOnAction(event -> showQuote());
        VBox mating = Components.card(text("user.services.mating"),
                Components.wrapped(text("user.services.disclaimer"), "muted"),
                name, breed, age, weight, description, health, Components.row(8, pick, photo), publish, status);
        VBox pricing = Components.card(text("user.services.quote"), price, priceButton, quote,
                Components.wrapped(text("user.services.test") + " " + TestPaymentGateway.ENVIRONMENT, "muted"));
        return new VBox(16, mating, pricing);
    }

    @Override
    public void refresh() {
        showQuote();
    }

    private void showQuote() {
        context.load(() -> {
            CommissionSchedule schedule = context.graph().marketplace().schedule();
            return schedule.quote(new BigDecimal(price.getText().trim()), "walking", null);
        }, this::renderQuote, code -> quote.setText(context.text(code)));
    }

    private void renderQuote(MoneyQuote result) {
        quote.setText(result.price() + " " + result.currency() + " → " + text("user.services.platform") + " "
                + result.platformAmount() + " / " + text("user.services.provider") + " " + result.providerAmount());
    }

    private void publish() {
        if (!context.graph().session().signedIn()) {
            status.setText(text("auth.required"));
            return;
        }
        if (picture == null) {
            status.setText(text("user.services.photo"));
            return;
        }
        Window owner = context.window();
        context.load(() -> {
            byte[] jpeg = Jpeg.encode(picture, 1600, Jpeg.LISTING_BYTES);
            String path = context.graph().pets().media().uploadMatingJpeg(context.session(), jpeg);
            MatingListing listing = new MatingListing(name.getText(), breed.getText(), PetSpecies.DOG,
                    Integer.parseInt(age.getText().trim()), PetGender.MALE, new BigDecimal(weight.getText().trim()),
                    "Bakı", health.getText(), "", "", description.getText(), true, List.of(path));
            return context.graph().marketplace().publishMating(context.session(), listing, 40.409, 49.868);
        }, id -> status.setText(text("user.services.saved")), code -> status.setText(context.text(code)));
        owner.requestFocus();
    }
}
