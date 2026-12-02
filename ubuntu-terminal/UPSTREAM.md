# UbuntuTerminal integration

Source: https://github.com/AndroidEXL/UbuntuTerminal, revision
`7c2e8acc54701a60fe83c0572441818843d73c47` (v1.30).

The upstream project includes Termux terminal code (GPLv3) and PRoot binaries
(GPLv2+); see the upstream README for its notices and sources. Its bundled USB
libraries have their own license files in the source tree. Any distribution of
this combined application requires a review of the applicable licenses and
corresponding source obligations, including the native binaries. SketchDroid's
existing source-available license is not automatically changed by this module.

Resources are prefixed to avoid host conflicts. The upstream unauthenticated
localhost Android API/USB bridge and its default Telegram credentials are
removed/disabled in this integration; `dapi` reports that it is disabled.
The upstream PIN/fingerprint lock is also omitted in this integration.
The Ubuntu root filesystem is downloaded on the device on first use.
