
package PrimerEjemplo;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

/**
 *
 * @author nsofi
 */
public class Cliente {
    public static void main(String[] args) throws IOException {
        //1. Intentamos conectar al servidor (dispara el handshake TCP)
        
        try(Socket socket = new Socket("localhost", 5000)){
            PrintWriter salida = new PrintWriter(socket.getOutputStream(), true);
            BufferedReader entrada = new BufferedReader(new InputStreamReader(socket.getInputStream())); //bytes -> bytes en texto -> leer lineas completas en vez de char por char
            
            salida.println("Hola servidor :D"); //enviamos datos al servidor a traves del socket
            System.out.println("Respuesta del servidor: "+ entrada.readLine()); //esperamos respuesta

        }
    }
}
