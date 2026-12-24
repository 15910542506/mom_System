# MOM Manufacturing Core (Java 17)

Dependency-light domain core for discrete manufacturing rules. This module is deliberately separate from persistence and HTTP adapters so calculations can be verified independently.

## Implemented

- Single-level BOM material requirement calculation with scrap allowance and upward quantity rounding.
- Multi-level BOM explosion across nested assemblies, with shared leaf-material consolidation and indirect-cycle detection.
- Duplicate material consolidation with unit consistency checks.
- Routing sequence/code uniqueness and deterministic sequence ordering.
- Standard capacity/labor minute calculation for a production lot.

## Multi-level BOM contract

MultiLevelBomExploder consumes a complete, immutable BOM snapshot as parent/component rows. Each row's quantity is the component quantity per parent; scrap is applied at that relationship. Intermediate assemblies are recursively expanded and only leaf materials appear in the requirement result. Quantities are accumulated before return, with upward rounding at the requested precision. A repeated material with conflicting units or any indirect cycle fails closed.

This core does not yet select effective revisions or substitute materials. The caller must resolve one valid BOM revision/effective-date snapshot before invoking the calculator. Inventory availability/reservation, work-order transitions, reporting, quality, equipment, persistence, tenant-scoped repositories and controllers remain follow-up work. Production integration must enforce tenant and organization scope at repository/service boundaries.

## Verify

mvn -B test (Java 17).
