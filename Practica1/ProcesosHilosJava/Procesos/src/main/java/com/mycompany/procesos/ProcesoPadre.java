/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.procesos;

import java.io.File;

/**
 *
 * @author nsofi
 */
public class ProcesoPadre {
    public static void main(String[] args) throws Exception {
        // 1. Obtener el PID del proceso padre actual
        long pidPadre = ProcessHandle.current().pid();
        System.out.println("[PROCESO PADRE] Iniciado. Mi PID es: " + pidPadre);

        // 2. Ruta a la carpeta 'bin' o 'target/classes' donde están los .class compilados
        String rutaClasspath = System.getProperty("user.dir") + File.separator + "target" + File.separator + "classes";

        // 3. Configurar el proceso hijo enviándole el PID del padre como argumento
        ProcessBuilder pb = new ProcessBuilder(
                "java",
                "-cp", rutaClasspath,
                "com.mycompany.procesos.ProcesoHijo",
                String.valueOf(pidPadre) // Argumento args[0] enviado al hijo
        );

        // Redirigir la entrada/salida para que el hijo imprima directo en la consola del padre
        pb.inheritIO();

        // 4. Lanzar el proceso hijo
        System.out.println("[PROCESO PADRE] Creando al proceso hijo...");
        Process procesoHijo = pb.start();

        // 5. Esperar a que el proceso hijo finalice
        int codigoSalida = procesoHijo.waitFor();
        System.out.println("[PROCESO PADRE] El proceso hijo termino con codigo de salida: " + codigoSalida);
    }
}
