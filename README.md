# Sports Equipment Rental — Lab 6

## Overview

The application loads sports equipment from JSON and rental agreements from YAML. File paths are configured in `src/main/resources/app.properties`. `FileStorage<T>` selects the mapper from the file extension, while `DataLoader<T>` validates every loaded object, rejects duplicate identities, and continues when an individual file cannot be read.

## Validation and constructors

Validation rules that can be expressed with Jakarta Validation annotations are declared on entity fields and record components, so they are applied consistently to objects loaded by Jackson and to objects validated in tests. The constructors do not duplicate these checks: Jackson first creates objects through the annotated creator or record canonical constructor, and `DataLoader` then invokes Bean Validation; the cross-field rental-date invariant is handled by the class-level `@ValidRentalPeriod` constraint.

## Run

```bash
./gradlew clean test
./gradlew run
```

The sample data intentionally contains invalid records, duplicate identities, and a syntactically broken JSON file to demonstrate rejection and error handling.
