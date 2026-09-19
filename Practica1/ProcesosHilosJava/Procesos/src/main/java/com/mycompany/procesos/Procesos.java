//CREANDO PROCESOS EN JAVA
package com.mycompany.procesos;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 *
 * @author nsofi
 */
public class Procesos {

    public static void main(String[] args) throws Exception {
        System.out.println("Ejemplo de creacion de un proceso en Java\n");

        // 1. Definimos el comando a ejecutar y sus argumentos
        ProcessBuilder pb = new ProcessBuilder("ping", "-n", "3", "google.com");

        // 2. Redirigimos el error estándar hacia la salida estándar (opcional)
        pb.redirectErrorStream(true);

        // 3. Iniciamos el proceso del SO
        Process proceso = pb.start();
        System.out.println("PID del proceso: "+proceso.pid());

        // 4. Leemos la salida del proceso hijo
        BufferedReader lector = new BufferedReader(
                new InputStreamReader(proceso.getInputStream(), StandardCharsets.UTF_8));

        String linea;

        while ((linea = lector.readLine()) != null) {

            System.out.println("[Proceso hijo] " + linea);

        }

        // 5. Esperamos a que termine y recuperamos el código de salida
        int codigoSalida = proceso.waitFor();
        proceso.destroy();

        System.out.println("El proceso termino con codigo: " + codigoSalida);

    }
}
