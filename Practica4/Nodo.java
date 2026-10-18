import java.io.*;
import java.net.*;
import java.util.Random;

/**
 * Nodo de arquitectura Multiples Clientes - Multiples Servidores.
 *
 * Cada Nodo:
 *   - Es SERVIDOR: escucha en su propio puerto esperando el token que le
 *     manda su nodo PREDECESOR en el anillo.
 *   - Es CLIENTE: cuando termina de usar el token, se conecta como cliente
 *     al nodo SUCESOR para entregarle el token.
 *
 * Mecanismo de concurrencia: TOKEN RING (anillo con testigo).
 *   Solo existe UN token en todo el sistema. Mientras un nodo lo tiene,
 *   goza de exclusión mutua sobre el buffer compartido (que viaja dentro
 *   del token). Al terminar, lo reenvía al siguiente nodo del anillo.
 *   Esto es exactamente el problema productor/consumidor, pero resuelto
 *   de forma DISTRIBUIDA en vez de con semáforos locales.
 *
 * Mecanismo de control de peticiones: Reloj lógico de Lamport
 *   (regla: reloj = max(reloj_local, reloj_recibido) + 1 en cada evento
 *   de recepción, y reloj++ en cada evento de envío/interno). Permite
 *   ordenar causalmente las operaciones aunque cada nodo tenga su propio
 *   reloj físico.
 */
public class Nodo {

    private final int miId;
    private final int miPuerto;
    private final String hostSiguiente;
    private final int puertoSiguiente;

    private long relojLogico = 0;

    // Se activa cuando el usuario escribe "detente" en la consola de ESTE nodo.
    // No apaga nada de inmediato: espera a que este nodo tenga el token para
    // poder inyectar la señal de apagado de forma ordenada dentro del anillo.
    private volatile boolean solicitudDetencion = false;

    public Nodo(int miId, int miPuerto, String hostSiguiente, int puertoSiguiente) {
        this.miId = miId;
        this.miPuerto = miPuerto;
        this.hostSiguiente = hostSiguiente;
        this.puertoSiguiente = puertoSiguiente;
    }

    public void iniciar(boolean esGenerador, int capacidadBuffer) throws IOException {
        ServerSocket servidor = new ServerSocket(miPuerto);
        System.out.println("[Nodo " + miId + "] Escuchando en puerto " + miPuerto
                + " | Siguiente en el anillo -> " + hostSiguiente + ":" + puertoSiguiente);
        System.out.println("[Nodo " + miId + "] Escribe 'detente' + Enter en cualquier momento "
                + "para apagar TODO el anillo de forma ordenada.\n");

        // Hilo que escucha el teclado de este nodo en paralelo al bucle principal.
        // Solo marca una bandera; quien realmente inyecta la señal en el anillo
        // es el bucle principal, cuando a este nodo le toque tener el token.
        Thread lectorConsola = new Thread(() -> {
            BufferedReader teclado = new BufferedReader(new InputStreamReader(System.in));
            String linea;
            try {
                while ((linea = teclado.readLine()) != null) {
                    if ("detente".equalsIgnoreCase(linea.trim())) {
                        solicitudDetencion = true;
                        System.out.println("[Nodo " + miId + "] Solicitud de apagado registrada. "
                                + "Se enviará al anillo en cuanto este nodo reciba el token...");
                    }
                }
            } catch (IOException ignored) {
            }
        });
        lectorConsola.setDaemon(true);
        lectorConsola.start();

        // Solo UN nodo del anillo debe crear el token inicial (el "generador").
        if (esGenerador) {
            new Thread(() -> {
                try {
                    // Pequeña espera para dar tiempo a que los demás nodos
                    // ya estén escuchando antes de lanzar el primer token.
                    Thread.sleep(3000);
                    Token tokenInicial = new Token(capacidadBuffer);
                    relojLogico++;
                    tokenInicial.relojLogico = relojLogico;
                    System.out.println("[Nodo " + miId + "] >> Generando token inicial (capacidad="
                            + capacidadBuffer + ") y lanzándolo al anillo...");
                    enviarToken(tokenInicial);
                } catch (InterruptedException | IOException e) {
                    System.err.println("[Nodo " + miId + "] Error generando token inicial: " + e.getMessage());
                }
            }).start();
        }

        // Bucle principal: rol de SERVIDOR.
        // Recibe el token de su predecesor, entra a su "sección crítica"
        // (produce o consume), y luego actúa como CLIENTE para reenviarlo.
        while (true) {
            try (Socket socketPredecesor = servidor.accept();
                 ObjectInputStream entrada = new ObjectInputStream(socketPredecesor.getInputStream())) {

                Token token = (Token) entrada.readObject();

                // Actualización del reloj de Lamport al recibir un evento.
                relojLogico = Math.max(relojLogico, token.relojLogico) + 1;

                if (token.detener) {
                    // Este token ya trae la señal de apagado (la puso otro nodo,
                    // o este mismo nodo la puso y ya dio la vuelta completa).
                    if (token.idOrigenDetencion == miId) {
                        System.out.println("[Nodo " + miId + "] La señal de detención completó "
                                + "el anillo: todos los nodos fueron notificados. Cerrando.");
                        servidor.close();
                        System.exit(0);
                    } else {
                        System.out.println("[Nodo " + miId + "] Señal de detención recibida "
                                + "(originada por el Nodo " + token.idOrigenDetencion + "). "
                                + "Reenviando al siguiente nodo y cerrando...");
                        enviarToken(token);
                        servidor.close();
                        System.exit(0);
                    }
                    continue;
                }

                if (solicitudDetencion) {
                    // Este nodo tiene el token y el usuario pidió detener el sistema:
                    // convertimos este token en la señal de apagado y lo mandamos a girar.
                    token.detener = true;
                    token.idOrigenDetencion = miId;
                    System.out.println("[Nodo " + miId + "] >> Iniciando apagado ordenado del anillo...");
                    enviarToken(token);
                    // OJO: este nodo NO se cierra todavía; sigue en el bucle esperando
                    // a que la señal complete la vuelta (arriba, "idOrigenDetencion == miId").
                    continue;
                }

                procesarToken(token);

                enviarToken(token);

            } catch (IOException | ClassNotFoundException e) {
                System.err.println("[Nodo " + miId + "] Error recibiendo token: " + e.getMessage());
            }
        }
    }

    /**
     * Sección crítica distribuida: aquí el nodo, y SOLO este nodo en todo
     * el sistema, puede tocar el buffer compartido, porque es quien tiene
     * el token en este instante.
     */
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
                    + " buffer vacío y lleno de espacio, no hace nada esta vuelta.");
        }

        try {
            Thread.sleep(1000); // simula el tiempo de "trabajo" con el recurso
        } catch (InterruptedException ignored) {
        }
    }

    /**
     * Rol de CLIENTE: entrega el token al siguiente nodo del anillo.
     * Reintenta si el siguiente nodo aún no está disponible (útil al
     * arrancar el sistema, cuando no todos los nodos están listos todavía).
     */
    private void enviarToken(Token token) throws IOException {
        relojLogico++; // evento de envío
        token.relojLogico = relojLogico;

        boolean enviado = false;
        while (!enviado) {
            try (Socket socketSiguiente = new Socket(hostSiguiente, puertoSiguiente);
                 ObjectOutputStream salida = new ObjectOutputStream(socketSiguiente.getOutputStream())) {

                salida.writeObject(token);
                salida.flush();
                enviado = true;
                System.out.println("[Nodo " + miId + "] Token enviado -> " + hostSiguiente + ":" + puertoSiguiente);

            } catch (IOException e) {
                System.out.println("[Nodo " + miId + "] Siguiente nodo no disponible aún, reintentando en 1s...");
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException ignored) {
                }
            }
        }
    }

    public static void main(String[] args) {
        if (args.length < 4) {
            System.out.println("Uso:");
            System.out.println("  java Nodo <miId> <miPuerto> <hostSiguiente> <puertoSiguiente> [esGenerador] [capacidadBuffer]");
            System.out.println();
            System.out.println("Ejemplo de anillo con 3 nodos en la misma máquina:");
            System.out.println("  java Nodo 0 5000 localhost 5001 true 5");
            System.out.println("  java Nodo 1 5001 localhost 5002");
            System.out.println("  java Nodo 2 5002 localhost 5000");
            return;
        }

        int miId = Integer.parseInt(args[0]);
        int miPuerto = Integer.parseInt(args[1]);
        String hostSiguiente = args[2];
        int puertoSiguiente = Integer.parseInt(args[3]);
        boolean esGenerador = args.length > 4 && Boolean.parseBoolean(args[4]);
        int capacidadBuffer = args.length > 5 ? Integer.parseInt(args[5]) : 5;

        Nodo nodo = new Nodo(miId, miPuerto, hostSiguiente, puertoSiguiente);
        try {
            nodo.iniciar(esGenerador, capacidadBuffer);
        } catch (IOException e) {
            System.err.println("Error iniciando el nodo " + miId + ": " + e.getMessage());
        }
    }
}