package az.miyav.domain.repository;

import az.miyav.domain.auth.AuthSession;
import az.miyav.domain.location.GeoPoint;
import az.miyav.domain.pet.PetSpecies;
import az.miyav.domain.walk.WalkHistoryEntry;
import az.miyav.domain.walk.WalkPet;
import az.miyav.domain.walk.WalkSession;
import az.miyav.domain.walk.Walker;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WalkRepository {
    WalkSession start(AuthSession session, PetSpecies species, String petName, String message, double latitude, double longitude);

    /** Starts a walk with some of the caller's own pets and/or the pet of a walk job assigned to them. */
    WalkSession startWith(AuthSession session, List<UUID> petIds, UUID walkListingId, String message,
                          double latitude, double longitude);

    /** The pets on a walk; empty unless the caller is that walker or walking nearby. */
    List<WalkPet> pets(AuthSession session, UUID sessionId);

    WalkSession updateLocation(AuthSession session, double latitude, double longitude);

    WalkSession setStatus(AuthSession session, WalkSession.Status status);

    Optional<WalkSession> current(AuthSession session);

    /** Exact point of the assigned walker, only for the listing owner while that walk is live. */
    Optional<GeoPoint> ownerLive(AuthSession session, UUID listingId);

    List<Walker> nearby(AuthSession session);

    /** The caller's own walks, newest first. */
    default List<WalkHistoryEntry> history(AuthSession session, int limit, int offset) {
        throw new UnsupportedOperationException("history");
    }

    /** The recorded route of one of the caller's walks, in order. */
    default List<GeoPoint> route(AuthSession session, UUID sessionId) {
        throw new UnsupportedOperationException("route");
    }

    /** Removes a finished walk and its route from the caller's history. */
    default void deleteFromHistory(AuthSession session, UUID sessionId) {
        throw new UnsupportedOperationException("deleteFromHistory");
    }
}
