#include <BluetoothSerial.h>

const int PIN_IZQUIERDO = 25;
const int PIN_DERECHO = 26;
const unsigned long ESPERA_MS = 5000;

BluetoothSerial bluetooth;
String linea;
int brillo = 0;
float frecuencia = 0;
bool alterna = false;
unsigned long ultimoMensaje = 0;
unsigned long ultimoAviso = 0;
bool bluetoothListo = false;

void encender(bool izquierdo, bool derecho) {
  ledcWrite(PIN_IZQUIERDO, izquierdo ? brillo : 0);
  ledcWrite(PIN_DERECHO, derecho ? brillo : 0);
}

void interpretar(const String &orden) {
  if (orden.startsWith("S")) {
    frecuencia = 0;
    encender(false, false);
    return;
  }
  int porcentaje = 0;
  float hz = 0;
  int modo = 0;
  if (sscanf(orden.c_str(), "L,%d,%f,%d", &porcentaje, &hz, &modo) == 3) {
    brillo = constrain(porcentaje, 0, 100) * 255 / 100;
    frecuencia = constrain(hz, 0.0f, 40.0f);
    alterna = modo == 1;
    ultimoMensaje = millis();
  }
}

void setup() {
  ledcAttach(PIN_IZQUIERDO, 5000, 8);
  ledcAttach(PIN_DERECHO, 5000, 8);
  Serial.begin(115200);
  bluetoothListo = static_cast<bool>(bluetooth.begin("GafasRelax"));
}

void loop() {
  if (millis() - ultimoAviso >= 3000) {
    ultimoAviso = millis();
    Serial.println(bluetoothListo ? "GafasRelax activo, Bluetooth encendido" : "Error: el Bluetooth no inicio");
  }

  while (bluetooth.available()) {
    char c = bluetooth.read();
    if (c == '\n') {
      interpretar(linea);
      linea = "";
    } else if (linea.length() < 32) {
      linea += c;
    }
  }

  if (frecuencia <= 0 || millis() - ultimoMensaje > ESPERA_MS) {
    encender(false, false);
    return;
  }

  unsigned long periodo = 1000000.0f / frecuencia;
  bool primeraMitad = micros() % periodo < periodo / 2;
  if (alterna) {
    encender(primeraMitad, !primeraMitad);
  } else {
    encender(primeraMitad, primeraMitad);
  }
}
