package az.miyav.domain.repository;

import az.miyav.domain.auth.AuthSession;
import az.miyav.domain.marketplace.CommissionSchedule;
import az.miyav.domain.marketplace.MatingListing;
import az.miyav.domain.marketplace.MatingSummary;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface MarketplaceRepository {
    CommissionSchedule schedule();

    void saveGlobalCommission(AuthSession admin, int rateBps, BigDecimal fixedFee);

    UUID publishMating(AuthSession session, MatingListing listing, double latitude, double longitude);

    List<MatingSummary> matingListings(String species, String city);
}
