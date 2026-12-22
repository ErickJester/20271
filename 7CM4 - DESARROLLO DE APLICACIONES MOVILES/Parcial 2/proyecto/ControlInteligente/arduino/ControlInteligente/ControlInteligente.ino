#include <Wire.h>
#include <SoftwareSerial.h>
#include <Adafruit_MLX90614.h>
#include <Adafruit_GFX.h>
#include <Adafruit_SSD1306.h>

const int PIN_TACOMETRO = 2;
const int PIN_BT_RX = 10;
const int PIN_BT_TX = 11;
const int PIN_HALL = A2;
const int PIN_VOLTAJE = A3;

const float VCC = 5.0;
const float FACTOR_DIVISOR = 3.2;
const float VOLTS_POR_MT = 0.014;
const unsigned long PERIODO = 1000;
const unsigned long REBOTE_US = 300;

SoftwareSerial bluetooth(PIN_BT_RX, PIN_BT_TX);
Adafruit_MLX90614 mlx;
Adafruit_SSD1306 oled(128, 64, &Wire, -1);

volatile unsigned long pulsos = 0;
volatile unsigned long ultimoPulso = 0;
unsigned long ultimaLectura = 0;
int palas = 2;
float reposoHall = 2.5;
bool hayTemperatura = false;
bool hayPantalla = false;

void contarPulso() {
  unsigned long ahora = micros();
  if (ahora - ultimoPulso > REBOTE_US) {
    pulsos++;
    ultimoPulso = ahora;
  }
}

float leerVolts(int pin) {
  analogRead(pin);
  delay(2);
  long suma = 0;
  for (int i = 0; i < 20; i++) {
    suma += analogRead(pin);
    delay(2);
  }
  return (suma / 20.0) * VCC / 1023.0;
}

void setup() {
  Serial.begin(9600);
  bluetooth.begin(9600);
  pinMode(PIN_TACOMETRO, INPUT);
  attachInterrupt(digitalPinToInterrupt(PIN_TACOMETRO), contarPulso, FALLING);
  hayTemperatura = mlx.begin();
  hayPantalla = oled.begin(SSD1306_SWITCHCAPVCC, 0x3C);
  reposoHall = leerVolts(PIN_HALL);
  ultimaLectura = millis();
}

void loop() {
  while (bluetooth.available()) {
    char c = bluetooth.read();
    if (c == '2' || c == '3') {
      palas = c - '0';
    }
  }

  unsigned long ahora = millis();
  if (ahora - ultimaLectura < PERIODO) {
    return;
  }

  noInterrupts();
  unsigned long cuenta = pulsos;
  pulsos = 0;
  interrupts();
  float rpm = cuenta * 60000.0 / (palas * (ahora - ultimaLectura));
  ultimaLectura = ahora;

  float voltaje = leerVolts(PIN_VOLTAJE) * FACTOR_DIVISOR;
  float campo = abs(leerVolts(PIN_HALL) - reposoHall) / VOLTS_POR_MT;
  float temperatura = hayTemperatura ? mlx.readObjectTempC() : NAN;

  enviar(bluetooth, rpm, voltaje, temperatura, campo);
  enviar(Serial, rpm, voltaje, temperatura, campo);
  mostrar(rpm, voltaje, temperatura, campo);
}

void enviar(Print &salida, float rpm, float voltaje, float temperatura, float campo) {
  salida.print(rpm, 0);
  salida.print(',');
  salida.print(voltaje, 2);
  salida.print(',');
  if (isnan(temperatura)) {
    salida.print(F("NaN"));
  } else {
    salida.print(temperatura, 2);
  }
  salida.print(',');
  salida.println(campo, 2);
}

void mostrar(float rpm, float voltaje, float temperatura, float campo) {
  if (!hayPantalla) {
    return;
  }
  oled.clearDisplay();
  oled.setTextSize(1);
  oled.setTextColor(SSD1306_WHITE);
  oled.setCursor(0, 0);
  oled.print(F("RPM:  "));
  oled.println(rpm, 0);
  oled.setCursor(0, 16);
  oled.print(F("VOLT: "));
  oled.print(voltaje, 2);
  oled.println(F(" V"));
  oled.setCursor(0, 32);
  oled.print(F("TEMP: "));
  oled.print(temperatura, 1);
  oled.println(F(" C"));
  oled.setCursor(0, 48);
  oled.print(F("MAG:  "));
  oled.print(campo, 2);
  oled.println(F(" mT"));
  oled.display();
}
