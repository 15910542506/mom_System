# MOM Manufacturing Core (Java 17)

Dependency-light domain core for discrete manufacturing rules. This module is deliberately separate from persistence and HTTP adapters so calculations can be verified independently.

## Implemented

- Single-level BOM material requirement calculation with scrap allowance and upward quantity rounding.
- Duplicate material consolidation with unit consistency checks.
- Routing sequence/code uniqueness and deterministic sequence ordering.
- Standard capacity/labor minute calculation for a production lot.

## Not yet implemented

This is not a complete manufacturing module and does not expose production APIs. Multi-level BOM explosion, effective dates/engineering revisions, substitutes, inventory availability/reservation, work-order state transitions, reporting, quality, equipment, persistence, tenant-scoped repositories and controllers remain follow-up work. Production integration must enforce tenant and organization scope at repository/service boundaries.

## Verify

`mvn -B test` (Java 17).
