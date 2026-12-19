"""Server-side Bearer authentication & token hygiene for Tier 2 Cloud AI Worker."""

from __future__ import annotations

import hmac
import os
from dataclasses import dataclass
from typing import Iterable, Optional, Set


MIN_TOKEN_LENGTH = 16
DISALLOWED_PLACEHOLDER_TOKENS = {
    "changeme",
    "default_token",
    "test_token_placeholder",
    "your_token_here",
    "1234567890123456",
}


@dataclass(frozen=True)
class AuthDecision:
    authenticated: bool
    subject: Optional[str]
    reason: str


class WorkerAuthenticator:
    """Validates Bearer tokens on the server side using constant-time comparison."""

    def __init__(self, configured_tokens: Optional[Iterable[str]] = None) -> None:
        raw_tokens: Iterable[str]
        if configured_tokens is not None:
            raw_tokens = configured_tokens
        else:
            env_val = os.environ.get("TIER2_WORKER_AUTH_TOKENS", "")
            raw_tokens = [tok.strip() for tok in env_val.split(",") if tok.strip()]

        self._valid_tokens: Set[str] = {
            tok
            for tok in raw_tokens
            if len(tok) >= MIN_TOKEN_LENGTH and tok.lower() not in DISALLOWED_PLACEHOLDER_TOKENS
        }

    @property
    def is_configured(self) -> bool:
        return len(self._valid_tokens) > 0

    def verify_authorization_header(self, authorization_header: Optional[str]) -> AuthDecision:
        if not self.is_configured:
            return AuthDecision(
                authenticated=False,
                subject=None,
                reason="OWNER_SETUP_REQUIRED: TIER2_WORKER_AUTH_TOKENS is not configured on the server.",
            )

        if not authorization_header:
            return AuthDecision(
                authenticated=False,
                subject=None,
                reason="Missing Authorization header.",
            )

        parts = authorization_header.strip().split(" ", 1)
        if len(parts) != 2 or parts[0].lower() != "bearer":
            return AuthDecision(
                authenticated=False,
                subject=None,
                reason="Authorization header must use Bearer scheme.",
            )

        presented = parts[1].strip()
        if len(presented) < MIN_TOKEN_LENGTH:
            return AuthDecision(
                authenticated=False,
                subject=None,
                reason="Bearer token rejected (invalid format).",
            )

        matched = False
        for candidate in self._valid_tokens:
            if hmac.compare_digest(presented.encode("utf-8"), candidate.encode("utf-8")):
                matched = True

        if not matched:
            return AuthDecision(
                authenticated=False,
                subject=None,
                reason="Unauthorized Bearer token.",
            )

        return AuthDecision(
            authenticated=True,
            subject="authorized_tier2_client",
            reason="Authenticated via server-side Bearer token.",
        )
