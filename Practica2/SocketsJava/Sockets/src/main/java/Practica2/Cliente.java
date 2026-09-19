/*
 * El cliente se encarga de mandar el comando para consumir un dato
 * 
 */
package Practica2;

import java.io.*;
import java.net.*;

/**
 *
 * @author nsofi
 */
public class Cliente {

    public static void main(String[] args) {
        try (Socket socket = new Socket("localhost", 5000)) {
            PrintWriter salida = new PrintWriter(socket.getOutputStream(), true);
            BufferedReader entrada = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            BufferedReader teclado = new BufferedReader(new InputStreamReader(System.in));

            System.out.println("Conectado al servidor");
            System.out.println("Instrucciones: Escribe 'datos' para pedir un numero o 'detente' para finalizar...\n");

            while (true) {
                System.out.println("Escribe un comando: ");
                String comando = teclado.readLine();

                if (comando == null) {
                    break;
                }

                //Enviamos la orden al servidor
                salida.println(comando);

                // Esperar la respuesta del servidor (bloqueante hasta recibir el número)
                String respuesta = entrada.readLine();
                if (respuesta == null) {
                    break;
                }

                if ("SERVIDOR_DETENIDO".equals(respuesta)) {
                    System.out.println("\n[Cliente] El servidor confirmo la detención.");
                    break; // Salimos del ciclo para cerrar el socket
                }

                System.out.println("  [Cliente Consumidor] Recibido por red: " + respuesta);
                Thread.sleep(1500); // Simula el tiempo de procesamiento/consumo (1500 ms)
            }

            // Cierre seguro del socket
            socket.shutdownOutput();
            if (entrada.readLine() == null) {
                System.out.println("[Cliente] Conexion cerrada de forma segura (EOF).");
            }

        } catch (IOException | InterruptedException e) {
            System.err.println("Error en el cliente consumidor: " + e.getMessage());
        }
    }
}
