package ProductorConsumidor;

import java.util.LinkedList;
import java.util.Queue;
import java.util.concurrent.Semaphore;

/*
class Entidades{
    private Queue<Integer> almacen = new LinkedList<>();
    private final int CAPACIDAD = 5;
    
    
    public synchronized void producir() throws InterruptedException{
        int elemento = 0;
        while(true){
            while(almacen.size() == CAPACIDAD){ //Si el almacen esta lleno entonces a mimir productor
                wait();
            }
            System.out.println("Productor produce: "+elemento);
            almacen.add(elemento); //Añadimos un elemento al almacen
            elemento++; //Incrementamos el elemento
            notify(); //Avisamos al consumidor que ya hay un producto disponible
            Thread.sleep(1000); //Simulamos el trabajo de produccion
        }
    }
    
    public synchronized void consumir() throws InterruptedException{
        while(true){
            while(almacen.isEmpty()){
                wait();
            }
            
            int elemento = almacen.poll(); //Sacamos un elemento del almacen simulando el consumo del producto
            System.out.println("Consumidor "+ Thread.currentThread().getName() +"consume: "+elemento);
            notify();   //Le avisa al productor que ya hay un espacio para producir
            Thread.sleep(1000); //Consume el producto en un segundo
        }
    }
}



public class ProductorConsumidor {
    public static void main(String[] args) {
        Entidades pc = new Entidades();
        Thread productor = new Thread(()->{
           try{
               pc.producir();
           }catch(InterruptedException e){
               throw new RuntimeException(e);
           } 
        });
        
        
        Thread consumidor = new Thread(()->{
            try{
               pc.consumir();
           }catch(InterruptedException e){
               throw new RuntimeException(e);
           } 
        }, "Hilo1");
        
        productor.start();
        consumidor.start();
    }
}
*/

//SI UTILIZARAMOS NOTIFYALL() PODRIAMOS CREAR VARIOS HILOS QUE COMPITAN POR VER QUIEN DESPIERTA PRIMERO

class Entidades {
    private final Queue<Integer> almacen = new LinkedList<>();
    private final int CAPACIDAD = 5;

    public void producir() throws InterruptedException {
        int elemento = 0;
        while (true) {
            synchronized (this) {
                while (almacen.size() == CAPACIDAD) {
                    wait(); // Se bloquea si está lleno
                }
                System.out.println("Productor produce: " + elemento);
                almacen.add(elemento);
                elemento++;
                
                notifyAll(); // Despierta a TODOS los consumidores dormidos
            } // Aquí finaliza el bloque synchronized y SE LIBERA EL CERROJO

            Thread.sleep(800); // La simulación ocurre fuera del cerrojo
        }
    }

    public void consumir() throws InterruptedException {
        while (true) {
            int elemento;
            synchronized (this) {
                while (almacen.isEmpty()) {
                    wait(); // Se bloquea si está vacío
                }

                elemento = almacen.poll();
                System.out.println("Consumidor " + Thread.currentThread().getName() + " consume: " + elemento);
                
                notifyAll(); // Despierta al productor y a otros consumidores
            } // Aquí se libera el cerrojo

            Thread.sleep(1000); // La simulación del consumo ocurre fuera del cerrojo
        }
    }
}

public class ProductorConsumidor {
    public static void main(String[] args) {
        Entidades pc = new Entidades();

        Thread productor = new Thread(() -> {
            try { pc.producir(); } 
            catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        }, "Productor");

        productor.start();

        // Creamos 4 consumidores
        for (int i = 1; i <= 1; i++) {
            Thread consumidor = new Thread(() -> {
                try { pc.consumir(); } 
                catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            }, "Hilo" + i);
            consumidor.start();
        }
    }
}
