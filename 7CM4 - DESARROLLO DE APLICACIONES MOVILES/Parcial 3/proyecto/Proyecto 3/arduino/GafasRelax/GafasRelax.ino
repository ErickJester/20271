#include <SoftwareSerial.h>

const int PIN_IZQUIERDO = 5;
const int PIN_DERECHO = 6;
const int PIN_BT_RX = 10;
const int PIN_BT_TX = 11;
const unsigned long ESPERA_MS = 5000;

SoftwareSerial bluetooth(PIN_BT_RX, PIN_BT_TX);
char linea[32];
byte largo = 0;
int brillo = 0;
float frecuencia = 0;
bool alterna = false;
unsigned long ultimoMensaje = 0;

void encender(bool izquierdo, bool derecho) {
  analogWrite(PIN_IZQUIERDO, izquierdo ? brillo : 0);
  analogWrite(PIN_DERECHO, derecho ? brillo : 0);
}

void interpretar(char *orden) {
  if (orden[0] == 'S') {
    frecuencia = 0;
    encender(false, false);
    Serial.println(F("S"));
    return;
  }
  if (orden[0] != 'L') {
    return;
  }
  strtok(orden, ",");
  char *campoBrillo = strtok(NULL, ",");
  char *campoHz = strtok(NULL, ",");
  char *campoModo = strtok(NULL, ",");
  if (campoBrillo == NULL || campoHz == NULL || campoModo == NULL) {
    return;
  }
  int porcentaje = atoi(campoBrillo);
  float hz = atof(campoHz);
  brillo = constrain(porcentaje, 0, 100) * 255 / 100;
  frecuencia = constrain(hz, 0.0f, 40.0f);
  alterna = atoi(campoModo) == 1;
  ultimoMensaje = millis();
  Serial.print(F("L "));
  Serial.print(porcentaje);
  Serial.print(F("% "));
  Serial.print(frecuencia, 1);
  Serial.println(F(" Hz"));
}

void setup() {
  pinMode(PIN_IZQUIERDO, OUTPUT);
  pinMode(PIN_DERECHO, OUTPUT);
  Serial.begin(9600);
  bluetooth.begin(9600);
  Serial.println(F("GafasRelax listo"));
}

void loop() {
  while (bluetooth.available()) {
    char c = bluetooth.read();
    if (c == '\n') {
      linea[largo] = '\0';
      interpretar(linea);
      largo = 0;
    } else if (c != '\r' && largo < sizeof(linea) - 1) {
      linea[largo++] = c;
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
