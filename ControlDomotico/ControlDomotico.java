import java.net.HttpURLConnection;
import java.net.URL;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Scanner;

/**
 * ============================================================
 *  SISTEMA DE CONTROL DOMOTICO - IoT con Cisco Packet Tracer
 *  Lenguaje: Java
 *  Red WiFi : DarkHouse (WPA2-PSK)
 *  Descripcion: Control y automatizacion de dispositivos IoT
 *               mediante HTTP hacia el servidor de Packet Tracer.
 * ============================================================
 */
public class ControlDomotico {

    // ── Configuracion de red (datos reales del proyecto) ──
    static final String SERVER_IP   = "192.168.0.2";
    static final int    SERVER_PORT = 80;
    static final String USERNAME    = "admin";
    static final String PASSWORD    = "admin";
    static final String SSID        = "DarkHouse";
    static final String GATEWAY_IP  = "192.168.0.1";

    // ── Estado de dispositivos (false = apagado/cerrado) ──
    static final String[] NOMBRES = {
        "Luz (Light IoT1)",
        "Puerta (Door IoT0)",
        "Ventana (Window)",
        "Aire Acondicionado (IoT22)",
        "Electrodomestico (Appliance IoT3)"
    };
    static final String[] CLAVES = {
        "luz", "puerta", "ventana", "aire_acondicionado", "appliance"
    };
    static final int[] PINES = { 0, 1, 2, 3, 4 };
    static boolean[]  estado  = { false, false, false, false, false };

    // ── Formato de fecha/hora ─────────────────────────────
    static DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // ─────────────────────────────────────────────────────
    // LOG
    // ─────────────────────────────────────────────────────
    static void log(String mensaje) {
        System.out.println("[" + LocalDateTime.now().format(fmt) + "] " + mensaje);
    }

    // ─────────────────────────────────────────────────────
    // ENVIAR COMANDO HTTP AL SERVIDOR IoT
    // ─────────────────────────────────────────────────────
    static boolean enviarComando(String dispositivo, int pin, int valor) {
        try {
            String urlStr = String.format(
                "http://%s:%d/IoT/set?device=%s&pin=%d&value=%d&user=%s&pass=%s",
                SERVER_IP, SERVER_PORT, dispositivo, pin, valor, USERNAME, PASSWORD
            );
            HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(3000);
            conn.setReadTimeout(3000);
            int code = conn.getResponseCode();
            conn.disconnect();
            return code == 200;
        } catch (Exception e) {
            // Modo simulacion: Packet Tracer no activo, se ignora el error
            return false;
        }
    }

    // ─────────────────────────────────────────────────────
    // CONTROLAR UN DISPOSITIVO
    // ─────────────────────────────────────────────────────
    static void controlarDispositivo(int indice, boolean encender) {
        String accion = encender ? "Encendiendo/Abriendo" : "Apagando/Cerrando";
        log("  -> " + accion + " " + NOMBRES[indice] + " (pin " + PINES[indice] + ")");
        enviarComando(CLAVES[indice], PINES[indice], encender ? 1 : 0);
        estado[indice] = encender;
        log("     " + NOMBRES[indice] + ": " + (encender ? "ON" : "OFF"));
    }

    // ─────────────────────────────────────────────────────
    // MOSTRAR ESTADO ACTUAL
    // ─────────────────────────────────────────────────────
    static void mostrarEstado() {
        String linea = "  " + "=".repeat(46);
        System.out.println("\n" + linea);
        System.out.println("  " + centrar("ESTADO DE DISPOSITIVOS", 46));
        System.out.println(linea);
        for (int i = 0; i < NOMBRES.length; i++) {
            String est = estado[i] ? "ON " : "OFF";
            System.out.printf("  | Pin %d  %-32s %s |\n", PINES[i], NOMBRES[i], est);
        }
        System.out.println(linea + "\n");
    }

    static String centrar(String texto, int ancho) {
        int pad = (ancho - texto.length()) / 2;
        return " ".repeat(Math.max(0, pad)) + texto;
    }

    static void esperar(int segundos) {
        try { Thread.sleep(segundos * 1000L); } catch (InterruptedException ignored) {}
    }

    // ─────────────────────────────────────────────────────
    // RUTINAS DE AUTOMATIZACION
    // ─────────────────────────────────────────────────────

    /** Enciende/abre todos los dispositivos — Estado 1 del loop() JS */
    static void encenderTodo() {
        log("Rutina: ENCENDER TODO");
        for (int i = 0; i < NOMBRES.length; i++) {
            controlarDispositivo(i, true);
            esperar(0);
        }
        mostrarEstado();
    }

    /** Apaga/cierra todos los dispositivos — Estado 2 del loop() JS */
    static void apagarTodo() {
        log("Rutina: APAGAR TODO");
        for (int i = 0; i < NOMBRES.length; i++) {
            controlarDispositivo(i, false);
        }
        mostrarEstado();
    }

    /** Modo noche: luz OFF, puertas cerradas, AC ON */
    static void modoNoche() {
        log("Rutina: MODO NOCHE");
        controlarDispositivo(0, false); // Luz OFF
        controlarDispositivo(1, false); // Puerta cerrada
        controlarDispositivo(2, false); // Ventana cerrada
        controlarDispositivo(3, true);  // AC ON
        controlarDispositivo(4, false); // Appliance OFF
        mostrarEstado();
    }

    /** Modo dia: luz ON, puertas abiertas, AC OFF */
    static void modoDia() {
        log("Rutina: MODO DIA");
        controlarDispositivo(0, true);  // Luz ON
        controlarDispositivo(1, true);  // Puerta abierta
        controlarDispositivo(2, true);  // Ventana abierta
        controlarDispositivo(3, false); // AC OFF
        controlarDispositivo(4, true);  // Appliance ON
        mostrarEstado();
    }

    /** Modo seguridad: luz ON, todo cerrado */
    static void modoSeguridad() {
        log("Rutina: MODO SEGURIDAD");
        controlarDispositivo(0, true);  // Luz ON
        controlarDispositivo(1, false); // Puerta cerrada
        controlarDispositivo(2, false); // Ventana cerrada
        controlarDispositivo(3, false); // AC OFF
        controlarDispositivo(4, false); // Appliance OFF
        mostrarEstado();
    }

    /**
     * Replica exacta del loop() del MCU en JavaScript:
     *
     *   customWrite(0, 2);      // Luz ON
     *   customWrite(1, 1, 0);   // Puerta abierta
     *   customWrite(2, 1);      // Ventana abierta
     *   digitalWrite(3, HIGH);  // AC ON
     *   customWrite(4, 1);      // Appliance ON
     *   delay(5000);
     *   customWrite(0, 0);      // Luz OFF
     *   customWrite(1, 0, 1);   // Puerta cerrada
     *   customWrite(2, 0);      // Ventana cerrada
     *   digitalWrite(3, LOW);   // AC OFF
     *   customWrite(4, 0);      // Appliance OFF
     *   delay(5000);
     */
    static void automatizacionCiclica(int ciclos, int intervaloSegundos) {
        log("Automatizacion ciclica: " + ciclos + " ciclos x " + intervaloSegundos + "s");
        System.out.println("  (Replica exacta del loop() del MCU en JavaScript)\n");

        for (int i = 1; i <= ciclos; i++) {
            log("-- Ciclo " + i + "/" + ciclos + " --");

            // Estado 1: Todo encendido
            log("  [Estado 1] Dispositivos ENCENDIDOS");
            controlarDispositivo(0, true);  // customWrite(0, 2)
            controlarDispositivo(1, true);  // customWrite(1, 1, 0)
            controlarDispositivo(2, true);  // customWrite(2, 1)
            controlarDispositivo(3, true);  // digitalWrite(3, HIGH)
            controlarDispositivo(4, true);  // customWrite(4, 1)
            mostrarEstado();
            esperar(intervaloSegundos);     // delay(5000)

            // Estado 2: Todo apagado
            log("  [Estado 2] Dispositivos APAGADOS");
            controlarDispositivo(0, false); // customWrite(0, 0)
            controlarDispositivo(1, false); // customWrite(1, 0, 1)
            controlarDispositivo(2, false); // customWrite(2, 0)
            controlarDispositivo(3, false); // digitalWrite(3, LOW)
            controlarDispositivo(4, false); // customWrite(4, 0)
            mostrarEstado();
            esperar(intervaloSegundos);     // delay(5000)
        }
        log("Automatizacion ciclica completada.");
    }

    // ─────────────────────────────────────────────────────
    // MENU INTERACTIVO
    // ─────────────────────────────────────────────────────
    static void menu() {
        Scanner sc = new Scanner(System.in);
        boolean activo = true;

        while (activo) {
            System.out.println("\n" + "=".repeat(52));
            System.out.println("   RED DOMOTICA DarkHouse - Control Java");
            System.out.println("   Gateway: " + GATEWAY_IP + " | WiFi: WPA2-PSK");
            System.out.println("=".repeat(52));
            System.out.println("   [1] Encender todo");
            System.out.println("   [2] Apagar todo");
            System.out.println("   [3] Modo Noche");
            System.out.println("   [4] Modo Dia");
            System.out.println("   [5] Modo Seguridad");
            System.out.println("   [6] Automatizacion ciclica (replica MCU)");
            System.out.println("   [7] Ver estado actual");
            System.out.println("   [0] Salir");
            System.out.println("=".repeat(52));
            System.out.print("  Seleccione una opcion: ");

            String opcion = sc.nextLine().trim();

            switch (opcion) {
                case "1": encenderTodo();                          break;
                case "2": apagarTodo();                            break;
                case "3": modoNoche();                             break;
                case "4": modoDia();                               break;
                case "5": modoSeguridad();                         break;
                case "6": automatizacionCiclica(3, 5);            break;
                case "7": mostrarEstado();                         break;
                case "0":
                    System.out.println("\n  Sistema domotico cerrado.\n");
                    activo = false;
                    break;
                default:
                    System.out.println("  Opcion no valida. Intente de nuevo.");
            }
        }
        sc.close();
    }

    // ─────────────────────────────────────────────────────
    // MAIN
    // ─────────────────────────────────────────────────────
    public static void main(String[] args) {
        System.out.println("\n" + "=".repeat(52));
        System.out.println("  Sistema de Control Domotico - DarkHouse");
        System.out.println("  Red WiFi : " + SSID + " (WPA2-PSK)");
        System.out.println("  Servidor : " + SERVER_IP + ":" + SERVER_PORT);
        System.out.println("  Gateway  : " + GATEWAY_IP);
        System.out.println("=".repeat(52));
        System.out.println("\n  Dispositivos registrados:");
        for (int i = 0; i < NOMBRES.length; i++) {
            System.out.println("    Pin " + PINES[i] + " -> " + NOMBRES[i]);
        }
        System.out.println();
        menu();
    }
}
