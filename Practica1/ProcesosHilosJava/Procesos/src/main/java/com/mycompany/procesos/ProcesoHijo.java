/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.procesos;

/**
 *
 * @author nsofi
 */
public class ProcesoHijo {
    public static void main(String[] args) {
        // Obtenemos el PID de este mismo proceso (el hijo)
        long pidHijo = ProcessHandle.current().pid();

        // Leemos el PID del padre desde los argumentos recibidos
        String pidPadre = (args.length > 0) ? args[0] : "Desconocido";

        System.out.println("\n----------------------------------------");
        System.out.println("[PROCESO HIJO] ¡Hola desde el proceso hijo!");
        System.out.println("[PROCESO HIJO] Mi PID es: " + pidHijo);
        System.out.println("[PROCESO HIJO] El PID de mi Padre es: " + pidPadre);
        System.out.println("----------------------------------------\n");
    }
}
