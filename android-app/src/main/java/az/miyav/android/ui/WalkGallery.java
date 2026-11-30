package az.miyav.android.ui;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Extra walking-ad photos stored with the listing on this device. The cover stays the pet photo. */
final class WalkGallery {
    private static final String PREFS = "walk_gallery";

    private WalkGallery() {
    }

    static void remember(Context context, UUID listingId, List<String> paths) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(listingId.toString(), String.join("\n", paths))
                .apply();
    }

    static List<String> paths(Context context, UUID listingId) {
        String raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(listingId.toString(), "");
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        List<String> paths = new ArrayList<>();
        for (String path : raw.split("\n")) {
            if (!path.isBlank()) {
                paths.add(path);
            }
        }
        return paths;
    }
}
