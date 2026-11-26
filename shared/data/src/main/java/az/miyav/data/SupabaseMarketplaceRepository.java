package az.miyav.data;

import az.miyav.common.error.AccessDeniedException;
import az.miyav.data.http.HttpExchange;
import az.miyav.domain.auth.AuthSession;
import az.miyav.domain.marketplace.CommissionSchedule;
import az.miyav.domain.marketplace.MatingListing;
import az.miyav.domain.marketplace.MatingSummary;
import az.miyav.domain.pet.PetSpecies;
import az.miyav.domain.repository.MarketplaceRepository;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class SupabaseMarketplaceRepository implements MarketplaceRepository {
    private static final Type RULES = new TypeToken<List<RuleRow>>() {
    }.getType();
    private static final Type MATING = new TypeToken<List<MatingRow>>() {
    }.getType();
    private final SupabaseClient client;

    public SupabaseMarketplaceRepository(SupabaseClient client) {
        this.client = client;
    }

    @Override
    public CommissionSchedule schedule() {
        HttpExchange response = client.send("GET",
                "/rest/v1/commission_rules?select=scope,category,provider_id,rate_bps,fixed_fee,active&active=eq.true",
                null, null);
        if (response.status() / 100 != 2) {
            throw PostgrestErrors.from(response);
        }
        List<RuleRow> rows = client.gson().fromJson(response.body(), RULES);
        List<CommissionSchedule.Rule> rules = new ArrayList<>();
        for (RuleRow row : rows == null ? List.<RuleRow>of() : rows) {
            rules.add(new CommissionSchedule.Rule(CommissionSchedule.Source.valueOf(row.scope.toUpperCase()),
                    row.category, row.provider_id == null ? null : UUID.fromString(row.provider_id),
                    row.rate_bps, row.fixed_fee, row.active));
        }
        return new CommissionSchedule(rules);
    }

    @Override
    public void saveGlobalCommission(AuthSession admin, int rateBps, BigDecimal fixedFee) {
        JsonObject body = new JsonObject();
        body.addProperty("p_rate_bps", rateBps);
        body.addProperty("p_fixed_fee", fixedFee);
        HttpExchange response = client.send("POST", "/rest/v1/rpc/admin_set_commission", admin, body.toString());
        if (response.status() / 100 != 2) {
            RuntimeException error = PostgrestErrors.from(response);
            if (error instanceof AccessDeniedException) {
                throw new AccessDeniedException("access.admin");
            }
            throw error;
        }
    }

    @Override
    public UUID publishMating(AuthSession session, MatingListing listing, double latitude, double longitude) {
        JsonObject body = new JsonObject();
        body.addProperty("pet_name", listing.petName());
        body.addProperty("breed", listing.breed());
        body.addProperty("species", listing.species().databaseValue());
        body.addProperty("age_months", listing.ageMonths());
        body.addProperty("sex", listing.sex().databaseValue());
        body.addProperty("weight_kg", listing.weightKg());
        body.addProperty("city", listing.city());
        body.addProperty("health_notes", listing.healthNotes());
        body.addProperty("vaccination_notes", listing.vaccinationNotes());
        body.addProperty("pedigree_notes", listing.pedigreeNotes());
        body.addProperty("description", listing.description());
        body.addProperty("available", listing.available());
        body.addProperty("latitude", latitude);
        body.addProperty("longitude", longitude);
        JsonArray photos = new JsonArray();
        listing.photoPaths().forEach(photos::add);
        body.add("photo_paths", photos);
        HttpExchange response = client.send("POST", "/rest/v1/mating_listings?select=id", session, body.toString(),
                java.util.Map.of("Prefer", "return=representation"));
        if (response.status() / 100 != 2) {
            throw PostgrestErrors.from(response);
        }
        List<IdRow> rows = client.gson().fromJson(response.body(), new TypeToken<List<IdRow>>() {
        }.getType());
        if (rows == null || rows.isEmpty()) {
            throw new az.miyav.common.error.PersistenceException("network.unavailable");
        }
        return UUID.fromString(rows.get(0).id);
    }

    @Override
    public List<MatingSummary> matingListings(String species, String city) {
        String query = "/rest/v1/mating_listings?select=id,pet_name,breed,species,age_months,city,available&available=eq.true&order=created_at.desc&limit=100";
        if (species != null && !species.isBlank()) {
            query += "&species=eq." + species;
        }
        if (city != null && !city.isBlank()) {
            query += "&city=eq." + java.net.URLEncoder.encode(city, java.nio.charset.StandardCharsets.UTF_8);
        }
        HttpExchange response = client.send("GET", query, null, null);
        if (response.status() / 100 != 2) {
            throw PostgrestErrors.from(response);
        }
        List<MatingRow> rows = client.gson().fromJson(response.body(), MATING);
        List<MatingSummary> result = new ArrayList<>();
        for (MatingRow row : rows == null ? List.<MatingRow>of() : rows) {
            result.add(new MatingSummary(UUID.fromString(row.id), row.pet_name, row.breed,
                    PetSpecies.fromDatabase(row.species), row.age_months, row.city, row.available));
        }
        return result;
    }

    private static final class RuleRow {
        String scope;
        String category;
        String provider_id;
        int rate_bps;
        BigDecimal fixed_fee;
        boolean active;
    }

    private static final class MatingRow {
        String id;
        String pet_name;
        String breed;
        String species;
        int age_months;
        String city;
        boolean available;
    }

    private static final class IdRow {
        String id;
    }
}
