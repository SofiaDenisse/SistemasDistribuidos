/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ComunicacionProcesos;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;

/**
 *
 * @author nsofi
 */
public class PH_TuberiaAbierta {
    public static void main(String[] args) throws IOException {

        BufferedReader entrada = new BufferedReader(new InputStreamReader(System.in));

        String linea;
        // El bucle mantiene la tubería abierta leyendo hasta recibir "SALIR" o EOF
        while ((linea = entrada.readLine()) != null) {
            if ("SALIR".equalsIgnoreCase(linea)) {
                System.out.println("Procesamiento finalizado. Adiós.");
                break;
            }

            // Responde al padre escribiendo en STDOUT
            System.out.println("Procesado correctamente -> " + linea.toUpperCase());
        }
    }
}
