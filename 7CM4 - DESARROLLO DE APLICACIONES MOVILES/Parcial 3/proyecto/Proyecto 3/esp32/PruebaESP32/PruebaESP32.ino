#include <BluetoothSerial.h>

const int PIN_IZQUIERDO = 25;
const int PIN_DERECHO = 26;
const int PIN_PLACA = 2;

BluetoothSerial bluetooth;
unsigned long ultimoCambio = 0;
int paso = 0;

void setup() {
  Serial.begin(115200);
  pinMode(PIN_IZQUIERDO, OUTPUT);
  pinMode(PIN_DERECHO, OUTPUT);
  pinMode(PIN_PLACA, OUTPUT);
  bluetooth.begin("GafasRelax");
  delay(1000);
  Serial.println("ESP32 listo. Bluetooth: GafasRelax");
}

void loop() {
  if (millis() - ultimoCambio >= 1000) {
    ultimoCambio = millis();
    paso = (paso + 1) % 2;
    digitalWrite(PIN_IZQUIERDO, paso == 0);
    digitalWrite(PIN_DERECHO, paso == 1);
    digitalWrite(PIN_PLACA, paso == 0);
    Serial.println(paso == 0 ? "LED izquierdo (GPIO25)" : "LED derecho (GPIO26)");
    bluetooth.println(paso == 0 ? "izquierdo" : "derecho");
  }

  while (bluetooth.available()) {
    char c = bluetooth.read();
    Serial.print("Recibido por Bluetooth: ");
    Serial.println(c);
  }
}
