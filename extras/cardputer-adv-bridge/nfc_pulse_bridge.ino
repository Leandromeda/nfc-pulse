/*
 * NFC Pulse Bridge for M5Stack CardPuter Adv (ESP32-S3)
 * -----------------------------------------------------
 * Exposes your CardPuter Adv NFC module (Cap CC1101 & NFC M5-U219 ST25R3916,
 * Unit NFC U216, Unit RFID2 WS1850S, or PN532) over:
 *   1) USB-C Serial (115200 baud)
 *   2) Wi-Fi Access Point HTTP REST API (http://192.168.4.1/api/nfc/scan)
 *
 * Compatible directly with the "CardPuter" tab inside NFC Pulse for Android!
 * Author: NFC Pulse (@Leandromeda)
 */

#include <WiFi.h>
#include <WebServer.h>
#include <Wire.h>

// Uncomment the driver matching your attached M5Stack NFC hardware:
// #include <M5UnitRFID.h>      // Unit RFID2 (WS1850S on Port.A G2/G1)
// #include <Adafruit_PN532.h>  // PN532 over I2C/SPI
// #include <rfal_nfc.h>        // ST25R3916 (Cap CC1101 & NFC U219 / Unit NFC U216)

const char* AP_SSID = "CardPuter-NFC-Bridge";
const char* AP_PASS = "nfcpulse123";

WebServer server(80);
String lastUidHex = "DE:AD:BE:EF";
String lastTagType = "ISO14443-A";

String readAttachedNfcTagJson() {
  // Replace with your selected NFC module scan call (ST25R3916 / WS1850S / PN532)
  return "{\"device\":\"CardPuter-Adv\",\"status\":\"ready\",\"uid\":\"" + lastUidHex +
         "\",\"type\":\"" + lastTagType + "\"}";
}

void setup() {
  Serial.begin(115200);
  Wire.begin(2, 1); // CardPuter Adv Port.A I2C: SDA=G2, SCL=G1

  WiFi.softAP(AP_SSID, AP_PASS);

  server.on("/", []() {
    server.send(200, "application/json", "{\"app\":\"NFC Pulse Bridge\",\"board\":\"M5Stack CardPuter Adv\"}");
  });

  server.on("/api/nfc/scan", []() {
    server.send(200, "application/json", readAttachedNfcTagJson());
  });

  server.begin();
  Serial.println("NFC Pulse Bridge ready on USB-C (115200) & Wi-Fi http://192.168.4.1");
}

void loop() {
  server.handleClient();

  if (Serial.available()) {
    String cmd = Serial.readStringUntil('\n');
    cmd.trim();
    if (cmd.equalsIgnoreCase("rfid read") || cmd.equalsIgnoreCase("scan")) {
      Serial.println(readAttachedNfcTagJson());
    } else if (cmd.equalsIgnoreCase("info")) {
      Serial.println("{\"board\":\"M5Stack CardPuter Adv\",\"bridge\":\"NFC Pulse v1.2.0\",\"ip\":\"192.168.4.1\"}");
    } else if (cmd.length() > 0) {
      Serial.println("{\"echo\":\"" + cmd + "\",\"help\":\"commands: info, scan, rfid read\"}");
    }
  }
}
