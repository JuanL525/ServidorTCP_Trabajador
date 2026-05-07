package clases;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.concurrent.ConcurrentHashMap;

public class Servidor {
    // Diccionario para almacenar el estado actual del empleado en la jornada.
    // 0: Pendiente Ingreso, 1: Pendiente Salida Almuerzo, 2: Pendiente Entrada Almuerzo, 3: Pendiente Salida, 4: Jornada Completa
    private static ConcurrentHashMap<String, Integer> estadoEmpleados = new ConcurrentHashMap<>();

    public String getFecha() {
        Date fecha = new Date();
        DateFormat formato = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
        return formato.format(fecha);
    }

    public void servicio(int puerto) throws Exception {
        ServerSocket servidor = new ServerSocket(puerto);
        System.out.println("Servidor de control de asistencia corriendo en el puerto " + puerto);

        while (true) {
            Socket cliente = servidor.accept();
            InputStream in = cliente.getInputStream();
            OutputStream out = cliente.getOutputStream();

            DataInputStream dis = new DataInputStream(in);
            DataOutputStream dos = new DataOutputStream(out);

            String nombre = dis.readUTF();
            if (nombre.equals("x")) {
                cliente.close();
                break;
            }
            String tipoTimbre = dis.readUTF();

            String resultado = procesarTimbre(nombre, tipoTimbre);
            System.out.println("Petición procesada para: " + nombre);

            // Enviar respuesta al cliente
            dos.writeUTF(resultado);
            cliente.close();
        }
        servidor.close();
    }

    private String procesarTimbre(String nombre, String tipoTimbre) {
        int estadoActual = estadoEmpleados.getOrDefault(nombre, 0);
        int estadoSolicitado = mapearTipoTimbre(tipoTimbre);

        if (estadoActual == 4) {
            return "Error: " + nombre + " ya ha completado todos los timbres de hoy.";
        }
        if (estadoSolicitado == -1) {
            return "Error: Tipo de registro no reconocido.";
        }
        if (estadoSolicitado != estadoActual) {
            String esperado = obtenerNombreEstado(estadoActual);
            return "Validación fallida: El siguiente registro esperado es [" + esperado + "].";
        }

        // Registrar con éxito y avanzar al siguiente estado
        estadoEmpleados.put(nombre, estadoActual + 1);
        return "Éxito: " + tipoTimbre + " registrado a las " + getFecha();
    }

    private int mapearTipoTimbre(String tipo) {
        switch (tipo) {
            case "Hora de Ingreso": return 0;
            case "Salida al almuerzo": return 1;
            case "Entrada del almuerzo": return 2;
            case "Salida": return 3;
            default: return -1;
        }
    }

    private String obtenerNombreEstado(int estado) {
        switch (estado) {
            case 0: return "Hora de Ingreso";
            case 1: return "Salida al almuerzo";
            case 2: return "Entrada del almuerzo";
            case 3: return "Salida";
            default: return "Ninguno";
        }
    }
}