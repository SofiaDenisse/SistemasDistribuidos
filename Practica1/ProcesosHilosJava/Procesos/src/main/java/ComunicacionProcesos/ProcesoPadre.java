//Comunicando con tuberias (streams)
package ComunicacionProcesos;

import java.io.*;

public class ProcesoPadre {

    public static void main(String[] args) throws Exception {

        // Obtenemos la ruta absoluta de la carpeta donde están compiladas las clases (.class)
        String classpath = System.getProperty("java.class.path");

        // Apuntamos a la carpeta de salida (bin o target/classes) y al nombre completo de la clase
        ProcessBuilder pb = new ProcessBuilder("java", "-cp", classpath , "ComunicacionProcesos.ProcesoHijo");
        pb.redirectErrorStream(true);
        Process proceso = pb.start();

        // 1. Enviamos el mensaje al hijo
        OutputStream salidaHaciaHijo = proceso.getOutputStream();
        PrintWriter escritor = new PrintWriter(salidaHaciaHijo, true);
        escritor.println("Hola desde el proceso padre");

        // 2. Leemos la respuesta que el hijo imprimió en su System.out
        BufferedReader lector = new BufferedReader(
                new InputStreamReader(proceso.getInputStream()));

        System.out.println("Respuesta del hijo: " + lector.readLine());

        escritor.close();
        proceso.waitFor(); // Esperamos a que finalice el hijo
        proceso.destroy();
    }
}
