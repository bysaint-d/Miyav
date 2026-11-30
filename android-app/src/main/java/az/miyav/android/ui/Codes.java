package az.miyav.android.ui;

import az.miyav.android.R;

public final class Codes {
    private Codes() {
    }

    public static int text(String code) {
        if (code == null) {
            return R.string.error_generic;
        }
        return switch (code) {
            case "auth.failed" -> R.string.auth_failed;
            case "auth.suspended" -> R.string.auth_suspended;
            case "auth.confirmation_required" -> R.string.auth_confirmation_required;
            case "auth.profile_unavailable" -> R.string.auth_profile_unavailable;
            case "auth.unavailable" -> R.string.auth_unavailable;
            case "auth.session_expired" -> R.string.auth_session_expired;
            case "auth.link_invalid" -> R.string.auth_link_invalid;
            case "auth.same_password" -> R.string.auth_same_password;
            case "auth.current_password" -> R.string.auth_current_password;
            case "auth.user_exists" -> R.string.auth_user_exists;
            case "auth.rate_limited" -> R.string.auth_rate_limited;
            case "auth.reset_sent" -> R.string.auth_reset_sent;
            case "auth.check_email" -> R.string.auth_check_email;
            case "auth.required" -> R.string.auth_required;
            case "auth.google_unavailable" -> R.string.auth_google_unavailable;
            case "telegram.not_deployed" -> R.string.guest_telegram_unavailable;
            case "config.missing" -> R.string.config_missing;
            case "config.rejected" -> R.string.config_rejected;
            case "network.unavailable" -> R.string.network_unavailable;
            case "validation.email" -> R.string.validation_email;
            case "validation.password" -> R.string.validation_password;
            case "validation.name" -> R.string.validation_name;
            case "validation.profile" -> R.string.validation_profile;
            case "validation.pet" -> R.string.validation_pet;
            case "validation.city" -> R.string.validation_city;
            case "adoption.own_listing" -> R.string.adoption_own_listing;
            case "adoption.listing_unavailable" -> R.string.adoption_listing_unavailable;
            case "adoption.already_accepted" -> R.string.adoption_already_accepted;
            case "adoption.duplicate" -> R.string.adoption_duplicate;
            case "adoption.not_pending" -> R.string.adoption_not_pending;
            case "adoption.pet_mismatch" -> R.string.adoption_pet_mismatch;
            case "access.admin" -> R.string.access_admin;
            case "access.owner" -> R.string.access_owner;
            case "schema.not_ready" -> R.string.schema_not_ready;
            case "location.denied" -> R.string.location_denied;
            case "location.unavailable" -> R.string.location_unavailable;
            case "location.out_of_area" -> R.string.location_out_of_area;
            case "media.too_large" -> R.string.media_too_large;
            case "pet.photo_required" -> R.string.pet_photo_required;
            case "pet.photo_limit" -> R.string.pet_photo_limit;
            case "sync.offline" -> R.string.sync_offline;
            case "validation.bio" -> R.string.validation_bio;
            case "validation.phone" -> R.string.validation_phone;
            case "validation.phone_required" -> R.string.validation_phone_required;
            case "pet.location_required" -> R.string.pet_location_required;
            case "walk.no_session" -> R.string.walk_no_session;
            case "walk.species_required" -> R.string.walk_species_required;
            case "walk.text" -> R.string.walk_text;
            case "validation.walk_pet" -> R.string.validation_walk_pet;
            case "validation.walk_duration" -> R.string.validation_walk_duration;
            case "validation.walk_price" -> R.string.validation_walk_price;
            case "validation.walk_notes" -> R.string.validation_walk_notes;
            case "validation.walk_time" -> R.string.validation_walk_time;
            case "walk.listing_closed" -> R.string.walk_listing_closed;
            case "walk.offer_closed" -> R.string.walk_offer_closed;
            case "walk.own_listing" -> R.string.walk_own_listing;
            case "walk.offer_exists" -> R.string.walk_offer_exists;
            case "chat.text" -> R.string.chat_text;
            case "walk.pet_required" -> R.string.walk_pet_required;
            case "walk.pet_limit" -> R.string.walk_pet_limit;
            case "petprofile.name" -> R.string.petprofile_name;
            case "petprofile.breed" -> R.string.petprofile_breed;
            case "petprofile.age" -> R.string.petprofile_age;
            case "petprofile.weight" -> R.string.petprofile_weight;
            case "petprofile.notes" -> R.string.petprofile_notes;
            case "chat.rate_limited" -> R.string.chat_rate_limited;
            case "chat.unavailable", "chat.forbidden" -> R.string.chat_unavailable;
            case "chat.photo" -> R.string.chat_photo_invalid;
            case "chat.own_listing" -> R.string.chat_own_listing;
            case "account.admin" -> R.string.account_admin;
            case "account.delete_failed" -> R.string.account_delete_failed;
            case "listing.delete_failed", "listing.delete_closed" -> R.string.listing_delete_failed;
            case "report.reason" -> R.string.report_reason;
            case "report.self" -> R.string.report_self;
            case "report.rate_limited" -> R.string.report_rate_limited;
            case "chat.blocked" -> R.string.chat_blocked;
            case "walk.pet_not_own" -> R.string.walk_pet_not_own;
            case "walk.still_open" -> R.string.walk_still_open;
            case "auth.terms_required" -> R.string.auth_terms_required;
            case "premium.listing" -> R.string.premium_error_listing;
            case "premium.method" -> R.string.premium_error_method;
            case "premium.receipt" -> R.string.premium_error_receipt;
            case "premium.pending" -> R.string.premium_error_pending;
            case "premium.limit" -> R.string.premium_error_limit;
            case "premium.closed" -> R.string.premium_error_closed;
            case "validation.walk_rating" -> R.string.validation_walk_rating;
            case "validation.walk_review" -> R.string.validation_walk_review;
            case "walk.already_rated" -> R.string.walk_already_rated;
            case "payout.holder" -> R.string.payout_error_holder;
            case "payout.bank" -> R.string.payout_error_bank;
            case "payout.iban" -> R.string.payout_error_iban;
            case "payout.agreement" -> R.string.payout_error_agreement;
            case "withdrawal.payout" -> R.string.wallet_hint_payout;
            case "withdrawal.agreement" -> R.string.withdrawal_error_agreement;
            case "withdrawal.pending" -> R.string.wallet_hint_pending;
            case "withdrawal.minimum" -> R.string.withdrawal_error_minimum_plain;
            case "withdrawal.balance" -> R.string.withdrawal_error_balance;
            case "withdrawal.limit" -> R.string.premium_error_limit;
            case "withdrawal.closed" -> R.string.withdrawal_error_closed;
            default -> R.string.error_generic;
        };
    }
}
