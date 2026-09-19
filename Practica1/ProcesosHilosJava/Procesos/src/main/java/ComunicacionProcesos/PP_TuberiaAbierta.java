/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ComunicacionProcesos;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;

/**
 *
 * @author nsofi
 */
public class PP_TuberiaAbierta {
    public static void main(String[] args) throws Exception {
        
        // Obtenemos la ruta absoluta de la carpeta donde están compiladas las clases (.class)
        String classpath = System.getProperty("java.class.path");

        ProcessBuilder pb = new ProcessBuilder("java", "-cp", classpath, "ComunicacionProcesos.PH_TuberiaAbierta");
        pb.redirectErrorStream(true);
        Process proceso = pb.start();

        // Tubería de salida hacia el STDIN del hijo
        PrintWriter escritor = new PrintWriter(proceso.getOutputStream(), true);
        
        // Tubería de entrada desde el STDOUT del hijo
        BufferedReader lector = new BufferedReader(new InputStreamReader(proceso.getInputStream()));

        String[] mensajes = {"Primer mensaje", "Segundo mensaje", "Tercer mensaje", "SALIR"};

        for (String msg : mensajes) {
            System.out.println("[PADRE] Enviando: " + msg);
            escritor.println(msg); // Escribe en la tubería

            String respuesta = lector.readLine(); // Lee la respuesta de la tubería
            System.out.println("[PADRE] Respuesta recibida: " + respuesta);
        }

        proceso.waitFor();
        System.out.println("[PADRE] Proceso hijo finalizado.");
    }
}
