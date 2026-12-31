#!/usr/bin/env python3
"""Zero-dependency YAML sanity checker (fallback when PyYAML is unavailable).

Validates:
  - No tab characters used for indentation (forbidden by YAML 1.2)
  - No duplicate keys within the same mapping scope
  - No malformed anchors (&name) / aliases (*name) or unresolved aliases
  - Basic multi-line block scalar (| / >) indentation checks
  - Balanced single/double quotes on single-line scalar values
  - Required top-level GitHub Actions workflow keys (name, on, jobs) when checking workflows
"""
import re
import sys
from pathlib import Path

KEY_RE = re.compile(r"^([ ]*)(-\s+)?([\"']?[A-Za-z0-9_.-]+[\"']?)\s*:(.*)$")
ANCHOR_RE = re.compile(r"(?:^|[\s\[,])&(?!&)([^\s&,\]\}]+)")
ALIAS_RE = re.compile(r"(?:^|[\s\[,])\*(?!\*)([^\s,\]\}\./]+)")
VALID_IDENT_RE = re.compile(r"^[A-Za-z0-9_-]+$")
BLOCK_SCALAR_RE = re.compile(r"^[|>][+-]?[0-9]*$")
QUOTED_RE = re.compile(r"'[^']*'|\"(?:\\.|[^\"])*\"")
EXPR_RE = re.compile(r"\$\{\{.*?\}\}")


def _strip_non_yaml_tokens(line: str) -> str:
    """Strip quoted strings, GitHub Actions expressions, and unquoted inline comments."""
    cleaned = QUOTED_RE.sub("", line)
    cleaned = EXPR_RE.sub("", cleaned)
    # Remove inline comment preceded by whitespace
    hash_idx = cleaned.find(" #")
    if hash_idx != -1:
        cleaned = cleaned[:hash_idx]
    return cleaned


def check_yaml(path: Path) -> list[str]:
    errors: list[str] = []
    if not path.exists():
        return [f"File not found: {path}"]

    text = path.read_text(encoding="utf-8")
    lines = text.splitlines()

    anchors: set[str] = set()
    aliases: list[tuple[int, str]] = []
    top_keys: set[str] = set()
    # Stack of (indent, dict_of_seen_keys)
    mapping_stack: list[tuple[int, set[str]]] = []
    in_block_scalar_indent: int | None = None

    for idx, raw in enumerate(lines, start=1):
        # Skip empty or full-line comment lines
        stripped = raw.strip()
        if not stripped or stripped.startswith("#"):
            continue

        # Indentation measurement
        indent = len(raw) - len(raw.lstrip(" \t"))
        leading = raw[:indent]
        if "\t" in leading:
            errors.append(f"Line {idx}: tab character used for indentation")
            continue

        # Inside a literal/folded block scalar?
        if in_block_scalar_indent is not None:
            if indent > in_block_scalar_indent:
                continue
            in_block_scalar_indent = None

        # Validate anchors / aliases outside quoted strings, expressions, and comments
        sanitized = _strip_non_yaml_tokens(raw)
        is_if_expr = bool(re.match(r"^\s*(?:-\s+)?if\s*:", raw))
        if not is_if_expr:
            for m in ANCHOR_RE.finditer(sanitized):
                name = m.group(1)
                if not VALID_IDENT_RE.match(name):
                    errors.append(f"Line {idx}: malformed anchor '&{name}'")
                elif name in anchors:
                    errors.append(f"Line {idx}: duplicate anchor '&{name}'")
                else:
                    anchors.add(name)

            for m in ALIAS_RE.finditer(sanitized):
                name = m.group(1)
                # Ignore path globs such as *.apk, *.jks, *.sarif
                end_pos = m.end()
                if end_pos < len(sanitized) and sanitized[end_pos] in "./":
                    continue
                if not VALID_IDENT_RE.match(name):
                    errors.append(f"Line {idx}: malformed alias '*{name}'")
                else:
                    aliases.append((idx, name))

        km = KEY_RE.match(raw)
        if km:
            base_indent = len(km.group(1))
            is_seq_item = km.group(2) is not None
            key = km.group(3).strip("\"'")
            rest = km.group(4).strip()

            key_indent = base_indent + (len(km.group(2)) if is_seq_item else 0)

            # Sequence items start a new mapping scope at key_indent
            if is_seq_item:
                while mapping_stack and mapping_stack[-1][0] >= key_indent:
                    mapping_stack.pop()
                mapping_stack.append((key_indent, {key}))
            else:
                while mapping_stack and mapping_stack[-1][0] > key_indent:
                    mapping_stack.pop()
                if not mapping_stack or mapping_stack[-1][0] < key_indent:
                    mapping_stack.append((key_indent, set()))
                seen = mapping_stack[-1][1]
                if key in seen:
                    errors.append(f"Line {idx}: duplicate mapping key '{key}' at indent {key_indent}")
                else:
                    seen.add(key)

            if key_indent == 0:
                top_keys.add(key)

            # Block scalar start
            if BLOCK_SCALAR_RE.match(rest):
                in_block_scalar_indent = key_indent
                continue

            # Simple balanced-quote check on single-line values
            if rest and not rest.startswith("#"):
                # Strip inline comment only when preceded by whitespace and not inside quotes
                if (rest.startswith('"') and rest.count('"') == 1) or (
                    rest.startswith("'") and rest.count("'") == 1
                ):
                    errors.append(f"Line {idx}: unclosed quote in value for key '{key}'")

    for line_no, name in aliases:
        if name not in anchors:
            errors.append(f"Line {line_no}: unresolved alias '*{name}'")

    if "workflows" in path.parts:
        for req in ("name", "on", "jobs"):
            if req not in top_keys:
                errors.append(f"Missing required top-level GitHub Actions key: '{req}'")

    return errors


def main() -> int:
    target = Path(sys.argv[1] if len(sys.argv) > 1 else ".github/workflows/android.yml")
    errors = check_yaml(target)
    if errors:
        print(f"YAML SANITY CHECK FAILED ({target}):", file=sys.stderr)
        for e in errors:
            print(f"  - {e}", file=sys.stderr)
        return 1
    print(f"YAML SANITY CHECK PASSED ({target}): 0 errors (tabs, dup keys, anchors/aliases, block scalars, quotes, top-level keys).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
