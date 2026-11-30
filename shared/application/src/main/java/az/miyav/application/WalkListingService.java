package az.miyav.application;

import az.miyav.common.error.AccessDeniedException;
import az.miyav.common.error.ValidationException;
import az.miyav.common.time.TimeSource;
import az.miyav.domain.auth.AuthSession;
import az.miyav.domain.pet.PetSpecies;
import az.miyav.domain.repository.WalkListingRepository;
import az.miyav.domain.walk.MyWalks;
import az.miyav.domain.walk.WalkCoverRequest;
import az.miyav.domain.walk.WalkListing;
import az.miyav.domain.walk.WalkListingDetails;
import az.miyav.domain.walk.WalkListingStatus;
import az.miyav.domain.walk.MemberStats;
import az.miyav.domain.walk.WalkOffer;
import az.miyav.domain.walk.WalkerRating;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Pet walking listings: owners ask for a walk at a price per hour, walkers offer, the owner chooses.
 * The rules here give clear messages before a network call; RLS and the database functions enforce
 * the same rules on the server.
 */
public final class WalkListingService {
    private static final int MAX_MESSAGE = 500;
    private static final int MAX_REVIEW = 300;
    private static final int MAX_RATED_WALKERS = 100;
    private final WalkListingRepository listings;
    private final TimeSource time;

    public WalkListingService(WalkListingRepository listings, TimeSource time) {
        this.listings = listings;
        this.time = time;
    }

    /** The public board. Guests pass {@code null}. */
    public List<WalkListing> board(AuthSession viewer, PetSpecies species, String city, int limit, int offset) {
        if (limit < 1 || limit > 50 || offset < 0) {
            throw new ValidationException("validation.pet");
        }
        return listings.findOpen(species, city == null || city.isBlank() ? null : city, limit, offset, viewer);
    }

    /** Newest open walking listings, regardless of start time. */
    public List<WalkListing> recent(AuthSession viewer, int limit) {
        if (limit < 1 || limit > 50) {
            throw new ValidationException("validation.pet");
        }
        return listings.findRecent(limit, viewer);
    }

    /** Walking listings whose pet name, city or notes contain {@code search}. */
    public List<WalkListing> matching(AuthSession viewer, PetSpecies species, String city, String search, int limit, int offset) {
        if (limit < 1 || limit > 50 || offset < 0) {
            throw new ValidationException("validation.pet");
        }
        if (search == null || search.isBlank()) {
            return board(viewer, species, city, limit, offset);
        }
        return listings.findFiltered(species, city == null || city.isBlank() ? null : city, search.trim(), limit, offset, viewer);
    }

    public Optional<WalkListing> find(AuthSession viewer, UUID id) {
        return listings.findById(id, viewer);
    }

    /** The linked pet's photo on a listing; guests pass {@code null}. */
    public byte[] petPhoto(AuthSession viewer, String path) {
        return listings.petPhoto(viewer, path);
    }

    public List<WalkListing> mine(AuthSession session) {
        requireSession(session);
        return listings.findMine(session);
    }

    /** "Gəzintilərim": my requests with waiting offers, the offers I sent with their answer, and agreed walks. */
    public MyWalks myWalks(AuthSession session) {
        requireSession(session);
        List<WalkOffer> offers = listings.myOffers(session);
        List<WalkListing> all = listings.findMine(session, offers);
        Map<UUID, WalkOffer> byListing = new HashMap<>();
        for (WalkOffer offer : offers) {
            byListing.putIfAbsent(offer.listingId(), offer);
        }
        List<UUID> openOwned = new ArrayList<>();
        for (WalkListing listing : all) {
            if (listing.ownedBy(session.userId()) && listing.status() == WalkListingStatus.OPEN) {
                openOwned.add(listing.id());
            }
        }
        Map<UUID, Integer> pending = new HashMap<>();
        for (WalkOffer offer : listings.offersForListings(session, openOwned)) {
            if (offer.pending()) {
                pending.merge(offer.listingId(), 1, Integer::sum);
            }
        }
        return new MyWalks(session.userId(), all, byListing, pending);
    }

    public WalkListing publish(AuthSession session, WalkListingDetails details) {
        requireSession(session);
        details.requireBookable(time.now());
        return listings.create(session, details);
    }

    public WalkListing update(AuthSession session, WalkListing listing, WalkListingDetails details) {
        requireOwner(session, listing);
        if (listing.status() != WalkListingStatus.OPEN) {
            throw new ValidationException("walk.listing_closed");
        }
        details.requireBookable(time.now());
        return listings.update(session, listing.id(), details);
    }

    /** Permanently removes a cancelled or completed listing owned by the caller. */
    public void deleteArchived(AuthSession session, WalkListing listing) {
        requireOwner(session, listing);
        if (listing.status() != WalkListingStatus.CANCELLED || listing.walkerId().isPresent()) {
            throw new ValidationException("listing.delete_closed");
        }
        listings.deleteOwned(session, listing.id());
    }

    public void cancelWithReason(AuthSession session, WalkListing listing, String reason) {
        requireSession(session);
        if (!listing.ownedBy(session.userId()) && !listing.walkedBy(session.userId())) {
            throw new AccessDeniedException("access.owner");
        }
        String text = reason == null ? "" : reason.trim();
        if (listing.status() == WalkListingStatus.ASSIGNED && text.length() < 3) {
            throw new ValidationException("validation.walk_notes");
        }
        listings.cancelWithReason(session, listing.id(), text);
    }

    public void reopen(AuthSession session, WalkListing listing) {
        requireOwner(session, listing);
        if (listing.status() != WalkListingStatus.CANCELLED) {
            throw new ValidationException("listing.delete_closed");
        }
        listings.reopen(session, listing.id());
    }

    public void cancel(AuthSession session, WalkListing listing) {
        requireOwner(session, listing);
        if (!listing.status().active()) {
            throw new ValidationException("walk.listing_closed");
        }
        listings.cancel(session, listing.id());
    }

    public void complete(AuthSession session, WalkListing listing) {
        requireSession(session);
        if (!listing.ownedBy(session.userId()) && !listing.walkedBy(session.userId())) {
            throw new AccessDeniedException("access.owner");
        }
        if (!listing.completable(time.now())) {
            throw new ValidationException("walk.listing_closed");
        }
        listings.complete(session, listing.id());
    }

    /**
     * Sends or updates the walker's offer. {@code pricePerHour} is the walker's own price (for example 20 ₼
     * when the owner asked 10 ₼); null accepts the owner's price. Re-sending after a withdrawal is allowed.
     */
    public UUID offer(AuthSession session, WalkListing listing, BigDecimal pricePerHour, String message) {
        requireSession(session);
        if (listing.ownedBy(session.userId())) {
            throw new ValidationException("walk.own_listing");
        }
        if (!listing.acceptsOffers(time.now())) {
            throw new ValidationException("walk.listing_closed");
        }
        BigDecimal price = pricePerHour == null
                ? listing.details().pricePerHour()
                : WalkListingDetails.requireValidPrice(pricePerHour);
        String text = message == null ? "" : message.trim();
        if (text.length() > MAX_MESSAGE) {
            throw new ValidationException("validation.walk_notes");
        }
        return listings.offer(session, listing.id(), price, text);
    }

    public void withdraw(AuthSession session, WalkOffer offer) {
        requireSession(session);
        if (!offer.walkerId().equals(session.userId())) {
            throw new AccessDeniedException("access.owner");
        }
        if (!offer.pending()) {
            throw new ValidationException("walk.offer_closed");
        }
        listings.withdraw(session, offer.id());
    }

    public List<WalkOffer> offersFor(AuthSession session, WalkListing listing) {
        requireOwner(session, listing);
        return listings.offersFor(session, listing.id());
    }

    /** The offer the signed-in walker sent for this listing, if any. */
    public Optional<WalkOffer> myOfferFor(AuthSession session, WalkListing listing) {
        requireSession(session);
        return listings.myOffers(session).stream()
                .filter(offer -> offer.listingId().equals(listing.id()))
                .findFirst();
    }

    public List<WalkOffer> myOffers(AuthSession session) {
        requireSession(session);
        return listings.myOffers(session);
    }

    /** The owner accepts one walker (the others are declined) or declines this offer. */
    public void respond(AuthSession session, WalkListing listing, WalkOffer offer, boolean accept) {
        requireOwner(session, listing);
        if (!offer.listingId().equals(listing.id())) {
            throw new ValidationException("walk.offer_closed");
        }
        if (listing.status() != WalkListingStatus.OPEN) {
            throw new ValidationException("walk.listing_closed");
        }
        if (!offer.pending()) {
            throw new ValidationException("walk.offer_closed");
        }
        listings.respond(session, offer.id(), accept);
    }

    /** The owner rates the walker of a completed walk once: 1–5 stars and an optional comment. */
    public void rate(AuthSession session, WalkListing listing, int stars, String review) {
        requireOwner(session, listing);
        if (stars < 1 || stars > 5) {
            throw new ValidationException("validation.walk_rating");
        }
        String text = review == null ? "" : review.trim();
        if (text.length() > MAX_REVIEW) {
            throw new ValidationException("validation.walk_review");
        }
        if (listing.walkerRating().isPresent()) {
            throw new ValidationException("walk.already_rated");
        }
        if (!listing.rateableBy(session.userId())) {
            throw new ValidationException("walk.listing_closed");
        }
        listings.rate(session, listing.id(), stars, text);
    }

    /** Ratings keyed by walker; walkers without any rating are absent. */
    public Map<UUID, WalkerRating> walkerRatings(AuthSession session, Collection<UUID> walkerIds) {
        requireSession(session);
        Set<UUID> unique = new LinkedHashSet<>(walkerIds);
        if (unique.isEmpty()) {
            return Map.of();
        }
        if (unique.size() > MAX_RATED_WALKERS) {
            throw new ValidationException("validation.pet");
        }
        Map<UUID, WalkerRating> result = new HashMap<>();
        for (WalkerRating rating : listings.walkerRatings(session, unique)) {
            result.put(rating.walkerId(), rating);
        }
        return result;
    }

    /**
     * Public rating and completed walks for these members. Figures that must stay hidden are omitted.
     * Guests may pass a null viewer. This is the only aggregation; callers must not recompute it.
     */
    public Map<UUID, MemberStats> memberStats(AuthSession viewer, Collection<UUID> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Map.of();
        }
        Map<UUID, MemberStats> result = new LinkedHashMap<>();
        for (MemberStats stats : listings.memberStats(viewer, userIds)) {
            if (stats.showRating() || stats.showCompleted()) {
                result.put(stats.userId(), stats);
            }
        }
        return result;
    }

    /** One member's public rating and completed walks. Absent when both figures are empty. */
    public Optional<MemberStats> memberStats(AuthSession viewer, UUID userId) {
        if (userId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(memberStats(viewer, List.of(userId)).get(userId));
    }

    /** Owner pays the agreed walk plus the flat cover, by M10 or card. The server stores the amount. */
    public void requestCover(AuthSession session, WalkListing listing, String method) {
        requireOwner(session, listing);
        if (listing.status() != WalkListingStatus.ASSIGNED) {
            throw new ValidationException("walk.listing_closed");
        }
        if (!"m10".equals(method) && !"card".equals(method)) {
            throw new ValidationException("premium.method");
        }
        listings.requestCover(session, listing.id(), method);
    }

    public List<WalkCoverRequest> pendingCovers(AuthSession session) {
        requireSession(session);
        return listings.pendingCovers(session);
    }

    public void receiveCover(AuthSession session, UUID id) {
        requireSession(session);
        listings.receiveCover(session, id);
    }

    private static void requireOwner(AuthSession session, WalkListing listing) {
        requireSession(session);
        if (!listing.ownedBy(session.userId())) {
            throw new AccessDeniedException("access.owner");
        }
    }

    private static void requireSession(AuthSession session) {
        if (session == null) {
            throw new AccessDeniedException("auth.required");
        }
    }
}
