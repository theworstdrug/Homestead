# Relay for Android

Download Relay-3.zip from the Homestead 2.1.0 release, extract it and install Relay.apk on your Android 7+ phone. The TV receiver is included in Homestead. No extra TV app is needed.

On a trusted home network, enable ADB debugging on the Fire TV. Open Homestead on the TV, then tap its name in Relay and approve the matching fingerprint on the TV. Relay remembers your last successful selection and reconnects by its installation ID. If your router blocks multicast DNS, tap Manual, enter the IPv4 address from Homestead’s Commands page and tap Connect. Tap Mirror and approve Android's screen capture prompt. Use landscape for best results. Tap Stop to end sharing. Volume support depends on your TV.

Mirror targets 720p at 30 fps over TCP 39841 using MediaProjection and H.264. Audio stays on the phone. Protected content may be blank. Actual latency and compatibility need testing on hardware. If connection fails, check Wi-Fi client isolation and network ADB on port 5555.

Homestead advertises its model, random installation ID and ADB port via local DNS-SD while running with debugging enabled. Discovery names and IDs are not proof of identity. ADB gives the phone shell privileges. Approve only known devices and disable debugging when unused. Classic ADB sends the session key in cleartext, so even though video frames use AES-GCM, network observers could recover the screen. Avoid shared networks and hide sensitive notifications.

Tap Updates to check the latest GitHub release for a newer Relay ZIP. The phone installer requires confirmation. Keep the phone APK inside Relay-<versionCode>.zip because older TVs select the first APK asset.

## Development

Run bash build.sh from remote with JAVA_HOME pointing to JDK 17 and ANDROID_HOME pointing to SDK 35 with build-tools 35.0.0. The script runs JVM tests, builds and verifies a development APK. Keep the same phone signing key for upgrades. Never use it for the TV.

## TV releases

Build with the existing Homestead release key per the root README. With gh authenticated and aapt and apksigner on PATH, run bash tools/publish-2.1.sh from the project root to verify the signed TV APK and publish the existing draft.
