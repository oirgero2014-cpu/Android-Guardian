# Guardian 0.22.51 independent audio

Preserve the existing Xiaomi Focus build and all previous patches. Proposed application ID: org.androidguardian.app.independentaudio; versionCode 123. Do not change the installed legacy app.

Audio requirements: independent internal volume; booster 0–100% additional amplitude (1–2x, maximum +6.02 dB before limiting); limiter to avoid digital clipping; preserve Bluetooth routing and existing recorder controls. Apply DSP only to supported audio sessions, without changing system stream volume. Verify actual device behavior; external sessions may not support effects.

Release gate: persistent signing key held securely outside the repository, package and certificate verification, unit tests, lint, APK build and device testing. Never commit private keys or passwords. Existing app data remains untouched; the independent package starts with its own data.
