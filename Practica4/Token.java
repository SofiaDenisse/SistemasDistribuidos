import java.io.Serializable;
import java.util.LinkedList;

/**
 * El Token es el objeto que circula por el anillo de nodos.
 * Mientras un nodo lo posee, tiene acceso EXCLUSIVO al buffer compartido
 * (esa es la sección crítica distribuida). Así se resuelve la exclusión
 * mutua sin necesidad de un servidor central: solo hay un token en todo
 * el sistema, y solo quien lo tiene puede producir o consumir.
 *
 * También carga el reloj lógico de Lamport, que sirve como mecanismo de
 * control de las peticiones (orden causal de los eventos del sistema).
 */
public class Token implements Serializable {

    private static final long serialVersionUID = 1L;

    public LinkedList<Integer> buffer;   // Buffer compartido (recurso distribuido)
    public int capacidad;                // Tamaño máximo del buffer
    public long relojLogico;             // Reloj de Lamport
    public int contadorItem;             // Siguiente valor a producir
    public int vueltas;                  // Cuántas veces ha dado la vuelta completa al anillo

    public boolean detener;              // true = el anillo debe apagarse
    public int idOrigenDetencion;        // id del nodo que pidió la detención

    public Token(int capacidad) {
        this.buffer = new LinkedList<>();
        this.capacidad = capacidad;
        this.relojLogico = 0;
        this.contadorItem = 1;
        this.vueltas = 0;
    }

    @Override
    public String toString() {
        return "Token{buffer=" + buffer + ", reloj=" + relojLogico + ", vueltas=" + vueltas + "}";
    }
}