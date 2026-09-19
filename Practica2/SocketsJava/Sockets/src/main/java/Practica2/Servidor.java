/*
 * El servidor se encarga de producir y enviar los datos al cliente
 * 
 */
package Practica2;

import java.io.*;
import java.net.*;
import java.util.LinkedList;
import java.util.Queue;
import java.util.concurrent.Semaphore;

/**
 *
 * @author nsofi
 */
public class Servidor {

    private static final int CAPACIDAD = 3;
    private static final Queue<Integer> bufer = new LinkedList<>();

    //Necesitamos los mismos tres semáforos de la práctica anterior para que no se presenten condiciones de carrera
    private static final Semaphore semaforoConsumidor = new Semaphore(0);
    private static final Semaphore semaforoProductor = new Semaphore(CAPACIDAD);
    private static final Semaphore mutex = new Semaphore(1);

    public static void main(String[] args) throws IOException {
        //Hilo productor (Genera los datos dentro del servidor)
        Thread productor = new Thread(() -> {
            int item = 1;

            while (true) {
                try {
                    semaforoProductor.acquire(); //Checa si el bufer esta lleno
                    mutex.acquire(); //toma un permiso para meter el item al bufer

                    bufer.add(item);
                    System.out.println("[Servidor - Productor] Produjo: " + item + " | Bufer: " + bufer);
                    item++;

                    mutex.release();
                    semaforoConsumidor.release(); //Aumentamos el semaforo para otorgar un permiso al consumidor | Notifica que ya hay un dato listo
                    Thread.sleep(800);

                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        });

        productor.start();

        //=====================
        //Establecemos la comunicacion con nuestro consumidor (Cliente) y administramos sus peticiones
        //=====================
        
        try (ServerSocket servidor = new ServerSocket(5000)) {
            //Handshake
            System.out.println("Servidor escuchando en el puerto 5000...");
            Socket socketCliente = servidor.accept();
            System.out.println("Cliente conectado desde: " + socketCliente.getInetAddress());

            ///Abrimos canales de comunicacion
            BufferedReader entrada = new BufferedReader(new InputStreamReader(socketCliente.getInputStream())); //bytes -> caracteres -> lineas completas hasta '\n'
            PrintWriter salida = new PrintWriter(socketCliente.getOutputStream(), true);

            String peticion;
            //Escucha las peticiones del cliente
            while ((peticion = entrada.readLine()) != null) {

                // Deteccion del comando de detencion
                if ("detente".equalsIgnoreCase(peticion.trim())) {
                    System.out.println("\n[Servidor] Se recibio la orden 'Detente' del cliente.");
                    salida.println("SERVIDOR_DETENIDO"); // Confirmación al cliente
                    break; // Salimos del ciclo para iniciar el cierre seguro
                }
                
                // Solicitud de consumo (dame_dato)
                
                if ("datos".equalsIgnoreCase(peticion.trim())){
                    //Hacemos el manejo del consumo con los semaforos
                    semaforoConsumidor.acquire();
                    mutex.acquire();
                    
                    int item = bufer.poll(); //Consume un dato
                    
                    mutex.release();
                    semaforoProductor.release();
                    
                    salida.println(item); //Enviamos el dato que se ha consumido al cliente
                }else{
                    salida.println("Comando no reconocido");
                }   
            }
            
            
            //Salida controlada (Graceful Shutdown)
            productor.interrupt(); //Detenemos el hilo productor(Servidor)
            socketCliente.shutdownOutput(); //Cierra el canal de salida
            System.out.println("[Servidor] Conexion cerrada con exito.");
            
        }catch (IOException | InterruptedException e) {
            System.err.println("Conexion finalizada o error: " + e.getMessage());
        }

    }
}
