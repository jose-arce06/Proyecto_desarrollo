import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;

public class TCPServer {
    private DatabaseManager dbManager = new DatabaseManager();
    private boolean debugMode = true;

    public void iniciarServidor(int puerto) {
        try (ServerSocket serverSocket = new ServerSocket(puerto)) {
            System.out.println("[Servidor] Servidor escuchando en puerto " + puerto);
            while (true) {
                Socket socket = serverSocket.accept();
                new Thread(() -> manejarCliente(socket)).start();
            }
        } catch (IOException e) {
            System.err.println("[Servidor ERROR] Error al iniciar servidor: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void manejarCliente(Socket socket) {
        String clienteInfo = socket.getInetAddress().getHostAddress() + ":" + socket.getPort();

        try (BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {

            String linea;
            while ((linea = in.readLine()) != null) {
                String decrypted = EncryptionUtil.decrypt(linea);

                if (debugMode) {
                    System.out.println("[Servidor] Cliente " + clienteInfo + " - Comando recibido: " + decrypted);
                }

                // Diferenciar tipo de mensaje
                if (decrypted.startsWith("INSERT")) {
                    procesarInsert(decrypted);
                } else if (decrypted.startsWith("QUERY")) {
                    procesarQuery(decrypted, out);
                } else {
                    System.err.println("[Servidor ERROR] Comando desconocido: " + decrypted);
                }
            }
        } catch (IOException e) {
            if (debugMode) {
                System.out.println("[Servidor] Cliente " + clienteInfo + " desconectado");
            }
        } catch (Exception e) {
            System.err.println("[Servidor ERROR] Error con cliente " + clienteInfo + ": " + e.getMessage());
        }
    }

    private void procesarInsert(String decrypted) {
        // Formato: INSERT|fecha|hora|x|y|z
        String[] partes = decrypted.split("\\|");
        if (partes.length == 6) {
            try {
                String fecha = partes[1];
                String hora = partes[2];
                int x = Integer.parseInt(partes[3]);
                int y = Integer.parseInt(partes[4]);
                int z = Integer.parseInt(partes[5]);
                dbManager.insertarDato(fecha, hora, x, y, z);
                if (debugMode) {
                    System.out.println("[Servidor] Dato insertado: " + fecha + " " + hora +
                            " - X:" + x + " Y:" + y + " Z:" + z);
                }
            } catch (NumberFormatException e) {
                System.err.println("[Servidor ERROR] Formato numérico incorrecto en INSERT: " + decrypted);
            }
        } else {
            System.err.println("[Servidor ERROR] Formato INSERT incorrecto: " + decrypted);
        }
    }

    private void procesarQuery(String decrypted, PrintWriter out) {
        // Formato: QUERY|fechaInicio|fechaFin
        String[] partes = decrypted.split("\\|");
        if (partes.length == 3) {
            String fechaInicio = partes[1].trim();
            String fechaFin = partes[2].trim();

            if (debugMode) {
                System.out.println("[Servidor] Consulta atendida: QUERY | " + fechaInicio + " | " + fechaFin);
            }

            List<String[]> datos = dbManager.obtenerDatosPorRango(fechaInicio, fechaFin);
            StringBuilder respuesta = new StringBuilder();

            for (String[] fila : datos) {
                respuesta.append(String.join(",", fila)).append(";");
            }

            // Si no hay datos, enviar cadena vacía
            String respuestaStr = respuesta.toString();
            if (debugMode) {
                System.out.println("[Servidor] Respuesta preparada: " +
                        (respuestaStr.isEmpty() ? "SIN DATOS" : respuestaStr.length() + " caracteres"));
            }

            String encryptedResponse = EncryptionUtil.encrypt(respuestaStr);
            out.println(encryptedResponse);

        } else {
            System.err.println("[Servidor ERROR] Formato QUERY incorrecto: " + decrypted);
            out.println(EncryptionUtil.encrypt("ERROR: Formato de consulta incorrecto"));
        }
    }
}