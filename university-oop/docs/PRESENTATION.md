# MIYAV — university presentation notes

## What this module is

`az.miyav.demo.Main` runs the Android domain in `shared/domain`. It is not a second copy of those classes.

## OOP requirements, with the class that shows them

| Idea | Where |
| --- | --- |
| Encapsulation | Private fields on `User`, `Booking`, `Payment` |
| Inheritance | `Customer`, `ServiceProvider`, `Admin` extend `User`; `Dog` and `Cat` extend `Pet` |
| Polymorphism | `WalkingService.book` refuses a cat; `VeterinaryService.book` adds a note |
| Abstraction | `User`, `Pet`, `Service` cannot be constructed |
| Interfaces | `Bookable`, `Payable`, `Rateable`, `Notifiable` |
| Constructors and overloading | `Customer(id, name)` and `Customer(id, name, city)` |
| Overriding | `role()`, `species()`, `book()` |
| super and this | Subclass constructors call `super`; `Customer` delegates with `this` |
| static and final | `Booking` sequence, `Payment.ENVIRONMENT`, `final class Admin` |
| Composition | A `Booking` owns its `Payment`, `Review` list and refers to a `Pet` |
| Collections | `Customer.pets`, `Payment.transactions` |
| Exceptions | `MarketplaceException` on a bad transition or a cat booked for a walk |
| Enums | `BookingStatus` |

## Demo script

1. Run `./gradlew :university-oop:run`.
2. Show the printed split: price 30, platform 3, provider 27.
3. Point out `Payment.ENVIRONMENT` is `test`. No card number exists in the program.
4. Run `./gradlew :university-oop:test` and show the invalid-transition test.

## What not to claim

This module does not replace the Android app. The Android app is the native client in `android-app`. Commission in production is the `commission_rules` table. The number 1000 in `Main` is the administrator's example configuration for the demo.
