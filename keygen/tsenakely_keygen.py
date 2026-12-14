#!/usr/bin/env python3
"""
Tsenakely Offline License Key Generator (Keygen)
Plans:
  1) 1 Volana (1V)    - 30 andro
  2) 3 Volana (3V)    - 90 andro
  3) 1 Taona  (1T)    - 365 andro
  4) Mandrakizay (MK) - Tsy misy fetrany

Uses:
  1 -> Indray ampiasaina
  3 -> Azo ampiasaina hatramin'ny 3
"""

import hashlib
import secrets
import sys

ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
SECRET_SALT = "TSENAKELY2026"

PLANS = {
    "1": ("1V", "1 Volana (30 andro)"),
    "2": ("3V", "3 Volana (90 andro)"),
    "3": ("1T", "1 Taona (365 andro)"),
    "4": ("MK", "Mandrakizay"),
}


def compute_signature(tier_and_uses: str, nonce: str) -> str:
    payload = f"TSN-KEY-V2:{tier_and_uses.upper()}:{nonce.upper()}:{SECRET_SALT}"
    return hashlib.sha256(payload.encode("utf-8")).hexdigest().upper()[:6]


def generate_key(tier_code: str, max_uses: int) -> str:
    uses = 3 if max_uses >= 3 else 1
    nonce = "".join(secrets.choice(ALPHABET) for _ in range(4))
    tier_and_uses = f"{tier_code}{uses}"
    sig = compute_signature(tier_and_uses, nonce)
    return f"TSN-{tier_and_uses}-{nonce}-{sig}"


def main() -> None:
    if len(sys.argv) >= 3:
        plan_choice = sys.argv[1]
        uses_choice = int(sys.argv[2])
        count = int(sys.argv[3]) if len(sys.argv) >= 4 else 1
    else:
        print("=== TSENAKELY KEYGEN ===")
        print("1) 1 Volana (30 andro)")
        print("2) 3 Volana (90 andro)")
        print("3) 1 Taona (365 andro)")
        print("4) Mandrakizay")
        plan_choice = input("Safidy (1-4): ").strip()
        uses_input = input("Fampiasana (1 sa 3): ").strip()
        uses_choice = 3 if uses_input == "3" else 1
        count_input = input("Firy ny kaody hamboarina? [1]: ").strip()
        count = int(count_input) if count_input.isdigit() and int(count_input) > 0 else 1

    if plan_choice not in PLANS:
        print("Safidy tsy mety (1-4 ihany).")
        sys.exit(1)

    tier_code, label = PLANS[plan_choice]
    uses = 3 if uses_choice >= 3 else 1
    print(f"\nKarazana: {label} | Fampiasana: {uses}")
    print("-" * 36)
    for _ in range(count):
        print(generate_key(tier_code, uses))


if __name__ == "__main__":
    main()
