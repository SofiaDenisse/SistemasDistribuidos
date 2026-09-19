/*
 * Ejemplo de aplicacion de semaforos 
 */
package Semaforos;

import java.util.concurrent.Semaphore;

/**
 *
 * @author nsofi
 */
public class EjemploSemaforo {
    public static void main(String[] args) {
        //Solo 2 hilos pueden entrar en la seccion critica al mismo tiempo
        Semaphore semaforo = new Semaphore(2);
        
        Runnable tarea = () ->{
            try{
                System.out.println(Thread.currentThread().getName() + " esperando...");
                semaforo.acquire();               // pide un "permiso"
                System.out.println(Thread.currentThread().getName() + " entró a la zona crítica");
                Thread.sleep(2000);                // simula trabajo

            }catch(InterruptedException e){
                Thread.currentThread().interrupt();
            
            }finally{
                System.out.println(Thread.currentThread().getName() + " libera el permiso");
                semaforo.release();                 // devuelve el permiso
            }
        };
        
        for (int i=0; i<5 ; i++){
            new Thread(tarea, "Hilo-"+i).start();
        }
    }
}
