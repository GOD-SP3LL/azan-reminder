# Security Policy

## Supported Versions

| Version | Supported          |
| ------- | ------------------ |
| 2.0.x   | :white_check_mark: |
| 1.1.x   | :white_check_mark: |
| < 1.1.0 | :x:                |

## Reporting a Vulnerability

Security and user privacy are foundational principles of Azan Reminder:
- **100% On-Device:** All astronomical calculations, prayer times, compass headings, and notification schedules run entirely on-device. No telemetry, user data, or location coordinates are ever transmitted to external servers.
- **Zero Third-Party SDKs:** The application does not include any third-party advertising, analytics, or behavioral tracking SDKs.
- **Signing Keystore Safety:** Release keystores and private credentials are never committed to this repository. Builds are signed securely using environment variables.

If you discover a security vulnerability, please do NOT open a public issue. Instead, report it privately by contacting the maintainer at `mohdhashirkm@gmail.com`.
