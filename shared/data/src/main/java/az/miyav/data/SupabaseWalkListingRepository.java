package az.miyav.data;

import az.miyav.common.error.AccessDeniedException;
import az.miyav.common.error.PersistenceException;
import az.miyav.data.http.HttpExchange;
import az.miyav.domain.auth.AuthSession;
import az.miyav.domain.location.ListingLocation;
import az.miyav.domain.pet.PetSpecies;
import az.miyav.domain.repository.WalkListingRepository;
import az.miyav.domain.walk.WalkCoverRequest;
import az.miyav.domain.walk.WalkListing;
import az.miyav.domain.walk.WalkListingDetails;
import az.miyav.domain.walk.WalkListingStatus;
import az.miyav.domain.walk.WalkOffer;
import az.miyav.domain.walk.WalkerRating;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** {@code walk_listings} and {@code walk_offers} through PostgREST; assignment goes through RPCs. */
public final class SupabaseWalkListingRepository implements WalkListingRepository {
    static final String SELECT = "id,owner_id,pet_name,pet_species,starts_at,duration_minutes,price_per_hour,city,"
            + "latitude,longitude,location_name,notes,status,walker_id,agreed_price_per_hour,created_at,pet_id,pet_photo_path,"
            + "walker_rating,walker_review,cancel_reason,cancelled_by,cancelled_at";
    private static final java.util.regex.Pattern PHOTO_PATH = java.util.regex.Pattern.compile(
            "[0-9a-f-]{36}/[0-9a-f-]{36}/[0-9a-f-]{36}\\.jpg");
    private static final String OFFER_SELECT = "id,listing_id,walker_id,message,status,price_per_hour,created_at";
    private static final Type ROWS = new TypeToken<List<ListingRow>>() {
    }.getType();
    private static final Type COVER_ROWS = new TypeToken<List<CoverRow>>() {
    }.getType();
    private static final Type OFFER_ROWS = new TypeToken<List<OfferRow>>() {
    }.getType();
    private static final Type STAT_ROWS = new TypeToken<List<StatsRow>>() {
    }.getType();
    private static final Type RATING_ROWS = new TypeToken<List<RatingRow>>() {
    }.getType();
    private final SupabaseClient client;

    public SupabaseWalkListingRepository(SupabaseClient client) {
        this.client = client;
    }

    @Override
    public List<WalkListing> findOpen(PetSpecies species, String city, int limit, int offset, AuthSession viewer) {
        return listings(client.send("GET", openQuery(species, city, null, "starts_at.asc", limit, offset, true), viewer, null));
    }

    @Override
    public List<WalkListing> findRecent(int limit, AuthSession viewer) {
        return listings(client.send("GET", openQuery(null, null, null, "created_at.desc", limit, 0, false), viewer, null));
    }

    @Override
    public List<WalkListing> findFiltered(PetSpecies species, String city, String search, int limit, int offset, AuthSession viewer) {
        return listings(client.send("GET", openQuery(species, city, search, "starts_at.asc", limit, offset, true), viewer, null));
    }

    private static String openQuery(PetSpecies species, String city, String search, String order, int limit, int offset, boolean upcoming) {
        StringBuilder path = new StringBuilder("/rest/v1/walk_listings?select=").append(SELECT)
                .append("&status=eq.open");
        if (upcoming) {
            path.append("&starts_at=gt.").append(encode(Instant.now().minusSeconds(1800).toString()));
        }
        path.append("&order=").append(order).append("&limit=").append(limit).append("&offset=").append(offset);
        if (species != null) {
            path.append("&pet_species=eq.").append(species.databaseValue());
        }
        if (city != null) {
            path.append("&city=eq.").append(encode(city));
        }
        String query = SupabasePetRepository.sanitize(search);
        if (!query.isEmpty()) {
            String like = encode("*" + query + "*");
            path.append("&or=(pet_name.ilike.").append(like)
                    .append(",notes.ilike.").append(like)
                    .append(",city.ilike.").append(like).append(")");
        }
        return path.toString();
    }

    @Override
    public Optional<WalkListing> findById(UUID id, AuthSession viewer) {
        return listings(client.send("GET", "/rest/v1/walk_listings?select=" + SELECT + "&id=eq." + id, viewer, null))
                .stream().findFirst();
    }

    @Override
    public List<WalkListing> findMine(AuthSession session) {
        return findMine(session, myOffers(session));
    }

    @Override
    public List<WalkListing> findMine(AuthSession session, List<WalkOffer> offered) {
        requireSession(session);
        UUID me = session.userId();
        StringBuilder filter = new StringBuilder("owner_id.eq.").append(me).append(",walker_id.eq.").append(me);
        if (!offered.isEmpty()) {
            filter.append(",id.in.(");
            for (int i = 0; i < offered.size(); i++) {
                filter.append(i == 0 ? "" : ",").append(offered.get(i).listingId());
            }
            filter.append(')');
        }
        return listings(client.send("GET", "/rest/v1/walk_listings?select=" + SELECT
                + "&or=(" + filter + ")&order=starts_at.desc&limit=100", session, null));
    }

    @Override
    public WalkListing create(AuthSession session, WalkListingDetails details) {
        requireSession(session);
        HttpExchange response = client.send("POST", "/rest/v1/walk_listings?select=" + SELECT, session,
                body(details).toString(), Map.of("Prefer", "return=representation"));
        return single(response);
    }

    @Override
    public WalkListing update(AuthSession session, UUID listingId, WalkListingDetails details) {
        requireSession(session);
        HttpExchange response = client.send("PATCH", "/rest/v1/walk_listings?id=eq." + listingId + "&select=" + SELECT,
                session, body(details).toString(), Map.of("Prefer", "return=representation"));
        return single(response);
    }

    @Override
    public void cancel(AuthSession session, UUID listingId) {
        finish(session, listingId, WalkListingStatus.CANCELLED);
    }

    @Override
    public void cancelWithReason(AuthSession session, UUID listingId, String reason) {
        requireSession(session);
        JsonObject body = new JsonObject();
        body.addProperty("p_listing", listingId.toString());
        body.addProperty("p_reason", reason == null ? "" : reason);
        rpc(session, "cancel_walk_listing", body);
    }

    @Override
    public void reopen(AuthSession session, UUID listingId) {
        requireSession(session);
        JsonObject body = new JsonObject();
        body.addProperty("status", WalkListingStatus.OPEN.databaseValue());
        HttpExchange response = client.send(
                "PATCH",
                "/rest/v1/walk_listings?id=eq." + listingId + "&owner_id=eq." + session.userId()
                        + "&status=eq.cancelled&select=" + SELECT,
                session,
                body.toString(),
                Map.of("Prefer", "return=representation")
        );
        single(response);
    }

    @Override
    public void complete(AuthSession session, UUID listingId) {
        finish(session, listingId, WalkListingStatus.COMPLETED);
    }

    @Override
    public void deleteOwned(AuthSession session, UUID listingId) {
        requireSession(session);
        HttpExchange response = client.send(
                "DELETE",
                "/rest/v1/walk_listings?id=eq." + listingId + "&owner_id=eq." + session.userId()
                        + "&status=in.(cancelled,completed)",
                session,
                null,
                Map.of("Prefer", "return=representation")
        );
        if (response.status() / 100 != 2 || response.body() == null || response.body().isBlank() || "[]".equals(response.body().trim())) {
            throw new PersistenceException("listing.delete_failed");
        }
    }

    @Override
    public List<WalkOffer> offersFor(AuthSession session, UUID listingId) {
        requireSession(session);
        return offers(client.send("GET", "/rest/v1/walk_offers?select=" + OFFER_SELECT + "&listing_id=eq." + listingId
                + "&order=created_at.asc", session, null));
    }

    @Override
    public List<WalkOffer> offersForListings(AuthSession session, java.util.Collection<UUID> listingIds) {
        requireSession(session);
        if (listingIds.isEmpty()) {
            return List.of();
        }
        StringBuilder ids = new StringBuilder();
        for (UUID id : listingIds) {
            ids.append(ids.length() == 0 ? "" : ",").append(id);
        }
        return offers(client.send("GET", "/rest/v1/walk_offers?select=" + OFFER_SELECT + "&listing_id=in.(" + ids
                + ")&order=created_at.asc&limit=500", session, null));
    }

    @Override
    public List<WalkOffer> myOffers(AuthSession session) {
        requireSession(session);
        return offers(client.send("GET", "/rest/v1/walk_offers?select=" + OFFER_SELECT + "&walker_id=eq." + session.userId()
                + "&order=created_at.desc&limit=100", session, null));
    }

    @Override
    public UUID offer(AuthSession session, UUID listingId, BigDecimal pricePerHour, String message) {
        requireSession(session);
        JsonObject body = new JsonObject();
        body.addProperty("p_listing", listingId.toString());
        body.addProperty("p_price", pricePerHour);
        body.addProperty("p_message", message);
        HttpExchange response = client.send("POST", "/rest/v1/rpc/make_walk_offer", session, body.toString());
        if (response.status() / 100 != 2) {
            throw PostgrestErrors.from(response);
        }
        return UUID.fromString(JsonParser.parseString(response.body()).getAsString());
    }

    @Override
    public void withdraw(AuthSession session, UUID offerId) {
        requireSession(session);
        JsonObject body = new JsonObject();
        body.addProperty("status", WalkOffer.Status.WITHDRAWN.databaseValue());
        HttpExchange response = client.send("PATCH", "/rest/v1/walk_offers?id=eq." + offerId, session, body.toString());
        if (response.status() / 100 != 2) {
            throw PostgrestErrors.from(response);
        }
    }

    @Override
    public void respond(AuthSession session, UUID offerId, boolean accept) {
        requireSession(session);
        JsonObject body = new JsonObject();
        body.addProperty("p_offer", offerId.toString());
        body.addProperty("p_accept", accept);
        rpc(session, "respond_walk_offer", body);
    }

    @Override
    public void rate(AuthSession session, UUID listingId, int stars, String review) {
        requireSession(session);
        JsonObject body = new JsonObject();
        body.addProperty("p_listing", listingId.toString());
        body.addProperty("p_rating", stars);
        body.addProperty("p_review", review == null ? "" : review);
        rpc(session, "rate_walker", body);
    }

    @Override
    public List<WalkerRating> walkerRatings(AuthSession session, java.util.Collection<UUID> walkerIds) {
        requireSession(session);
        if (walkerIds.isEmpty()) {
            return List.of();
        }
        com.google.gson.JsonArray users = new com.google.gson.JsonArray();
        for (UUID id : walkerIds) {
            users.add(id.toString());
        }
        JsonObject body = new JsonObject();
        body.add("p_users", users);
        HttpExchange response = client.send("POST", "/rest/v1/rpc/walker_ratings", session, body.toString());
        if (response.status() / 100 != 2) {
            throw PostgrestErrors.from(response);
        }
        List<RatingRow> rows = client.gson().fromJson(response.body(), RATING_ROWS);
        List<WalkerRating> result = new ArrayList<>();
        for (RatingRow row : rows == null ? List.<RatingRow>of() : rows) {
            if (row.user_id != null && row.average != null) {
                result.add(new WalkerRating(UUID.fromString(row.user_id), row.average, row.ratings));
            }
        }
        return result;
    }

    @Override
    public List<az.miyav.domain.walk.MemberStats> memberStats(AuthSession session, java.util.Collection<UUID> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return List.of();
        }
        com.google.gson.JsonArray users = new com.google.gson.JsonArray();
        for (UUID id : userIds) {
            if (id != null) {
                users.add(id.toString());
            }
        }
        if (users.isEmpty()) {
            return List.of();
        }
        JsonObject body = new JsonObject();
        body.add("p_users", users);
        HttpExchange response = client.send("POST", "/rest/v1/rpc/member_stats", session, body.toString());
        if (response.status() == 404) {
            return legacyMemberStats(session, userIds);
        }
        if (response.status() / 100 != 2) {
            throw PostgrestErrors.from(response);
        }
        List<StatsRow> rows = client.gson().fromJson(response.body(), STAT_ROWS);
        List<az.miyav.domain.walk.MemberStats> result = new ArrayList<>();
        for (StatsRow row : rows == null ? List.<StatsRow>of() : rows) {
            if (row.user_id != null) {
                result.add(new az.miyav.domain.walk.MemberStats(UUID.fromString(row.user_id), row.average, row.ratings, row.completed));
            }
        }
        return result;
    }

    /**
     * Same figures as {@code member_stats} while that function is not deployed yet:
     * stars from {@code walker_ratings}, completed walks from the signed-in member's wallet.
     */
    private List<az.miyav.domain.walk.MemberStats> legacyMemberStats(AuthSession session, java.util.Collection<UUID> userIds) {
        if (session == null) {
            return List.of();
        }
        java.util.Map<UUID, WalkerRating> ratings = new java.util.HashMap<>();
        for (WalkerRating rating : walkerRatings(session, userIds)) {
            ratings.put(rating.walkerId(), rating);
        }
        int ownCompleted = userIds.contains(session.userId()) ? ownCompletedWalks(session) : 0;
        List<az.miyav.domain.walk.MemberStats> result = new ArrayList<>();
        for (UUID id : userIds) {
            WalkerRating rating = ratings.get(id);
            int completed = id.equals(session.userId()) ? ownCompleted : 0;
            int count = rating == null ? 0 : rating.count();
            java.math.BigDecimal average = rating == null ? null : rating.average();
            az.miyav.domain.walk.MemberStats stats = new az.miyav.domain.walk.MemberStats(id, average, count, completed);
            if (stats.showRating() || stats.showCompleted()) {
                result.add(stats);
            }
        }
        return result;
    }

    private int ownCompletedWalks(AuthSession session) {
        HttpExchange response = client.send("POST", "/rest/v1/rpc/my_wallet", session, "{}");
        if (response.status() / 100 != 2) {
            return 0;
        }
        List<WalletRow> rows = client.gson().fromJson(response.body(), new TypeToken<List<WalletRow>>() {
        }.getType());
        if (rows == null || rows.isEmpty() || rows.get(0).completed == null) {
            return 0;
        }
        return rows.get(0).completed;
    }

    private void finish(AuthSession session, UUID listingId, WalkListingStatus status) {
        requireSession(session);
        JsonObject body = new JsonObject();
        body.addProperty("p_listing", listingId.toString());
        body.addProperty("p_status", status.databaseValue());
        rpc(session, "finish_walk_listing", body);
    }

    private void rpc(AuthSession session, String function, JsonObject body) {
        HttpExchange response = client.send("POST", "/rest/v1/rpc/" + function, session, body.toString());
        if (response.status() / 100 != 2) {
            throw PostgrestErrors.from(response);
        }
    }

    static JsonObject body(WalkListingDetails details) {
        JsonObject body = new JsonObject();
        body.addProperty("pet_name", details.petName());
        body.addProperty("pet_species", details.species().databaseValue());
        body.addProperty("starts_at", details.startsAt().toString());
        body.addProperty("duration_minutes", details.durationMinutes());
        body.addProperty("price_per_hour", details.pricePerHour());
        body.addProperty("city", details.city());
        ListingLocation area = details.area();
        if (area == null) {
            body.add("latitude", JsonNull.INSTANCE);
            body.add("longitude", JsonNull.INSTANCE);
            body.addProperty("location_name", "");
        } else {
            body.addProperty("latitude", area.latitude());
            body.addProperty("longitude", area.longitude());
            body.addProperty("location_name", area.name());
        }
        body.addProperty("notes", details.notes());
        if (details.petId().isPresent()) {
            body.addProperty("pet_id", details.petId().get().toString());
        } else {
            body.add("pet_id", JsonNull.INSTANCE);
        }
        return body;
    }

    @Override
    public byte[] petPhoto(AuthSession viewer, String path) {
        if (path == null || !PHOTO_PATH.matcher(path).matches()) {
            throw new az.miyav.common.error.ValidationException("validation.pet");
        }
        az.miyav.data.http.HttpBinaryExchange response = client.sendBinary("GET",
                "/storage/v1/object/authenticated/pets/" + path, viewer, null, null, Map.of());
        if (response.status() / 100 != 2) {
            throw new PersistenceException("network.unavailable");
        }
        return response.body();
    }

    private WalkListing single(HttpExchange response) {
        List<WalkListing> saved = listings(response);
        if (saved.isEmpty()) {
            throw new PersistenceException("network.unavailable");
        }
        return saved.get(0);
    }

    private List<WalkListing> listings(HttpExchange response) {
        if (response.status() / 100 != 2) {
            throw PostgrestErrors.from(response);
        }
        List<ListingRow> rows = client.gson().fromJson(response.body(), ROWS);
        List<WalkListing> result = new ArrayList<>();
        for (ListingRow row : rows == null ? List.<ListingRow>of() : rows) {
            ListingLocation area = row.latitude == null || row.longitude == null
                    || !ListingLocation.inArea(row.latitude, row.longitude)
                    ? null : new ListingLocation(row.latitude, row.longitude, row.location_name);
            WalkListingDetails details = new WalkListingDetails(row.pet_name, species(row.pet_species),
                    Timestamps.parse(row.starts_at), row.duration_minutes, row.price_per_hour, row.city, area, row.notes,
                    row.pet_id == null ? null : UUID.fromString(row.pet_id));
            result.add(new WalkListing(UUID.fromString(row.id), UUID.fromString(row.owner_id), details,
                    WalkListingStatus.fromDatabase(row.status), row.walker_id == null ? null : UUID.fromString(row.walker_id),
                    row.agreed_price_per_hour, row.created_at == null ? null : Timestamps.parse(row.created_at))
                    .withPetPhoto(row.pet_photo_path)
                    .withWalkerRating(row.walker_rating, row.walker_review)
                    .withCancellation(row.cancel_reason, row.cancelled_by == null ? null : UUID.fromString(row.cancelled_by),
                            row.cancelled_at == null ? null : Timestamps.parse(row.cancelled_at)));
        }
        return result;
    }

    private List<WalkOffer> offers(HttpExchange response) {
        if (response.status() / 100 != 2) {
            throw PostgrestErrors.from(response);
        }
        List<OfferRow> rows = client.gson().fromJson(response.body(), OFFER_ROWS);
        List<WalkOffer> result = new ArrayList<>();
        for (OfferRow row : rows == null ? List.<OfferRow>of() : rows) {
            result.add(new WalkOffer(UUID.fromString(row.id), UUID.fromString(row.listing_id), UUID.fromString(row.walker_id),
                    row.message, WalkOffer.Status.fromDatabase(row.status), row.price_per_hour,
                    row.created_at == null ? null : Timestamps.parse(row.created_at)));
        }
        return result;
    }

    private static PetSpecies species(String value) {
        try {
            return PetSpecies.fromDatabase(value);
        } catch (IllegalArgumentException exception) {
            return PetSpecies.OTHER;
        }
    }

    @Override
    public void requestCover(AuthSession session, UUID listingId, String method) {
        requireSession(session);
        JsonObject body = new JsonObject();
        body.addProperty("p_listing", listingId.toString());
        body.addProperty("p_method", method);
        rpc(session, "request_walk_cover", body);
    }

    @Override
    public List<WalkCoverRequest> pendingCovers(AuthSession session) {
        requireSession(session);
        HttpExchange response = client.send("POST", "/rest/v1/rpc/admin_walk_covers", session, "{}");
        if (response.status() / 100 != 2) {
            throw PostgrestErrors.from(response);
        }
        List<CoverRow> rows = client.gson().fromJson(response.body(), COVER_ROWS);
        List<WalkCoverRequest> result = new ArrayList<>();
        for (CoverRow row : rows == null ? List.<CoverRow>of() : rows) {
            result.add(new WalkCoverRequest(UUID.fromString(row.id), UUID.fromString(row.listing_id),
                    row.pet_name == null ? "" : row.pet_name, row.walk_total, row.cover_fee, row.method, row.status));
        }
        return result;
    }

    @Override
    public void receiveCover(AuthSession session, UUID id) {
        requireSession(session);
        JsonObject body = new JsonObject();
        body.addProperty("p_id", id.toString());
        rpc(session, "admin_receive_walk_cover", body);
    }

    private static void requireSession(AuthSession session) {
        if (session == null) {
            throw new AccessDeniedException("auth.required");
        }
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static final class ListingRow {
        String id;
        String owner_id;
        String pet_name;
        String pet_species;
        String starts_at;
        int duration_minutes;
        BigDecimal price_per_hour;
        String city;
        Double latitude;
        Double longitude;
        String location_name;
        String notes;
        String status;
        String walker_id;
        BigDecimal agreed_price_per_hour;
        String created_at;
        String pet_id;
        String pet_photo_path;
        Integer walker_rating;
        String walker_review;
        String cancel_reason;
        String cancelled_by;
        String cancelled_at;
    }

    private static final class RatingRow {
        String user_id;
        BigDecimal average;
        int ratings;
    }

    private static final class StatsRow {
        String user_id;
        BigDecimal average;
        int ratings;
        int completed;
    }

    private static final class WalletRow {
        Integer completed;
    }

    private static final class CoverRow {
        String id;
        String listing_id;
        String pet_name;
        BigDecimal walk_total;
        BigDecimal cover_fee;
        String method;
        String status;
    }

    private static final class OfferRow {
        String id;
        String listing_id;
        String walker_id;
        String message;
        String status;
        BigDecimal price_per_hour;
        String created_at;
    }
}
