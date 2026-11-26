# Implementation progress

Audit of `Documents/ChatGPT/Heyvan` (2026-11-26). The product in this repository is a native Android client (`android-app`), a JavaFX admin console (`desktop-app`), shared Java modules, a Next.js site, and Supabase migrations. The Expo application described in `docs/MIYAV_ARCHITECTURE.md` is not in this tree. Existing adoption, walks, NearMe, places, chat, wallet and auth were left in place.

## Done in this pass

- Bottom navigation labels are Home, Services, NearMe, Messages, Profile. Messages opens the existing inbox. Walk payments stay on Profile. NearMe stays the centre map.
- Services map categories: vet, shop, grooming, hotel, hospital, pharmacy, training, transport. No invented businesses were inserted.
- Dark palette in `values-night` and a day/night Material theme. Azerbaijani remains the default language.
- Marketplace domain: booking state machine, commission schedule (global, category, provider, promotion, fixed fee), overlap check, test payment type that refuses a live charge. Unit tests in `shared/domain`.
- Migration `supabase/migrations/20261126120000_marketplace_mating_commission.sql`: commission rules (seed 1000 basis points only as the initial row), mating listings/requests/reports, business hours, service categories, test payment ledger, `record_test_payment`. Not applied to the hosted database from this machine.
- Mating screen (profile) publishes a listing after a photo upload and can quote a walking price from `commission_rules`.
- Admin console: all place kinds, and a commission editor on Settings.
- `university-oop`: separate Java program (JDK 21 on this machine; course target is 22) with the requested types, `Main`, tests, UML and presentation notes.

## Not done, and not claimed

- The Expo app was not redesigned because it is not in this repository.
- Every existing screen was not redrawn. Navigation, the services map, a dark palette and the mating screen are the UI changes.
- Hosted Supabase was not migrated here, so mating publish and the commission editor fail until that migration is applied.
## Checks that were run

- `:shared:domain:test` passed.
- `:university-oop:test` passed.
- `:university-oop:run` printed platform 3.00 and provider 27.00 for a 30 AZN test payment.
- `:desktop-app:compileJava` passed.
- `:android-app:compileDebugJavaWithJavac` passed.
- A debug APK was not assembled in this pass.
- The new SQL migration was not applied to hosted Supabase.
- ESLint, Playwright, RLS and authentication tests were not run.
- Real card payments are intentionally absent. `record_test_payment` writes a simulator row.
