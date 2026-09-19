
package PrimerEjemplo;

import java.io.*;
import java.net.*;


/**
 *
 * @author nsofi
 * 
 * ServerSocket -> Escucha conexiones entrantes en un puerto
 * Socket -> Representa una conexión activa (canal de comunicación)
 * 
 * 1. Abren el canal del socket 
 * 2. Hacen handshake
 * 3. Abren los canales de comunicación
 */

public class Servidor {
    public static void main(String[] args) throws IOException { 
        //1. Abrimos el socket en el puerto 5000
        try(ServerSocket servidor = new ServerSocket(5000)){
            System.out.println("Servidor escuchando en el puerto 5000...");
            
            //El servidor se bloquea hasta que acepta a un cliente
            Socket socketCliente = servidor.accept();
            System.out.println("Cliente conectado desde: "+socketCliente.getInetAddress()); //Obtenemos la direccion de la tarjeta de red
            
            //Streams de comunicacion con ese cliente
            BufferedReader entrada = new BufferedReader(new InputStreamReader(socketCliente.getInputStream())); //Lector
            PrintWriter salida = new PrintWriter(socketCliente.getOutputStream(), true); //Escritor, activamos el auto-flush con true
            
            //Se queda escuchando hasta que recibe una petición del cliente
            String mensaje = entrada.readLine(); //Bloquea hasta recibir una linea del cliente
            System.out.println("Cliente dice: "+ mensaje);
            
            // Respuesta enviada al cliente:
            salida.println("¡Hola Cliente! Recibí tu mensaje correctamente.");
            
            socketCliente.close(); //Cerramos el canal con este cliente
        }
    }
}
