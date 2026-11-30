package az.miyav.domain.repository;

import az.miyav.domain.auth.AuthSession;
import az.miyav.domain.pet.PetSpecies;
import az.miyav.domain.walk.WalkCoverRequest;
import az.miyav.domain.walk.WalkListing;
import az.miyav.domain.walk.WalkListingDetails;
import az.miyav.domain.walk.WalkOffer;
import az.miyav.domain.walk.WalkerRating;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Walking listings and offers. Reads accept a {@code null} session for guests, who only see open,
 * upcoming listings; every write needs a signed-in session and is checked again by RLS.
 */
public interface WalkListingRepository {
    /** Open, upcoming listings, soonest first; {@code species} and {@code city} may be null. */
    List<WalkListing> findOpen(PetSpecies species, String city, int limit, int offset, AuthSession viewer);

    /** Open listings newest first, for the home feed. */
    default List<WalkListing> findRecent(int limit, AuthSession viewer) {
        return findOpen(null, null, limit, 0, viewer);
    }

    /** Same board as {@link #findOpen}, narrowed by pet name, city or notes. */
    default List<WalkListing> findFiltered(PetSpecies species, String city, String search, int limit, int offset, AuthSession viewer) {
        return findOpen(species, city, limit, offset, viewer);
    }

    Optional<WalkListing> findById(UUID id, AuthSession viewer);

    /** Listings I posted, walks assigned to me and listings I offered on. */
    List<WalkListing> findMine(AuthSession session);

    /** Same as {@link #findMine(AuthSession)} when the caller already read its own offers. */
    default List<WalkListing> findMine(AuthSession session, List<WalkOffer> myOffers) {
        return findMine(session);
    }

    WalkListing create(AuthSession session, WalkListingDetails details);

    WalkListing update(AuthSession session, UUID listingId, WalkListingDetails details);

    void cancel(AuthSession session, UUID listingId);

    default void cancelWithReason(AuthSession session, UUID listingId, String reason) {
        throw new UnsupportedOperationException("cancelWithReason");
    }

    /** Puts a cancelled listing back to open. Completed walks stay closed. */
    default void reopen(AuthSession session, UUID listingId) {
        throw new UnsupportedOperationException("reopen");
    }

    /** Deletes one cancelled or completed listing owned by the caller. Zero rows is a failure. */
    default void deleteOwned(AuthSession session, UUID listingId) {
        throw new UnsupportedOperationException("deleteOwned");
    }

    void complete(AuthSession session, UUID listingId);

    List<WalkOffer> offersFor(AuthSession session, UUID listingId);

    List<WalkOffer> myOffers(AuthSession session);

    /** Offers on several of my listings in one call, for badges on my requests. */
    default List<WalkOffer> offersForListings(AuthSession session, java.util.Collection<UUID> listingIds) {
        List<WalkOffer> offers = new java.util.ArrayList<>();
        for (UUID listingId : listingIds) {
            offers.addAll(offersFor(session, listingId));
        }
        return offers;
    }

    /** Sends, updates or re-sends the walker's offer at their hourly price; it also appears in the chat. */
    UUID offer(AuthSession session, UUID listingId, BigDecimal pricePerHour, String message);

    void withdraw(AuthSession session, UUID offerId);

    void respond(AuthSession session, UUID offerId, boolean accept);

    /** The owner's one-time 1–5 star rating of the walker on a completed walk. */
    void rate(AuthSession session, UUID listingId, int stars, String review);

    /** Average ratings of these walkers; walkers nobody rated yet are missing from the result. */
    List<WalkerRating> walkerRatings(AuthSession session, java.util.Collection<UUID> walkerIds);

    /**
     * Rating and completed-walk counts. Guests pass a null session.
     * Users with neither figure are absent.
     */
    default java.util.List<az.miyav.domain.walk.MemberStats> memberStats(AuthSession session, java.util.Collection<UUID> userIds) {
        return java.util.List.of();
    }

    /** Owner records that they paid MIYAV the agreed walk total. {@code method} is {@code m10} or {@code card}. */
    void requestCover(AuthSession session, UUID listingId, String method);

    /** Pending cover payments. The server allows this only for an administrator. */
    java.util.List<WalkCoverRequest> pendingCovers(AuthSession session);

    /** Administrator marks one pending cover transfer as received. */
    void receiveCover(AuthSession session, UUID id);

    /** Photo of the pet on a listing the viewer can see; guests pass {@code null}. */
    default byte[] petPhoto(AuthSession viewer, String path) {
        throw new UnsupportedOperationException("petPhoto");
    }
}
