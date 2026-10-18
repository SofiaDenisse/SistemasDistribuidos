import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.rmi.NoSuchObjectException;
import java.rmi.NotBoundException;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.util.Random;

/**
 * Nodo de arquitectura Multiples Clientes - Multiples Servidores, versión RMI.
 *
 * Cada Nodo:
 *   - Es SERVIDOR: exporta un objeto remoto (así mismo) y lo publica en su
 *     propio RMI Registry (uno embebido por nodo, en su propio puerto).
 *     Ya no hay ServerSocket ni ciclo accept() escrito a mano: el runtime
 *     de RMI arranca su propio pool de hilos para atender recibirToken().
 *   - Es CLIENTE: cuando termina de usar el token, busca (lookup) el stub
 *     de su nodo sucesor en el Registry de ESE nodo, y le llama
 *     recibirToken(token) como si fuera un método local.
 *
 * Mecanismo de concurrencia: TOKEN RING (igual que la versión con sockets).
 * Mecanismo de control de peticiones: Reloj lógico de Lamport (igual).
 *
 * Lo único que cambió de verdad es la "tubería" de comunicación: antes
 * Socket/ObjectOutputStream escritos a mano, ahora una interfaz remota y
 * un Registry. La lógica de negocio (token ring, Lamport, apagado
 * ordenado) es la misma.
 */
public class NodoRMI extends UnicastRemoteObject implements ServicioNodo {

    private static final String NOMBRE_SERVICIO = "NodoToken";

    private final int miId;
    private final int miPuerto;
    private final String hostSiguiente;
    private final int puertoSiguiente;

    private long relojLogico = 0;
    private volatile boolean solicitudDetencion = false;
    private volatile boolean terminado = false;

    protected NodoRMI(int miId, int miPuerto, String hostSiguiente, int puertoSiguiente) throws RemoteException {
        super(); // Exporta este objeto como remoto (equivalente a "abrir el servidor")
        this.miId = miId;
        this.miPuerto = miPuerto;
        this.hostSiguiente = hostSiguiente;
        this.puertoSiguiente = puertoSiguiente;
    }

    // ---------------------------------------------------------------
    // Método remoto: lo invoca el nodo PREDECESOR a través de su stub.
    // ---------------------------------------------------------------
    @Override
    public void recibirToken(Token token) throws RemoteException {
        // IMPORTANTE: esto es lo que más cambia respecto a sockets.
        // Si procesáramos y reenviáramos el token AQUÍ MISMO, de forma
        // síncrona, la llamada RMI de quien nos llamó se quedaría
        // bloqueada esperando a que regresemos -- y como nosotros, para
        // regresar, tendríamos que esperar a que el resto del anillo
        // complete su vuelta (porque enviarToken() también es una llamada
        // RMI síncrona), el anillo completo quedaría colgado de una
        // enorme cadena de llamadas nunca terminan, por la sencilla razón
        // de que el token nunca deja de circular.
        //
        // La solución: delegar el trabajo real a un hilo nuevo y regresar
        // de inmediato. Así el predecesor queda libre al instante, tal
        // como pasaba en la versión de sockets (mandar el token no
        // esperaba a que el siguiente nodo terminara de usarlo).
        new Thread(() -> procesarRecepcion(token)).start();
    }

    private void procesarRecepcion(Token token) {
        // Actualización del reloj de Lamport al recibir un evento.
        relojLogico = Math.max(relojLogico, token.relojLogico) + 1;

        if (token.detener) {
            if (token.idOrigenDetencion == miId) {
                System.out.println("[Nodo " + miId + "] La señal de detención completó "
                        + "el anillo: todos los nodos fueron notificados. Cerrando.");
                finalizar();
            } else {
                System.out.println("[Nodo " + miId + "] Señal de detención recibida "
                        + "(originada por el Nodo " + token.idOrigenDetencion + "). "
                        + "Reenviando al siguiente nodo y cerrando...");
                enviarToken(token);
                finalizar();
            }
            return;
        }

        if (solicitudDetencion) {
            token.detener = true;
            token.idOrigenDetencion = miId;
            System.out.println("[Nodo " + miId + "] >> Iniciando apagado ordenado del anillo...");
            enviarToken(token);
            // Este nodo NO se cierra todavía; sigue vivo esperando a que la
            // señal complete la vuelta (caso de arriba, idOrigenDetencion==miId).
            return;
        }

        procesarToken(token);
        enviarToken(token);
    }

    /** Sección crítica distribuida: aquí, y solo aquí, se toca el buffer compartido. */
    private void procesarToken(Token token) {
        Random rnd = new Random();
        boolean intentaProducir = rnd.nextBoolean();

        if (intentaProducir && token.buffer.size() < token.capacidad) {
            int item = token.contadorItem++;
            token.buffer.add(item);
            System.out.println("[Nodo " + miId + "] (PRODUCTOR) reloj=" + relojLogico
                    + " produjo " + item + " | buffer=" + token.buffer);
        } else if (!token.buffer.isEmpty()) {
            int item = token.buffer.poll();
            System.out.println("[Nodo " + miId + "] (CONSUMIDOR) reloj=" + relojLogico
                    + " consumió " + item + " | buffer=" + token.buffer);
        } else {
            System.out.println("[Nodo " + miId + "] reloj=" + relojLogico
                    + " buffer vacío y con espacio libre, no hace nada esta vuelta.");
        }

        try {
            Thread.sleep(1000); // simula el tiempo de "trabajo" con el recurso
        } catch (InterruptedException ignored) {
        }
    }

    // ---------------------------------------------------------------
    // Rol cliente: busca al sucesor en SU Registry y le entrega el token.
    // ---------------------------------------------------------------
    private void enviarToken(Token token) {
        relojLogico++; // evento de envío
        token.relojLogico = relojLogico;

        boolean enviado = false;
        while (!enviado) {
            try {
                Registry registroSiguiente = LocateRegistry.getRegistry(hostSiguiente, puertoSiguiente);
                ServicioNodo stubSiguiente = (ServicioNodo) registroSiguiente.lookup(NOMBRE_SERVICIO);
                stubSiguiente.recibirToken(token); // esto SÍ es una llamada remota normal
                enviado = true;
                System.out.println("[Nodo " + miId + "] Token enviado -> " + hostSiguiente + ":" + puertoSiguiente);

            } catch (RemoteException | NotBoundException e) {
                System.out.println("[Nodo " + miId + "] Siguiente nodo no disponible aún, reintentando en 1s...");
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException ignored) {
                }
            }
        }
    }

    private void finalizar() {
        terminado = true;
        try {
            UnicastRemoteObject.unexportObject(this, true); // deja de aceptar llamadas remotas
        } catch (NoSuchObjectException ignored) {
        }
        System.exit(0);
    }

    public void iniciar(boolean esGenerador, int capacidadBuffer) throws RemoteException {
        // Creamos un Registry EMBEBIDO en este mismo proceso, en miPuerto.
        // No hace falta levantar "rmiregistry" aparte: LocateRegistry
        // .createRegistry() arranca uno dentro de esta JVM.
        Registry registroLocal = LocateRegistry.createRegistry(miPuerto);
        registroLocal.rebind(NOMBRE_SERVICIO, this);

        System.out.println("[Nodo " + miId + "] Registry RMI activo en el puerto " + miPuerto
                + " | Siguiente en el anillo -> " + hostSiguiente + ":" + puertoSiguiente);
        System.out.println("[Nodo " + miId + "] Escribe 'detente' + Enter en cualquier momento "
                + "para apagar TODO el anillo de forma ordenada.\n");

        if (esGenerador) {
            new Thread(() -> {
                try {
                    Thread.sleep(3000); // da tiempo a que los demás nodos ya estén arriba
                    Token tokenInicial = new Token(capacidadBuffer);
                    System.out.println("[Nodo " + miId + "] >> Generando token inicial (capacidad="
                            + capacidadBuffer + ") y lanzándolo al anillo...");
                    enviarToken(tokenInicial);
                } catch (InterruptedException ignored) {
                }
            }).start();
        }

        // A diferencia de la versión con sockets, el hilo principal YA NO
        // está ocupado en un while(true){ servidor.accept(); ... }. Ese
        // trabajo ahora lo hace el runtime de RMI por su cuenta (arrancó
        // sus propios hilos al exportar el objeto, en el constructor).
        // Así que el hilo principal queda libre para, simplemente, leer
        // la consola.
        BufferedReader teclado = new BufferedReader(new InputStreamReader(System.in));
        String linea;
        try {
            while (!terminado && (linea = teclado.readLine()) != null) {
                if ("detente".equalsIgnoreCase(linea.trim())) {
                    solicitudDetencion = true;
                    System.out.println("[Nodo " + miId + "] Solicitud de apagado registrada. "
                            + "Se enviará al anillo en cuanto este nodo reciba el token...");
                }
            }
        } catch (IOException ignored) {
        }
    }

    public static void main(String[] args) {
        if (args.length < 4) {
            System.out.println("Uso:");
            System.out.println("  java NodoRMI <miId> <miPuerto> <hostSiguiente> <puertoSiguiente> [esGenerador] [capacidadBuffer]");
            System.out.println();
            System.out.println("Ejemplo de anillo con 3 nodos en la misma máquina:");
            System.out.println("  java NodoRMI 0 5000 localhost 5001 true 5");
            System.out.println("  java NodoRMI 1 5001 localhost 5002");
            System.out.println("  java NodoRMI 2 5002 localhost 5000");
            return;
        }

        int miId = Integer.parseInt(args[0]);
        int miPuerto = Integer.parseInt(args[1]);
        String hostSiguiente = args[2];
        int puertoSiguiente = Integer.parseInt(args[3]);
        boolean esGenerador = args.length > 4 && Boolean.parseBoolean(args[4]);
        int capacidadBuffer = args.length > 5 ? Integer.parseInt(args[5]) : 5;

        try {
            NodoRMI nodo = new NodoRMI(miId, miPuerto, hostSiguiente, puertoSiguiente);
            nodo.iniciar(esGenerador, capacidadBuffer);
        } catch (RemoteException e) {
            System.err.println("Error iniciando el nodo " + miId + ": " + e.getMessage());
        }
    }
}
