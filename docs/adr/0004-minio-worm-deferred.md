# ADR-0004: Defer MinIO WORM Log Archiving

## Status
Deferred

## Context
The self-hosted v7.0.0 architecture archived immutable operation logs to a MinIO object store configured with Object Lock (WORM). This standalone Android build stores records directly in a custom named Cloud Firestore database under zero-trust per-user security rules.

## Decision
Defer MinIO WORM object archiving. Rely on Cloud Firestore security rules (including terminal-state locks on completed `workOrders`, ownership checks, and `updatedBy` stamping) and on-demand BM.QT.KT.04.03 report export from the device.

## Consequences
- Zero self-hosted storage infrastructure to maintain.
- True cryptographic legal-hold immutability (WORM) requires a server-side Cloud Storage Bucket Lock or automated export pipeline in a future release.

## Revisit Triggers
- Regulatory/ISO audit mandates multi-year immutable object-lock retention outside Firestore.
- Enterprise Cloud Storage export function (scheduled BigQuery / GCS Bucket Lock) is approved.

## Test coverage snapshot
- `data/repository` | 94.3% line | 99.2% branch | 2026-12-30
- `data/export` | 97.4% line | 82.1% branch | 2026-12-30

