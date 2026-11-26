package az.miyav.desktop.admin;

import az.miyav.domain.walk.WalkCoverRequest;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.layout.VBox;

/** Pending owner payments of the agreed walk total. */
public final class CoverSection extends AdminSection {
    private final VBox list = new VBox(12);

    public CoverSection(ConsoleContext context) {
        super(context);
    }

    @Override
    public String id() {
        return "covers";
    }

    @Override
    public String icon() {
        return "₼";
    }

    @Override
    public String titleKey() {
        return "console.covers";
    }

    @Override
    public String subtitleKey() {
        return "console.covers_subtitle";
    }

    @Override
    protected Node build() {
        return new VBox(16, Components.wrapped(context.text("console.covers_rules"), "muted"), list);
    }

    @Override
    public void refresh() {
        context.load(() -> context.graph().walkListings().pendingCovers(context.session()), rows -> {
            list.getChildren().clear();
            if (rows.isEmpty()) {
                list.getChildren().add(Components.label(context.text("console.covers_empty"), "muted"));
                return;
            }
            for (WalkCoverRequest row : rows) {
                Button done = new Button(context.text("console.covers_receive"));
                done.setOnAction(event -> context.load(() -> {
                    context.graph().walkListings().receiveCover(context.session(), row.id());
                    return Boolean.TRUE;
                }, ignored -> refresh()));
                list.getChildren().add(Components.card(
                        Components.label(row.petName() + " · " + row.walkTotal() + " ₼ · " + row.method(), "card-title"),
                        done));
            }
        });
    }
}
