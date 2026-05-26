# Project Context: MyTV (Bluetooth HID Air Mouse + UDP Data)

## Current State
- **TV Module (`tv`)**:
    - Architecture: MVVM with Hilt, Navigation Compose.
    - Persistence: Room Database for website entries.
    - Mouse System: **Native Bluetooth HID only** — Fire TV draws the system cursor.
        - No custom cursor overlay or MotionEvent injection.
    - Data Receiver: `UdpCommandService` listens on UDP Port 9999 for `ADD_LINK` commands only.
    - UI: Responsive `HomeScreen` with website grid and "Add Web Link" dialog.
    - Browser: `BrowserScreen` with Secure WebView (Ad-blocking enabled).

- **Mobile Module (`mobile`)**:
    - Architecture: **Pure Bluetooth HID Mouse** with sensor fusion.
    - Sensor Fusion: `SensorFusionProcessor` — complementary filter fusing gyroscope + accelerometer.
        - Dead-zone filter (0.015 rad/s) eliminates hand tremor.
        - 3-tier adaptive sensitivity: precision / normal / flick modes.
        - EMA smoothing (α=0.4) for buttery-smooth cursor movement.
    - BT HID: `BluetoothMouseController` — emulates LG Magic Remote style air mouse.
        - 4-byte HID reports: [buttons, dx, dy, wheel].
        - Connection state feedback via `StateFlow<ConnectionState>`.
        - Scroll wheel support.
    - UI Features:
        - D-Pad for precise cursor navigation.
        - Edge scroll strip on the right side for scroll wheel.
        - BT connection status chip (green/yellow/red).
        - Expandable "Add Link" section with TV IP config.
    - Data: Sends `ADD_LINK` commands via UDP for website management.
    - Permissions: Handles Android 12+ Bluetooth permissions.
    - Persistence: Saves TV IP in `SharedPreferences`.

## Key Domains Blocked
- Ad Networks: `adsterra.com`, `popads.net`, `propellerads.com`, `admaven.com`, `clksite.com`.
- Trackers: `histats.com`, `google-analytics.com`, `doubleclick.net`, `onclickads.net`.
- Infrastructure: `rabbitstream.net`, `megacloud.tv`, `rapidcloud.cc`.

## Verification Instructions
1. Run `tv` module on Fire TV.
2. Run `mobile` module on phone.
3. **Bluetooth Setup:** Pair phone as a mouse in Fire TV Settings > Controllers & Bluetooth Devices ("MyTV Magic Remote").
4. **Air Mouse Mode:** Tap "Start Air Mouse" on phone. Tilt/rotate phone like a laser pointer.
5. **D-Pad:** Use arrows for precise cursor navigation.
6. **Scroll:** Swipe up/down on the right-edge scroll strip.
7. **Click:** Tap "OK" center button on D-Pad.
8. **Remote Add:** Enter website title/URL on mobile and tap "Add to TV" (requires TV IP).

## Architecture References
- **SmartMouse (VirtCode/SmartMouse)**: Sensor fusion algorithm, BT HID descriptor, complementary filter design.
- **AirMouseClient (kubatek94/AirMouseClient)**: Wrist rotation mapping, adaptive sensitivity concept.

## Future Considerations
- Automatic TV discovery via mDNS (eliminates manual IP entry).
- Enhanced ad-blocking (Easylist integration).
- Bluetooth HID Keyboard support (typing from phone to TV).
- Sensitivity settings UI (user-adjustable multipliers).
- Calibration workflow (place phone flat, auto-detect zero bias).
