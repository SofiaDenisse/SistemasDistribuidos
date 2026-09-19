/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ComunicacionProcesos;

import java.io.*;
/**
 *
 * @author nsofi
 */
public class ProcesoHijo {
    public static void main(String[] args) throws IOException {

        BufferedReader entrada = new BufferedReader(new InputStreamReader(System.in));

        // Lee lo que el padre envió por 'escritor.println'
        String linea = entrada.readLine();

        // Esta salida la captura el 'lector' del padre
        System.out.println("Recibí: " + linea);

    }
}
