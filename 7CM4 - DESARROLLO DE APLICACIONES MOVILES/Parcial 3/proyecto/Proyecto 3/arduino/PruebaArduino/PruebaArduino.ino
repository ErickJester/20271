#include <SoftwareSerial.h>

const int PIN_IZQUIERDO = 5;
const int PIN_DERECHO = 6;
const int PIN_PLACA = LED_BUILTIN;
const int PIN_BT_RX = 10;
const int PIN_BT_TX = 11;

SoftwareSerial bluetooth(PIN_BT_RX, PIN_BT_TX);
unsigned long ultimoCambio = 0;
int paso = 0;

void setup() {
  Serial.begin(9600);
  bluetooth.begin(9600);
  pinMode(PIN_IZQUIERDO, OUTPUT);
  pinMode(PIN_DERECHO, OUTPUT);
  pinMode(PIN_PLACA, OUTPUT);
  delay(1000);
  Serial.println(F("Arduino listo. Bluetooth en los pines 10 y 11"));
}

void loop() {
  if (millis() - ultimoCambio >= 1000) {
    ultimoCambio = millis();
    paso = (paso + 1) % 2;
    digitalWrite(PIN_IZQUIERDO, paso == 0);
    digitalWrite(PIN_DERECHO, paso == 1);
    digitalWrite(PIN_PLACA, paso == 0);
    if (paso == 0) {
      Serial.println(F("LED izquierdo (pin 5)"));
      bluetooth.println(F("izquierdo"));
    } else {
      Serial.println(F("LED derecho (pin 6)"));
      bluetooth.println(F("derecho"));
    }
  }

  while (bluetooth.available()) {
    char c = bluetooth.read();
    Serial.print(F("Recibido por Bluetooth: "));
    Serial.println(c);
  }
}
