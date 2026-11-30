package az.miyav.desktop.user;

import javafx.scene.Cursor;
import javafx.scene.Node;

import java.util.UUID;

/** Opens the public profile when a name, photo or card is clicked. */
public final class PersonLinks {
    private PersonLinks() {
    }

    public static void bind(Node node, UserContext context, UUID userId) {
        if (node == null || userId == null) {
            return;
        }
        node.setCursor(Cursor.HAND);
        if (!node.getStyleClass().contains("person-link")) {
            node.getStyleClass().add("person-link");
        }
        node.setOnMouseClicked(event -> {
            event.consume();
            context.open("member", userId);
        });
    }
}
