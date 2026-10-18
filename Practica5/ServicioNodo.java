import java.rmi.Remote;
import java.rmi.RemoteException;

/**
 * Interfaz remota: el "contrato" de lo que un nodo le puede pedir a otro
 * por RMI. Es el equivalente a tener, en la versión de sockets, un
 * protocolo de texto ("datos", "detente", etc.) que ambos lados entendían
 * -- solo que aquí, en vez de un protocolo inventado a mano, es una
 * interfaz de Java normal.
 *
 * Toda interfaz remota debe extender Remote, y todo método remoto debe
 * declarar "throws RemoteException", porque ahora la llamada puede fallar
 * por razones que una llamada local nunca tendría: el otro nodo se cayó,
 * la red falló, el objeto remoto ya no está exportado, etc.
 */
public interface ServicioNodo extends Remote {

    /**
     * Le entrega el Token a este nodo. Lo invoca el nodo PREDECESOR en el
     * anillo a través del stub que obtuvo con Registry.lookup().
     */
    void recibirToken(Token token) throws RemoteException;
}
