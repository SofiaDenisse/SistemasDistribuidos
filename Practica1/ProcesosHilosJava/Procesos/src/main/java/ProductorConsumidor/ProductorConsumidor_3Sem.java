/*
 * PRODUCTOR CONSUMIDOR CON 3 SEMAFOROS
 * 
 */
package ProductorConsumidor;

import java.util.LinkedList;
import java.util.Queue;
import java.util.concurrent.Semaphore;


/**
 *
 * @author nsofi
 */
public class ProductorConsumidor_3Sem {
    private static final int CAPACIDAD = 3;
    private static final Queue<Integer> bufer = new LinkedList<>();

    // Semáforos de control
    private static final Semaphore semaforoLlenos = new Semaphore(0);
    private static final Semaphore semaforoVacios = new Semaphore(CAPACIDAD);
    private static final Semaphore mutex = new Semaphore(1);

    public static void main(String[] args) {

        // --- HILO PRODUCTOR ---
        Thread productor = new Thread(() -> {
            int item = 1;
            while (true) {
                try {
                    semaforoVacios.acquire(); // Espera si el búfer está lleno
                    mutex.acquire();         // Entra a la sección crítica

                    bufer.add(item);
                    System.out.println("[Productor] Produjo: " + item + " | Bufer: " + bufer);
                    item++;

                    mutex.release();         // Sale de la sección crítica
                    semaforoLlenos.release(); // Avisa que hay un elemento disponible

                    Thread.sleep(800);       // Simula tiempo de producción
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        });

        // --- HILO CONSUMIDOR ---
        Thread consumidor = new Thread(() -> {
            while (true) {
                try {
                    semaforoLlenos.acquire(); // Espera si el búfer está vacío
                    mutex.acquire();          // Entra a la sección crítica

                    int item = bufer.poll();
                    System.out.println("  [Consumidor] Consumio: " + item + " | Bufer: " + bufer);

                    mutex.release();          // Sale de la sección crítica
                    semaforoVacios.release(); // Avisa que hay un espacio libre

                    Thread.sleep(1500);       // Simula tiempo de consumo
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;  
                }
            }
        });

        productor.start();
        consumidor.start();
    }
}
