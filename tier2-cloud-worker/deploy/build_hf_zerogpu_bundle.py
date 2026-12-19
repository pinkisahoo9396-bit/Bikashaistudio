"""Builds a clean, secret-free BIKASH_TIER2_HF_ZEROGPU_SPACE_BUNDLE.zip for Hugging Face ZeroGPU."""

from __future__ import annotations

import hashlib
import json
import zipfile
from pathlib import Path
from typing import Any, Dict

WORKER_ROOT = Path(__file__).resolve().parents[1]
REPO_ROOT = WORKER_ROOT.parent

SKIP_DIRS = {
    "__pycache__",
    ".pytest_cache",
    ".git",
    "acceptance_evidence",
    "verification_outputs",
    ".venv",
    "venv",
}


def build_hf_zerogpu_bundle(
    worker_root: Path = WORKER_ROOT,
    output_zip: Path | None = None,
) -> Dict[str, Any]:
    bundle_path = output_zip or (worker_root.parent / "BIKASH_TIER2_HF_ZEROGPU_SPACE_BUNDLE.zip")
    readme_src = worker_root / "deploy" / "HF_SPACE_README.md"
    reqs_src = worker_root / "deploy" / "requirements-hf-zerogpu.txt"
    pkgs_src = worker_root / "deploy" / "packages.txt"

    written_entries = []
    with zipfile.ZipFile(bundle_path, "w", compression=zipfile.ZIP_DEFLATED) as zf:
        zf.write(readme_src, arcname="README.md")
        written_entries.append("README.md")
        zf.write(reqs_src, arcname="requirements.txt")
        written_entries.append("requirements.txt")
        if pkgs_src.exists():
            zf.write(pkgs_src, arcname="packages.txt")
            written_entries.append("packages.txt")

        for item in sorted(worker_root.rglob("*")):
            if item.is_dir():
                continue
            rel = item.relative_to(worker_root)
            if any(part in SKIP_DIRS for part in rel.parts):
                continue
            if item.suffix in {".pyc", ".pyo"} or item.name.startswith(".env"):
                continue
            rel_posix = rel.as_posix()
            if rel_posix == "README.md":
                zf.write(item, arcname="WORKER_README.md")
                written_entries.append("WORKER_README.md")
                continue
            if rel_posix == "requirements.txt":
                zf.write(item, arcname="requirements-docker.txt")
                written_entries.append("requirements-docker.txt")
                continue
            zf.write(item, arcname=rel_posix)
            written_entries.append(rel_posix)

    with zipfile.ZipFile(bundle_path, "r") as zf:
        corrupted = zf.testzip()
        if corrupted is not None:
            raise RuntimeError(f"Bundle zip integrity check failed on entry: {corrupted}")

    sha = hashlib.sha256(bundle_path.read_bytes()).hexdigest()
    return {
        "bundle_path": str(bundle_path),
        "size_bytes": bundle_path.stat().st_size,
        "entry_count": len(written_entries),
        "sha256": sha,
    }


if __name__ == "__main__":  # pragma: no cover
    print(json.dumps(build_hf_zerogpu_bundle(), indent=2))
