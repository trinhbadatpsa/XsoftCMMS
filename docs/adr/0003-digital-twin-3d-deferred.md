# ADR-0003: Defer 3D Digital Twin Web Views

## Status
Deferred

## Context
The v7.0.0 web platform showcased browser-based 3D Digital Twin building visualizations. Embedding heavy WebGL/3D CAD assets and Sceneform models inside a field-service APK significantly increases binary size, memory footprint, and thermal load on mid-range maintenance tablets and phones.

## Decision
Defer full 3D Digital Twin BIM/CAD rendering. Provide lightweight AR Repair Guidance (`ArRepairScreen`) using optional ARCore availability checks with CameraX 2D preview and step-by-step projected Compose vector overlays.

## Consequences
- Predictable performance across Android 8.0+ (API 26+) handheld devices with zero crash risk on devices lacking ARCore.
- Full spatial BIM/CAD walkthroughs remain out of scope for the mobile build.

## Revisit Triggers
- Curated, decimated glTF equipment models (< 5 MB per asset) and on-site ARCore anchor calibration data become available.
- Target fleet devices standardize on ARCore-certified hardware with sufficient GPU headroom.

## Test coverage snapshot
- `ar` | 75.2% line | 54.2% branch | 2026-12-30
- `ui/ar` | 81.5% line | 52.0% branch | 2026-12-30

