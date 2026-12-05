// ================================================================
// SOLAR HEALTH MONITORING SYSTEM
// ESP32 LOCAL ACCESS POINT + ANDROID APP API
// NO FIREBASE
// ================================================================

#include <WiFi.h>
#include <WebServer.h>
#include <ESP32Servo.h>

// ================================================================
// WIFI ACCESS POINT
// ================================================================

const char* AP_SSID = "SolarHealth";
const char* AP_PASSWORD = "12345678";

WebServer server(80);

// ================================================================
// PIN CONFIGURATION
// ================================================================

// Dust sensor
#define DUST_ANALOG_PIN   32
#define DUST_LED_PIN      25

// Current sensor ACS712
#define ACS712_PIN        34

// Solar panel voltage sensor
#define VOLTAGE_PIN       35

// LDR tracking sensors
#define LDR1_PIN          36
#define LDR2_PIN          39

// Servo
#define SERVO_PIN         26

// Pump / relay
#define RELAY_PIN         19


// ================================================================
// RELAY CONFIGURATION
// ================================================================

// Most relay boards are ACTIVE LOW.
// If your relay works opposite, change this to false.

const bool RELAY_ACTIVE_LOW = true;


// ================================================================
// SENSOR CALIBRATION
// ================================================================

// ESP32 ADC
const float ADC_MAX = 4095.0;
const float ADC_VOLTAGE = 3.3;


// ------------------------------------------------
// SOLAR VOLTAGE SENSOR
//
// Example for common 0-25V voltage divider sensor.
//
// Start with 5.0 and calibrate using multimeter.
// ------------------------------------------------

float VOLTAGE_MULTIPLIER = 5.0;


// ------------------------------------------------
// ACS712 CURRENT SENSOR
//
// Typical ACS712:
// 5A  = 0.185 V/A
// 20A = 0.100 V/A
// 30A = 0.066 V/A
//
// Change according to your module.
// ------------------------------------------------

float ACS_SENSITIVITY = 0.100;

// ACS zero voltage.
// It will be automatically calibrated during startup.

float ACS_ZERO_VOLTAGE = 1.65;


// ================================================================
// SYSTEM VARIABLES
// ================================================================

Servo panelServo;

bool autoMode = true;

bool relayOn = false;

bool cleaningActive = false;

int servoAngle = 90;

int dustThreshold = 55;


// ================================================================
// SENSOR VALUES
// ================================================================

float solarVoltage = 0.0;

float solarCurrent = 0.0;

float solarPower = 0.0;

float dustPercent = 0.0;

float ldr1Percent = 0.0;

float ldr2Percent = 0.0;


// ------------------------------------------------
// Optional household load.
//
// Android app can use this if provided.
//
// If you don't have a household load sensor,
// keep 0 and enter the load manually in the app.
// ------------------------------------------------

float houseLoadW = 0.0;


// ================================================================
// TIMING
// ================================================================

unsigned long lastSensorRead = 0;

const unsigned long SENSOR_INTERVAL = 500;


// Auto cleaning timing

unsigned long cleaningStartTime = 0;

int cleaningStage = 0;


// ================================================================
// HELPER
// ================================================================

float clampFloat(
  float value,
  float minimum,
  float maximum
) {

  if (value < minimum) {
    return minimum;
  }

  if (value > maximum) {
    return maximum;
  }

  return value;
}


// ================================================================
// RELAY CONTROL
// ================================================================

void setRelay(bool state) {

  relayOn = state;

  if (RELAY_ACTIVE_LOW) {

    digitalWrite(
      RELAY_PIN,
      state ? LOW : HIGH
    );

  } else {

    digitalWrite(
      RELAY_PIN,
      state ? HIGH : LOW
    );
  }
}


// ================================================================
// SERVO CONTROL
// ================================================================

void setServoAngle(int angle) {

  angle = constrain(
    angle,
    0,
    180
  );

  servoAngle = angle;

  panelServo.write(
    servoAngle
  );
}


// ================================================================
// ADC AVERAGING
// ================================================================

int readAverageADC(
  int pin,
  int samples = 20
) {

  long total = 0;

  for (
    int i = 0;
    i < samples;
    i++
  ) {

    total += analogRead(pin);

    delayMicroseconds(300);
  }

  return total / samples;
}


// ================================================================
// VOLTAGE SENSOR
// ================================================================

float readSolarVoltage() {

  int raw =
    readAverageADC(
      VOLTAGE_PIN,
      30
    );

  float adcVoltage =
    (
      raw /
      ADC_MAX
    ) *
    ADC_VOLTAGE;

  float actualVoltage =
    adcVoltage *
    VOLTAGE_MULTIPLIER;


  // Remove very small ADC noise.

  if (actualVoltage < 0.10) {

    actualVoltage = 0.0;
  }


  return actualVoltage;
}


// ================================================================
// ACS712 CURRENT
// ================================================================

float readSolarCurrent() {

  const int samples = 100;

  float totalVoltage = 0.0;


  for (
    int i = 0;
    i < samples;
    i++
  ) {

    int raw =
      analogRead(
        ACS712_PIN
      );


    float voltage =
      (
        raw /
        ADC_MAX
      ) *
      ADC_VOLTAGE;


    totalVoltage += voltage;

    delayMicroseconds(300);
  }


  float averageVoltage =
    totalVoltage /
    samples;


  float current =
    (
      averageVoltage -
      ACS_ZERO_VOLTAGE
    ) /
    ACS_SENSITIVITY;


  // Small current noise suppression.

  if (
    current > -0.08 &&
    current < 0.08
  ) {

    current = 0.0;
  }


  // For solar generation display,
  // prevent negative current from appearing.

  if (current < 0) {

    current = 0.0;
  }


  return current;
}


// ================================================================
// LDR
// ================================================================

float readLdrPercent(int pin) {

  int raw =
    readAverageADC(
      pin,
      15
    );


  float percentage =
    (
      raw /
      ADC_MAX
    ) *
    100.0;


  return clampFloat(
    percentage,
    0.0,
    100.0
  );
}


// ================================================================
// DUST SENSOR
//
// Suitable basic routine for optical dust sensor.
//
// If your dust hardware is different,
// only this function needs calibration.
// ================================================================

float readDustPercent() {

  // Turn IR LED ON.
  // Many Sharp-style sensors use active LOW LED.

  digitalWrite(
    DUST_LED_PIN,
    LOW
  );


  delayMicroseconds(
    280
  );


  int raw =
    analogRead(
      DUST_ANALOG_PIN
    );


  delayMicroseconds(
    40
  );


  digitalWrite(
    DUST_LED_PIN,
    HIGH
  );


  delayMicroseconds(
    9680
  );


  // Convert ADC directly to 0-100% contamination scale
  // for the college prototype.

  float percentage =
    (
      raw /
      ADC_MAX
    ) *
    100.0;


  return clampFloat(
    percentage,
    0.0,
    100.0
  );
}


// ================================================================
// ACS712 ZERO CALIBRATION
// ================================================================

void calibrateCurrentSensor() {

  Serial.println(
    "Calibrating ACS712..."
  );


  Serial.println(
    "Keep solar/current load stable during calibration."
  );


  delay(
    1000
  );


  const int samples = 500;

  float total = 0.0;


  for (
    int i = 0;
    i < samples;
    i++
  ) {

    int raw =
      analogRead(
        ACS712_PIN
      );


    float voltage =
      (
        raw /
        ADC_MAX
      ) *
      ADC_VOLTAGE;


    total += voltage;

    delay(
      2
    );
  }


  ACS_ZERO_VOLTAGE =
    total /
    samples;


  Serial.print(
    "ACS712 Zero Voltage: "
  );

  Serial.println(
    ACS_ZERO_VOLTAGE,
    3
  );
}


// ================================================================
// READ ALL SENSORS
// ================================================================

void readSensors() {

  solarVoltage =
    readSolarVoltage();


  solarCurrent =
    readSolarCurrent();


  solarPower =
    solarVoltage *
    solarCurrent;


  dustPercent =
    readDustPercent();


  ldr1Percent =
    readLdrPercent(
      LDR1_PIN
    );


  ldr2Percent =
    readLdrPercent(
      LDR2_PIN
    );
}


// ================================================================
// AUTOMATIC SOLAR TRACKING
// ================================================================

void automaticTracking() {

  if (!autoMode) {

    return;
  }


  if (cleaningActive) {

    return;
  }


  float difference =
    ldr1Percent -
    ldr2Percent;


  // Dead zone prevents servo vibration.

  const float tolerance = 5.0;


  if (difference > tolerance) {

    servoAngle -= 1;

  }
  else if (
    difference <
    -tolerance
  ) {

    servoAngle += 1;
  }


  servoAngle =
    constrain(
      servoAngle,
      10,
      170
    );


  panelServo.write(
    servoAngle
  );
}


// ================================================================
// START CLEANING
// ================================================================

void startCleaning() {

  if (cleaningActive) {

    return;
  }


  Serial.println(
    "Cleaning cycle started"
  );


  cleaningActive = true;

  cleaningStage = 0;

  cleaningStartTime =
    millis();


  setRelay(
    true
  );
}


// ================================================================
// NON-BLOCKING CLEANING CYCLE
// ================================================================

void updateCleaningCycle() {

  if (!cleaningActive) {

    return;
  }


  unsigned long elapsed =
    millis() -
    cleaningStartTime;


  // ------------------------------------------------
  // Stage 0
  // Pump ON and move servo to left.
  // ------------------------------------------------

  if (
    cleaningStage == 0
  ) {

    setServoAngle(
      20
    );

    cleaningStage = 1;

    cleaningStartTime =
      millis();

    return;
  }


  // ------------------------------------------------
  // Stage 1
  // Wait then move right.
  // ------------------------------------------------

  if (
    cleaningStage == 1 &&
    elapsed >= 1800
  ) {

    setServoAngle(
      160
    );

    cleaningStage = 2;

    cleaningStartTime =
      millis();

    return;
  }


  // ------------------------------------------------
  // Stage 2
  // Return to center.
  // ------------------------------------------------

  if (
    cleaningStage == 2 &&
    elapsed >= 1800
  ) {

    setServoAngle(
      90
    );

    cleaningStage = 3;

    cleaningStartTime =
      millis();

    return;
  }


  // ------------------------------------------------
  // Stage 3
  // Stop pump.
  // ------------------------------------------------

  if (
    cleaningStage == 3 &&
    elapsed >= 1000
  ) {

    setRelay(
      false
    );


    cleaningActive =
      false;


    cleaningStage =
      0;


    Serial.println(
      "Cleaning cycle completed"
    );
  }
}


// ================================================================
// AUTO CLEANING
// ================================================================

void automaticCleaning() {

  if (!autoMode) {

    return;
  }


  if (cleaningActive) {

    return;
  }


  if (
    dustPercent >=
    dustThreshold
  ) {

    startCleaning();
  }
}


// ================================================================
// CORS HEADERS
// ================================================================

void addCors() {

  server.sendHeader(
    "Access-Control-Allow-Origin",
    "*"
  );


  server.sendHeader(
    "Access-Control-Allow-Methods",
    "GET,POST,OPTIONS"
  );


  server.sendHeader(
    "Access-Control-Allow-Headers",
    "Content-Type"
  );
}


// ================================================================
// API DATA
// ================================================================

void handleData() {

  addCors();


  String json = "{";


  json +=
    "\"voltage\":" +
    String(
      solarVoltage,
      2
    ) +
    ",";


  json +=
    "\"current\":" +
    String(
      solarCurrent,
      3
    ) +
    ",";


  json +=
    "\"power\":" +
    String(
      solarPower,
      2
    ) +
    ",";


  json +=
    "\"dust\":" +
    String(
      dustPercent,
      1
    ) +
    ",";


  json +=
    "\"ldr1\":" +
    String(
      ldr1Percent,
      1
    ) +
    ",";


  json +=
    "\"ldr2\":" +
    String(
      ldr2Percent,
      1
    ) +
    ",";


  json +=
    "\"houseLoadW\":" +
    String(
      houseLoadW,
      1
    ) +
    ",";


  json +=
    "\"servo\":" +
    String(
      servoAngle
    ) +
    ",";


  json +=
    "\"threshold\":" +
    String(
      dustThreshold
    ) +
    ",";


  json +=
    "\"relayOn\":" +
    String(
      relayOn ?
      "true" :
      "false"
    ) +
    ",";


  json +=
    "\"cleaning\":" +
    String(
      cleaningActive ?
      "true" :
      "false"
    ) +
    ",";


  json +=
    "\"mode\":\"" +
    String(
      autoMode ?
      "auto" :
      "manual"
    ) +
    "\"";


  json += "}";


  server.send(
    200,
    "application/json",
    json
  );
}


// ================================================================
// MODE API
// ================================================================

void handleMode() {

  addCors();


  if (
    !server.hasArg(
      "value"
    )
  ) {

    server.send(
      400,
      "application/json",
      "{\"success\":false,\"message\":\"Missing value\"}"
    );

    return;
  }


  String value =
    server.arg(
      "value"
    );


  value.toLowerCase();


  if (
    value ==
    "auto"
  ) {

    autoMode = true;


    server.send(
      200,
      "application/json",
      "{\"success\":true,\"mode\":\"auto\"}"
    );


    return;
  }


  if (
    value ==
    "manual"
  ) {

    autoMode = false;


    server.send(
      200,
      "application/json",
      "{\"success\":true,\"mode\":\"manual\"}"
    );


    return;
  }


  server.send(
    400,
    "application/json",
    "{\"success\":false,\"message\":\"Use auto or manual\"}"
  );
}


// ================================================================
// RELAY / PUMP API
// ================================================================

void handleRelay() {

  addCors();


  if (
    !server.hasArg(
      "state"
    )
  ) {

    server.send(
      400,
      "application/json",
      "{\"success\":false,\"message\":\"Missing state\"}"
    );

    return;
  }


  // Manual actuator commands disable auto mode
  // to prevent automatic logic fighting the user.

  autoMode =
    false;


  int state =
    server.arg(
      "state"
    ).toInt();


  setRelay(
    state == 1
  );


  server.send(
    200,
    "application/json",
    relayOn
      ?
      "{\"success\":true,\"relayOn\":true}"
      :
      "{\"success\":true,\"relayOn\":false}"
  );
}


// ================================================================
// SERVO API
// ================================================================

void handleServo() {

  addCors();


  if (
    !server.hasArg(
      "angle"
    )
  ) {

    server.send(
      400,
      "application/json",
      "{\"success\":false,\"message\":\"Missing angle\"}"
    );

    return;
  }


  autoMode =
    false;


  int angle =
    server.arg(
      "angle"
    ).toInt();


  angle =
    constrain(
      angle,
      0,
      180
    );


  setServoAngle(
    angle
  );


  String response =
    "{\"success\":true,\"angle\":" +
    String(
      angle
    ) +
    "}";


  server.send(
    200,
    "application/json",
    response
  );
}


// ================================================================
// DUST THRESHOLD API
// ================================================================

void handleThreshold() {

  addCors();


  if (
    !server.hasArg(
      "value"
    )
  ) {

    server.send(
      400,
      "application/json",
      "{\"success\":false,\"message\":\"Missing value\"}"
    );

    return;
  }


  int value =
    server.arg(
      "value"
    ).toInt();


  dustThreshold =
    constrain(
      value,
      1,
      100
    );


  String response =
    "{\"success\":true,\"threshold\":" +
    String(
      dustThreshold
    ) +
    "}";


  server.send(
    200,
    "application/json",
    response
  );
}


// ================================================================
// MANUAL CLEANING API
// ================================================================

void handleWipe() {

  addCors();


  startCleaning();


  server.send(
    200,
    "application/json",
    "{\"success\":true,\"message\":\"Cleaning started\"}"
  );
}


// ================================================================
// ROOT PAGE
// ================================================================

void handleRoot() {

  String html = R"rawliteral(
<!DOCTYPE html>

<html>

<head>

<meta
name="viewport"
content="width=device-width,initial-scale=1">

<title>
Solar Health ESP32
</title>

<style>

body{
font-family:Arial;
background:#071018;
color:white;
padding:25px;
}

.card{
background:#101c25;
border:1px solid #29404d;
border-radius:18px;
padding:20px;
max-width:500px;
margin:auto;
}

h1{
color:#58f2ae;
}

.status{
color:#58c8ff;
}

code{
color:#ffb657;
}

</style>

</head>


<body>


<div class="card">

<h1>
Solar Health
</h1>

<p class="status">
ESP32 Controller Online
</p>

<p>
Android API:
</p>

<code>
http://192.168.4.1/api/data
</code>

<br><br>

<p>
Wi-Fi:
</p>

<strong>
SolarHealth
</strong>

<p>
Local monitoring active.
</p>

</div>


</body>

</html>
)rawliteral";


  server.send(
    200,
    "text/html",
    html
  );
}


// ================================================================
// OPTIONS
// ================================================================

void handleOptions() {

  addCors();


  server.send(
    204,
    "text/plain",
    ""
  );
}


// ================================================================
// NOT FOUND
// ================================================================

void handleNotFound() {

  addCors();


  server.send(
    404,
    "application/json",
    "{\"success\":false,\"message\":\"Endpoint not found\"}"
  );
}


// ================================================================
// SETUP
// ================================================================

void setup() {

  Serial.begin(
    115200
  );


  delay(
    500
  );


  Serial.println();
  Serial.println(
    "================================"
  );

  Serial.println(
    "SOLAR HEALTH ESP32"
  );

  Serial.println(
    "================================"
  );


  // ------------------------------------------------
  // PINS
  // ------------------------------------------------

  pinMode(
    DUST_LED_PIN,
    OUTPUT
  );


  digitalWrite(
    DUST_LED_PIN,
    HIGH
  );


  pinMode(
    RELAY_PIN,
    OUTPUT
  );


  setRelay(
    false
  );


  pinMode(
    DUST_ANALOG_PIN,
    INPUT
  );


  pinMode(
    ACS712_PIN,
    INPUT
  );


  pinMode(
    VOLTAGE_PIN,
    INPUT
  );


  pinMode(
    LDR1_PIN,
    INPUT
  );


  pinMode(
    LDR2_PIN,
    INPUT
  );


  // ------------------------------------------------
  // ADC
  // ------------------------------------------------

  analogReadResolution(
    12
  );


  analogSetPinAttenuation(
    DUST_ANALOG_PIN,
    ADC_11db
  );


  analogSetPinAttenuation(
    ACS712_PIN,
    ADC_11db
  );


  analogSetPinAttenuation(
    VOLTAGE_PIN,
    ADC_11db
  );


  analogSetPinAttenuation(
    LDR1_PIN,
    ADC_11db
  );


  analogSetPinAttenuation(
    LDR2_PIN,
    ADC_11db
  );


  // ------------------------------------------------
  // SERVO
  // ------------------------------------------------

  panelServo.setPeriodHertz(
    50
  );


  panelServo.attach(
    SERVO_PIN,
    500,
    2400
  );


  setServoAngle(
    90
  );


  // ------------------------------------------------
  // CURRENT SENSOR CALIBRATION
  // ------------------------------------------------

  calibrateCurrentSensor();


  // ------------------------------------------------
  // WIFI ACCESS POINT
  // ------------------------------------------------

  WiFi.mode(
    WIFI_AP
  );


  WiFi.softAP(
    AP_SSID,
    AP_PASSWORD
  );


  delay(
    500
  );


  Serial.println();
  Serial.print(
    "Wi-Fi: "
  );

  Serial.println(
    AP_SSID
  );


  Serial.print(
    "Password: "
  );

  Serial.println(
    AP_PASSWORD
  );


  Serial.print(
    "ESP32 IP: "
  );

  Serial.println(
    WiFi.softAPIP()
  );


  // ------------------------------------------------
  // ROUTES
  // ------------------------------------------------

  server.on(
    "/",
    HTTP_GET,
    handleRoot
  );


  server.on(
    "/api/data",
    HTTP_GET,
    handleData
  );


  server.on(
    "/api/mode",
    HTTP_GET,
    handleMode
  );


  server.on(
    "/api/relay",
    HTTP_GET,
    handleRelay
  );


  server.on(
    "/api/servo",
    HTTP_GET,
    handleServo
  );


  server.on(
    "/api/threshold",
    HTTP_GET,
    handleThreshold
  );


  server.on(
    "/api/wipe",
    HTTP_GET,
    handleWipe
  );


  server.on(
    "/api/data",
    HTTP_OPTIONS,
    handleOptions
  );


  server.onNotFound(
    handleNotFound
  );


  server.begin();


  Serial.println();
  Serial.println(
    "HTTP server started"
  );


  Serial.println(
    "API: http://192.168.4.1/api/data"
  );


  Serial.println(
    "================================"
  );
}


// ================================================================
// LOOP
// ================================================================

void loop() {

  server.handleClient();


  // ------------------------------------------------
  // SENSOR READING
  // ------------------------------------------------

  if (
    millis() -
    lastSensorRead >=
    SENSOR_INTERVAL
  ) {

    lastSensorRead =
      millis();


    readSensors();


    automaticTracking();


    automaticCleaning();
  }


  // ------------------------------------------------
  // CLEANING STATE MACHINE
  // ------------------------------------------------

  updateCleaningCycle();


  delay(
    2
  );
}