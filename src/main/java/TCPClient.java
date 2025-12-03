import java.io.*;
import java.net.Socket;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.List;

public class TCPClient {
    private String host;
    private int puerto;
    private boolean debugMode = true;

    public TCPClient(String host, int puerto) {
        this.host = host;
        this.puerto = puerto;
    }

    public void setDebugMode(boolean debug) {
        this.debugMode = debug;
    }

    // Enviar datos al servidor
    public void enviarDato(String fecha, String hora, int x, int y, int z) {
        String original = "INSERT|" + fecha + "|" + hora + "|" + x + "|" + y + "|" + z;
        String encrypted = EncryptionUtil.encrypt(original);
        try (Socket socket = new Socket(host, puerto);
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {
            out.println(encrypted);
            if (debugMode) {
                System.out.println("[TCPClient] Datos enviados: " + original);
            }
        } catch (ConnectException e) {
            System.err.println("[TCPClient ERROR] No se pudo conectar al servidor en " + host + ":" + puerto);
            e.printStackTrace();
        } catch (IOException e) {
            System.err.println("[TCPClient ERROR] Error de E/S al enviar datos");
            e.printStackTrace();
        }
    }

    // Solicitar datos históricos al servidor
    public List<String[]> solicitarDatos(String fechaInicio, String fechaFin) {
        List<String[]> datos = new ArrayList<>();

        if (debugMode) {
            System.out.println("\n[TCPClient] === Iniciando consulta ===");
            System.out.println("[TCPClient] Fecha inicio: " + fechaInicio);
            System.out.println("[TCPClient] Fecha fin: " + fechaFin);
        }

        String original = "QUERY|" + fechaInicio + "|" + fechaFin;
        if (debugMode) {
            System.out.println("[TCPClient] Consulta original: " + original);
        }

        String encrypted = EncryptionUtil.encrypt(original);
        if (debugMode) {
            System.out.println("[TCPClient] Consulta encriptada: " + encrypted);
        }

        try (Socket socket = new Socket(host, puerto);
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

            if (debugMode) {
                System.out.println("[TCPClient] Conectado al servidor " + host + ":" + puerto);
            }

            // Enviar consulta
            out.println(encrypted);
            if (debugMode) {
                System.out.println("[TCPClient] Consulta enviada");
            }

            // Configurar timeout
            socket.setSoTimeout(15000);

            // Leer respuesta
            String respuestaEncriptada = in.readLine();

            if (debugMode) {
                System.out.println("[TCPClient] Respuesta encriptada recibida: " +
                        (respuestaEncriptada != null ?
                                "Longitud: " + respuestaEncriptada.length() : "null"));
            }

            if (respuestaEncriptada != null && !respuestaEncriptada.trim().isEmpty()) {
                String respuesta = EncryptionUtil.decrypt(respuestaEncriptada);

                if (debugMode) {
                    System.out.println("[TCPClient] Respuesta desencriptada: " + respuesta);
                }

                // Verificar si la respuesta es un mensaje de error
                if (respuesta.startsWith("ERROR:") || respuesta.trim().isEmpty() ||
                        respuesta.equals("null") || respuesta.equals("NULL")) {
                    if (debugMode) {
                        System.out.println("[TCPClient] Respuesta vacía o error: " + respuesta);
                    }
                    return datos;
                }

                // Procesar respuesta
                String[] registros = respuesta.split(";");
                if (debugMode) {
                    System.out.println("[TCPClient] Número de registros encontrados: " + registros.length);
                }

                for (int i = 0; i < registros.length; i++) {
                    String registro = registros[i].trim();
                    if (registro.isEmpty()) {
                        continue; // Saltar registros vacíos
                    }

                    String[] campos = registro.split(",");

                    if (debugMode && i < 3) { // Mostrar solo primeros 3 registros
                        System.out.println("[TCPClient] Registro " + i + " - Campos: " + campos.length +
                                " - Contenido: " + registro);
                    }

                    // Aceptar registros con al menos 4 campos
                    if (campos.length >= 4) {
                        datos.add(campos);
                    } else if (debugMode) {
                        System.err.println("[TCPClient WARN] Registro " + i +
                                " tiene formato incorrecto. Campos: " + campos.length);
                    }
                }
            } else {
                if (debugMode) {
                    System.out.println("[TCPClient] No se recibió respuesta del servidor");
                }
            }

        } catch (ConnectException e) {
            System.err.println("[TCPClient ERROR] No se pudo conectar al servidor en " + host + ":" + puerto);
            System.err.println("[TCPClient ERROR] Asegúrese de que el servidor esté ejecutándose");
        } catch (SocketTimeoutException e) {
            System.err.println("[TCPClient ERROR] Timeout al esperar respuesta del servidor (15 segundos)");
        } catch (IOException e) {
            System.err.println("[TCPClient ERROR] Error de E/S al solicitar datos");
            e.printStackTrace();
        } catch (Exception e) {
            System.err.println("[TCPClient ERROR] Error inesperado en solicitarDatos:");
            e.printStackTrace();
        }

        if (debugMode) {
            System.out.println("[TCPClient] Total de registros procesados: " + datos.size());
            System.out.println("[TCPClient] === Consulta finalizada ===\n");
        }

        return datos;
    }

    // Método para probar la conexión
    public boolean probarConexion() {
        try (Socket socket = new Socket(host, puerto)) {
            socket.setSoTimeout(5000);
            if (debugMode) {
                System.out.println("[TCPClient] Conexión exitosa a " + host + ":" + puerto);
            }
            return true;
        } catch (IOException e) {
            if (debugMode) {
                System.err.println("[TCPClient] No se pudo conectar a " + host + ":" + puerto);
            }
            return false;
        }
    }
}