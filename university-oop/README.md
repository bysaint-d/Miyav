# MIYAV Java OOP module

This module does not define a second domain. `Main` and the test call the same classes the Android app uses in `shared/domain`:

- `Pet`, `Dog`, `Cat`, `Bird` through `PetFactory`
- `CommissionSchedule` and `MoneyQuote`
- `BookingStatus`
- `TestPaymentGateway`
- `MatingListing`

```
./gradlew :university-oop:test :university-oop:run
```

The machine has JDK 21. The course target is Java 22. The module compiles at release 21 because that is the installed JDK. The domain itself is the Android bytecode target, release 17.
