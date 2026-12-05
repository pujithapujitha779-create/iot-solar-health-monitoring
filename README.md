# IoT-Based Solar Power Monitoring System (Solar Health)

An ESP32 + Android system that monitors a solar panel in real time, detects faults, sends SMS alerts, and predicts energy use.

- **Hardware side:** an ESP32 reads solar panel voltage, current and power, dust level, and two light (LDR) sensors, and serves the data over Wi-Fi.
- **Mobile side:** the Android app (Java + XML) reads the ESP32 data every 1.5 seconds and shows it on a live dashboard.

## Features

- **Live dashboard:** voltage, current, power, dust level, light levels, wiper position and system status
- **Fault detection:** flags low or high panel voltage, near-zero current, heavy dust, uneven light (partial shading) and lost communication
- **SMS alerts:** sends a text to saved contacts when a fault is found, with a 15-minute gap between alerts
- **Remote control:** auto and manual mode, relay on/off, wiper cleaning, wiper angle and dust threshold
- **AI Energy tab:** predicts next-hour solar output and household use, using a weighted moving average and linear regression trend. It runs on the phone, with no internet or cloud.
- **History:** stores readings every 30 seconds
- **Dark and light themes**

## How it works

```
Solar panel + sensors --> ESP32 (Wi-Fi hotspot, REST API) --> Android app
 (voltage, current,            http://192.168.4.1             (dashboard, faults,
  dust, LDR, servo)                                            SMS alerts, AI)
```

The phone connects to the ESP32's Wi-Fi network and calls these endpoints:

| Endpoint | What it does |
|---|---|
| `/api/data` | Returns sensor readings as JSON |
| `/api/mode?value=auto` or `manual` | Sets the control mode |
| `/api/relay?state=1` or `0` | Turns the relay on or off |
| `/api/wipe` | Runs the cleaning wiper |
| `/api/threshold?value=55` | Sets the dust threshold |
| `/api/servo?angle=90` | Moves the wiper servo (0-180) |

Details and the expected JSON are in [`docs/esp32-api-requirements.txt`](docs/esp32-api-requirements.txt) and [`docs/esp32-servo-endpoint.txt`](docs/esp32-servo-endpoint.txt).

## Tech stack

- Android (Java, XML), minimum Android 8.0 (API 26)
- ESP32 / Arduino, with solar voltage and current sensors, dust sensor, LDRs and a servo
- Plain HTTP and JSON over local Wi-Fi

## Project structure

```
.
├── android-app/      # Android Studio project (Java + XML)
│   └── app/src/main/java/com/myapp/mobile/
│       ├── Esp32Repository.java   # polls the ESP32
│       ├── FaultDetector.java     # fault rules
│       ├── EnergyPredictor.java   # on-device prediction
│       ├── SmsAlertManager.java   # SMS alerts
│       └── AppConfig.java         # URL and fault thresholds
├── docs/             # ESP32 API notes
└── firmware/         # ESP32 code (add your .ino file here)
```

## Setup

1. Upload the firmware in `firmware/` to the ESP32 and power it on.
2. Connect your phone to the ESP32 Wi-Fi network.
3. Open `android-app/` in Android Studio, let Gradle sync, then run it on a phone.
4. In the app, open the Contacts tab and add phone numbers for SMS alerts. Allow the SMS permission when asked.

Change the ESP32 address and fault thresholds in `AppConfig.java`.

## Notes

- SMS alerts need a SIM card and the SEND_SMS permission.
- Fault thresholds are set for my panel. Adjust them for yours.

## Author

Pujitha G V, B.E. Artificial Intelligence and Data Science, East Point College of Engineering and Technology
