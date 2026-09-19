/*
* Nájera García Sofía Denisse
 */
package Practica3;

import java.io.*;
import java.net.*;
import java.util.LinkedList;
import java.util.Queue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;

/**
 *
 * @author nsofi
 */
public class Servidor {

    private static final int CAPACIDAD = 5;
    private static final Queue<Integer> bufer = new LinkedList<>();

    // Semáforos de control concurrente
    private static final Semaphore semaforoConsumidor = new Semaphore(0);
    private static final Semaphore semaforoProductor = new Semaphore(CAPACIDAD);
    private static final Semaphore mutex = new Semaphore(1);

    // Definimos el tamaño del Pool (Máximo 3 clientes simultáneos)
    private static final int MAX_CLIENTES = 3;

    public static void main(String[] args) {

        // 1. Hilo Productor
        Thread productor = new Thread(() -> {
            int item = 1;
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    semaforoProductor.acquire();
                    mutex.acquire();

                    bufer.add(item);
                    System.out.println("[Productor] Produjo: " + item + " | Bufer: " + bufer);
                    item++;

                    mutex.release();
                    semaforoConsumidor.release();
                    Thread.sleep(800);

                } catch (InterruptedException e) {
                    System.out.println("[Servidor] Hilo Productor interrumpido.");
                    break;
                }
            }
        });
        productor.start();

        // 2. Creamos la "piscina" de hilos
        ExecutorService poolClientes = Executors.newFixedThreadPool(MAX_CLIENTES);

        // 3. Aceptor de Conexiones
        try (ServerSocket servidor = new ServerSocket(5000)) {
            System.out.println("Servidor escuchando (Max " + MAX_CLIENTES + " clientes concurrentes)...");

            while (true) {
                Socket socketCliente = servidor.accept();
                System.out.println("NUEVO CLIENTE conectado desde: " + socketCliente.getInetAddress());

                // En lugar de instanciar un Thread nuevo, delegamos la tarea al Pool
                poolClientes.execute(new ManejadorCliente(socketCliente));
            }

        } catch (IOException e) {
            System.err.println("Error en el servidor principal: " + e.getMessage());
        } finally {
            // Apagado seguro del Pool si el servidor llegara a detenerse
            poolClientes.shutdown();
        }
    }

    // La clase ManejadorCliente sigue implementando Runnable, 
    // pero ahora es ejecutada por el ExecutorService.
    private static class ManejadorCliente implements Runnable {

        private final Socket socketCliente;

        public ManejadorCliente(Socket socketCliente) {
            this.socketCliente = socketCliente;
        }

        @Override
        public void run() {
            try (
                    BufferedReader entrada = new BufferedReader(new InputStreamReader(socketCliente.getInputStream())); 
                    PrintWriter salida = new PrintWriter(socketCliente.getOutputStream(), true)) {
                
                //Escuchamos continuamente las peticiones del cliente
                String peticion;
                while ((peticion = entrada.readLine()) != null) {

                    if ("detente".equalsIgnoreCase(peticion.trim())) {
                        System.out.println("[Servidor] Cliente desconectado. Liberando hilo al Pool...");
                        salida.println("SERVIDOR_DETENIDO");
                        break;
                    }

                    if ("datos".equalsIgnoreCase(peticion.trim())) {
                        semaforoConsumidor.acquire();
                        mutex.acquire();

                        int item = bufer.poll();
                        // El nombre del hilo ahora mostrará que pertenece al Pool (ej. pool-1-thread-3)
                        System.out.println("  [Servidor -> " + Thread.currentThread().getName()
                                + "] Entregó: " + item + " | Bufer: " + bufer);

                        mutex.release();
                        semaforoProductor.release();

                        salida.println(item);
                    } else {
                        salida.println("Comando no reconocido");
                    }
                }
            } catch (IOException | InterruptedException e) {
                System.err.println("Conexion interrumpida: " + e.getMessage());
            } finally {
                System.out.println("[Servidor] Conexión con el cliente finalizada.");
            }
        }
    }
}
