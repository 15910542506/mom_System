# MOM Manufacturing Core (Java 17)

Dependency-light domain core for discrete manufacturing rules.

## Implemented

- Single-level BOM material requirement calculation with scrap allowance and upward quantity rounding.
- Multi-level BOM explosion across nested assemblies, with shared leaf-material consolidation and indirect-cycle detection.
- Tenant/material/date-aware released BOM revision selection, including invalid-range and overlapping-effective-period rejection.
- Duplicate material consolidation with unit consistency checks.
- Routing sequence/code uniqueness and deterministic sequence ordering.
- Standard capacity/labor minute calculation for a production lot.

## BOM revision contract

BomRevisionSelector selects only RELEASED revisions belonging to the requested tenant and material. Effective date bounds are inclusive; a null end date means open-ended. DRAFT and OBSOLETE revisions are never selected. Overlapping RELEASED periods for the same tenant/material fail closed. The selected revision's immutable structure snapshot can then be passed to MultiLevelBomExploder.

The domain selector is not a substitute for database constraints or transactional release governance. Persistence integration must prevent concurrent overlapping releases and enforce tenant/organization access at repository and service boundaries. Substitute materials, inventory availability/reservation, work-order transitions, reporting, quality, equipment, persistence and controllers remain follow-up work.

## Verify

mvn -B test (Java 17).
