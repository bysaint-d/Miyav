# OOP map

The class diagram is the Android domain in `shared/domain`, which this module executes.

```mermaid
classDiagram
    class Pet {
        <<abstract>>
        +species()
        +defaultCareProfile()
    }
    class Dog
    class Cat
    class Bird
    class OtherPet
    class PetFactory
    class CommissionSchedule
    class MoneyQuote
    class BookingStatus
    class TestPaymentGateway
    class MatingListing
    Pet <|-- Dog
    Pet <|-- Cat
    Pet <|-- Bird
    Pet <|-- OtherPet
    PetFactory --> Pet
    CommissionSchedule --> MoneyQuote
    MatingListing --> Pet
```

`Main` builds a published dog, quotes 30 AZN at a supplied 1000 basis-point rule, walks the booking status to paid, and records a test charge.
