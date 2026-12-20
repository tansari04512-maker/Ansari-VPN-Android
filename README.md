# Ansari VPN for Android

An Android client project for the Ansari VPN service.

## Current status

The initial Android application structure and a starter interface are in place. GitHub Actions is configured to build a debug APK and upload it as a workflow artifact.

## DNS

The planned resolver is Google Public DNS:
- Hostname: `dns.google`
- IPv4: `8.8.8.8` and `8.8.4.4`

DNS is not a VPN server and does not create an encrypted tunnel. A reachable VPN gateway and a supported tunnel implementation with valid server credentials are still required before Connect can provide real VPN connectivity.

## Build

GitHub Actions runs `gradle assembleDebug` on pushes to `main`. The generated APK is uploaded as the `ansari-vpn-debug` workflow artifact.
