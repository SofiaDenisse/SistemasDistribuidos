/*
 * Creando hilos con Runnable
 * Runnable separa ¿Que se ejecuta? de ¿como se ejecuta?
 */
package Hilos;

/**
 *
 * @author nsofi
 */

public class EjemploRunnable {
    public static void main(String[] args) {
        Thread hilo1 = new Thread(new TareaImprimir(), "Hilo-A");

        Thread hilo2 = new Thread(new TareaImprimir(), "Hilo-B");
        
        Thread hilo3 = new Thread(new TareaImprimir(), "Hilo-C");

        hilo1.start();

        hilo2.start();
        
        hilo3.start();
    }
}

class TareaImprimir implements Runnable{
    public void run(){
        for (int i=0; i<5; i++){
            System.out.println("Iteracion "+i+" en "+Thread.currentThread().getName());
        }
    }
}

