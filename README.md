# Dhwani AI Android starter

A native Android starter app for local ESP32 LED control. It does not require Termux or a Flask bridge.

## What it does
- Manual ON/OFF controls for four LEDs on GPIO 27, 26, 25, and 32.
- Android speech recognition for simple Hindi/English commands.
- Lets you enter the ESP32 IP address and checks `/status`.
- Sends requests to `/led?id=N&state=on|off`.

## ESP32 firmware compatibility
The ESP32 must already run firmware that exposes:
- `GET /status`
- `GET /led?id=1&state=on` (IDs 1–4; state `on` or `off`)

Default IP shown is `192.168.4.1`; replace it with the ESP32's current IP address.

## Build without Termux
1. Create a GitHub account if you do not already have one.
2. Create a new repository and upload the contents of this project.
3. Open the **Actions** tab and run **Build Dhwani AI APK**.
4. When the workflow finishes, open the run and download the `DhwaniAI-debug-apk` artifact.
5. Install the APK on your Android phone. Android may ask you to allow installation from the browser/file manager.

## Important network/security notes
- Phone and ESP32 must be on the same local Wi-Fi/hotspot.
- This starter uses HTTP on the local network because the existing ESP32 firmware uses HTTP. The Android app itself is not an HTTPS website.
- A hosted HTTPS website is a separate deployment. A public HTTPS page cannot automatically bypass browser private-network protections.
- Do not expose the ESP32 control endpoint directly to the public internet. For remote access, use a properly authenticated secure relay.
- Speech recognition may use the phone's configured speech service and may need internet.
- This starter does not send microphone audio to Gemini or another AI model; it recognizes a small set of LED commands locally through Android speech recognition.
