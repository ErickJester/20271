#include <WiFi.h>
#include <Wire.h>
#include <Preferences.h>
#include <Adafruit_GFX.h>
#include <Adafruit_SSD1306.h>
#include <Adafruit_MLX90614.h>
#include <WebSocketsServer.h>

const char* ssid = "ESP32 Tacometro WiFi";
const char* password = "123456789_wifi";
WebSocketsServer webSocket(81);
Adafruit_SSD1306 display(128, 64, &Wire, -1, 100000UL, 100000UL);
Adafruit_MLX90614 mlx = Adafruit_MLX90614();
bool mlxOk = false;

const int SENSOR_PIN = 16;
float numAspas = 3;
float rpmMax = 7000;
volatile unsigned long debounceUs = 1428;
volatile unsigned long conteoPulsos = 0;
volatile unsigned long ultimoPulso = 0;

const int POT_PIN = 34;
float potMvFiltrado = 0;
float factorVolt = 1.0;
Preferences prefs;

const int HALL_PIN = 35;
const float HALL_VS = 3.3;
const float HALL_MV_POR_GAUSS = 1.4 * HALL_VS / 5.0;
float hallCeroMv = 1650;

unsigned long tPot = 0, tEnvio = 0;


void IRAM_ATTR calcularPulso() {
    unsigned long t = micros();
    if (t - ultimoPulso > debounceUs) {
        conteoPulsos++;
        ultimoPulso = t;
    }
}

void actualizarPot() {
    long sumaMv = 0;
    for (int i = 0; i < 16; i++) {
        sumaMv += analogReadMilliVolts(POT_PIN);
    }
    potMvFiltrado += 0.3 * (sumaMv / 16.0 - potMvFiltrado);
}

float leerVolts() {
    return potMvFiltrado / 1000.0 * factorVolt;
}

float leerHallMv(int muestras) {
    long suma = 0;
    for (int i = 0; i < muestras; i++) {
        suma += analogReadMilliVolts(HALL_PIN);
        delayMicroseconds(200);
    }
    return suma / (float)muestras;
}

float leerGauss() {
    return (leerHallMv(32) - hallCeroMv) / HALL_MV_POR_GAUSS;
}

void calcularDebounce() {
    unsigned long periodoUs = 60000000.0 / (rpmMax * numAspas);
    debounceUs = max(100UL, periodoUs / 2);
}

float leerNumero(const String& json, const char* clave, float actual) {
    String patron = String("\"") + clave + "\":";
    int i = json.indexOf(patron);
    if (i < 0) return actual;
    return json.substring(i + patron.length()).toFloat();
}

void eventoWebSocket(uint8_t num, WStype_t tipo, uint8_t* datos, size_t largo) {
    if (tipo != WStype_TEXT) return;
    String json;
    json.reserve(largo);
    for (size_t i = 0; i < largo; i++) json += (char)datos[i];
    if (json.indexOf("\"tipo\":\"config\"") < 0) return;

    float factor = leerNumero(json, "factorVolt", factorVolt);
    if (factor > 0) factorVolt = factor;
    float aspas = leerNumero(json, "aspas", numAspas);
    if (aspas >= 1) numAspas = (int)aspas;
    float maximo = leerNumero(json, "rpmMax", rpmMax);
    if (maximo > 0) rpmMax = maximo;
    calcularDebounce();

    prefs.begin("config", false);
    prefs.putFloat("factor", factorVolt);
    prefs.putFloat("aspas", numAspas);
    prefs.putFloat("rpmMax", rpmMax);
    prefs.end();
    Serial.printf("Config: factor %.3f, aspas %.0f, RPM max %.0f, antirrebote %lu us\n",
                  factorVolt, numAspas, rpmMax, debounceUs);

    char ack[80];
    snprintf(ack, sizeof(ack), "{\"tipo\":\"ack\",\"factorVolt\":%.3f,\"aspas\":%.0f}", factorVolt, numAspas);
    webSocket.sendTXT(num, ack);
}

void mostrarOled(int rpm, float volts, bool tempOk, float tempObj, float tempAmb, float mT) {
    display.clearDisplay();
    display.setTextSize(1);
    display.setCursor(0, 0);
    display.printf("WiFi clientes: %d", WiFi.softAPgetStationNum());
    display.setCursor(0, 14);
    display.printf("RPM:   %d", rpm);
    display.setCursor(0, 24);
    display.printf("Volts: %.2f V", volts);
    display.setCursor(0, 34);
    if (tempOk) display.printf("Temp:  %.1f C", tempObj);
    else        display.print("Temp:  sin sensor");
    display.setCursor(0, 44);
    if (tempOk) display.printf("T.amb: %.1f C", tempAmb);
    else        display.print("T.amb: --");
    display.setCursor(0, 54);
    display.printf("Magn:  %.1f mT", mT);
    display.display();
}

void setup() {
    Serial.begin(115200);

    prefs.begin("config", true);
    factorVolt = prefs.getFloat("factor", 1.0);
    numAspas = prefs.getFloat("aspas", 3);
    rpmMax = prefs.getFloat("rpmMax", 7000);
    prefs.end();
    calcularDebounce();

    analogReadResolution(12);
    analogSetPinAttenuation(POT_PIN, ADC_11db);
    analogSetPinAttenuation(HALL_PIN, ADC_11db);
    potMvFiltrado = analogReadMilliVolts(POT_PIN);

    WiFi.softAP(ssid, password);
    Serial.print("IP del servidor: ");
    Serial.println(WiFi.softAPIP());
    webSocket.begin();
    webSocket.onEvent(eventoWebSocket);

    Wire.begin(21, 22);
    Wire.setClock(100000);
    if (!display.begin(SSD1306_SWITCHCAPVCC, 0x3C)) {
        Serial.println("Error al iniciar la OLED");
        for (;;);
    }
    display.setTextColor(WHITE);

    mlxOk = mlx.begin();
    if (!mlxOk) Serial.println("No se encontró el MLX90614");

    hallCeroMv = leerHallMv(500);
    Serial.printf("Cero del SS49E: %.0f mV\n", hallCeroMv);

    pinMode(SENSOR_PIN, INPUT_PULLUP);
    attachInterrupt(digitalPinToInterrupt(SENSOR_PIN), calcularPulso, FALLING);

    conteoPulsos = 0;
    tEnvio = millis();
}

void loop() {
    webSocket.loop();
    unsigned long ahora = millis();

    if (ahora - tPot >= 50) {
        tPot = ahora;
        actualizarPot();
    }

    if (ahora - tEnvio >= 1000) {
        unsigned long dt = ahora - tEnvio;
        tEnvio = ahora;

        noInterrupts();
        unsigned long pulsos = conteoPulsos;
        conteoPulsos = 0;
        interrupts();

        int rpm = (int)(pulsos * 60000.0 / (numAspas * dt));
        float volts = leerVolts();
        float gauss = leerGauss();
        float mT = gauss / 10.0;

        float tempObj = NAN, tempAmb = NAN;
        if (mlxOk) {
            tempObj = mlx.readObjectTempC();
            tempAmb = mlx.readAmbientTempC();
        }
        bool tempOk = !isnan(tempObj) && !isnan(tempAmb);

        Serial.printf("RPM: %d | V: %.2f | T: %.1f C | B: %.2f mT\n", rpm, volts, tempObj, mT);
        mostrarOled(rpm, volts, tempOk, tempObj, tempAmb, mT);

        char mensaje[160];
        snprintf(mensaje, sizeof(mensaje),
                 "{\"tipo\":\"datos\",\"rpm\":%d,\"volts\":%.2f,\"temp\":%.1f,\"tempAmb\":%.1f,\"gauss\":%.1f,\"mT\":%.2f}",
                 rpm, volts,
                 tempOk ? tempObj : -999.0, tempOk ? tempAmb : -999.0,
                 gauss, mT);
        webSocket.broadcastTXT(mensaje);
    }
}
