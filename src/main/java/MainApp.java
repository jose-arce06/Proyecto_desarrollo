
import com.formdev.flatlaf.FlatLightLaf;
import com.fazecast.jSerialComm.SerialPort;

import javax.swing.*;
import java.awt.*;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.Scanner;

public class MainApp extends JFrame {
    private DataSimulator simulator;
    private TCPClient client;
    private RealTimeChart chart;
    private JComboBox<String> puertoCombo;
    private Thread arduinoThread;
    private boolean leyendoArduino = false;

    public MainApp() {
        setTitle("Sistema de Monitoreo - Universidad de Sonora");
        setSize(900, 650);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        // Fuente Segoe UI
        UIManager.put("Label.font", new Font("Segoe UI", Font.PLAIN, 14));
        UIManager.put("Button.font", new Font("Segoe UI", Font.BOLD, 14));

        // Colores Unison
        Color azulUnison = new Color(0x00529e);
        Color doradoUnison = new Color(0xf8bb00);

        JTabbedPane tabs = new JTabbedPane();

        // Vista Inicio
        JPanel inicioPanel = new JPanel(new BorderLayout());
        inicioPanel.setBackground(Color.WHITE);

        ImageIcon logoIcon = new ImageIcon("C:\\Users\\Home\\OneDrive\\Documents\\Proyecto_desarrollo\\src\\main\\resources\\LOGO.png");
        Image logoImg = logoIcon.getImage().getScaledInstance(200, 200, Image.SCALE_SMOOTH);
        logoIcon = new ImageIcon(logoImg);

        JLabel logoLabel = new JLabel(logoIcon);
        logoLabel.setHorizontalAlignment(SwingConstants.CENTER);
        inicioPanel.add(logoLabel, BorderLayout.NORTH);

        JPanel textPanel = new JPanel(new GridLayout(2, 1));
        textPanel.setBackground(Color.WHITE);

        JLabel tituloLabel = new JLabel("Sistema de Monitoreo en Tiempo Real", SwingConstants.CENTER);
        tituloLabel.setFont(new Font("Segoe UI", Font.BOLD, 24));
        tituloLabel.setForeground(azulUnison);

        JLabel autorLabel = new JLabel("Autor: José Arce", SwingConstants.CENTER);
        autorLabel.setFont(new Font("Segoe UI", Font.PLAIN, 18));
        autorLabel.setForeground(doradoUnison);

        textPanel.add(tituloLabel);
        textPanel.add(autorLabel);
        inicioPanel.add(textPanel, BorderLayout.CENTER);

        JButton monitorBtn = crearBotonEstilizado("Monitor", azulUnison, doradoUnison);
        JButton historicoBtn = crearBotonEstilizado("Histórico", azulUnison, doradoUnison);

        JPanel botonesPanel = new JPanel();
        botonesPanel.setBackground(Color.WHITE);
        botonesPanel.add(monitorBtn);
        botonesPanel.add(historicoBtn);
        inicioPanel.add(botonesPanel, BorderLayout.SOUTH);

        // Vista Monitor
        chart = new RealTimeChart();
        chart.setPreferredSize(new Dimension(800, 500));
        JPanel monitorPanel = new JPanel(new BorderLayout());
        monitorPanel.add(chart, BorderLayout.CENTER);

        // Panel superior para selección de puerto COM
        JPanel puertoPanel = new JPanel();
        puertoPanel.add(new JLabel("Puerto COM:"));
        puertoCombo = new JComboBox<>();
        cargarPuertosCOM();
        puertoPanel.add(puertoCombo);

        monitorPanel.add(puertoPanel, BorderLayout.NORTH);

        // Botones para simulación y Arduino
        JButton iniciarSimBtn = crearBotonEstilizado("Iniciar Simulación", azulUnison, doradoUnison);
        JButton detenerSimBtn = crearBotonEstilizado("Detener Simulación", doradoUnison, azulUnison);
        JButton iniciarArduinoBtn = crearBotonEstilizado("Iniciar Arduino", azulUnison, doradoUnison);
        JButton detenerArduinoBtn = crearBotonEstilizado("Detener Arduino", doradoUnison, azulUnison);

        JPanel controlPanel = new JPanel();
        controlPanel.add(iniciarSimBtn);
        controlPanel.add(detenerSimBtn);
        controlPanel.add(iniciarArduinoBtn);
        controlPanel.add(detenerArduinoBtn);
        monitorPanel.add(controlPanel, BorderLayout.SOUTH);

        // Vista Histórico
        client = new TCPClient("localhost", 5000);
        HistoryPanel historyPanel = new HistoryPanel(client);

        tabs.addTab("Inicio", inicioPanel);
        tabs.addTab("Monitor", monitorPanel);
        tabs.addTab("Histórico", historyPanel);

        add(tabs);

        simulator = new DataSimulator(client, chart);

        // Acciones
        monitorBtn.addActionListener(e -> tabs.setSelectedIndex(1));
        historicoBtn.addActionListener(e -> tabs.setSelectedIndex(2));
        iniciarSimBtn.addActionListener(e -> simulator.iniciar());
        detenerSimBtn.addActionListener(e -> simulator.detener());
        iniciarArduinoBtn.addActionListener(e -> iniciarLecturaArduino());
        detenerArduinoBtn.addActionListener(e -> detenerLecturaArduino());
    }

    private void cargarPuertosCOM() {
        puertoCombo.removeAllItems();
        SerialPort[] ports = SerialPort.getCommPorts();
        for (SerialPort port : ports) {
            puertoCombo.addItem(port.getSystemPortName());
        }
    }



    private void iniciarLecturaArduino() {
        if (leyendoArduino) return;
        String puertoSeleccionado = (String) puertoCombo.getSelectedItem();
        if (puertoSeleccionado == null) {
            JOptionPane.showMessageDialog(this, "Seleccione un puerto COM.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        leyendoArduino = true;
        arduinoThread = new Thread(() -> {
            SerialPort puerto = SerialPort.getCommPort(puertoSeleccionado);
            puerto.setBaudRate(9600);
            puerto.setComPortTimeouts(SerialPort.TIMEOUT_READ_SEMI_BLOCKING, 1000, 0);

            if (!puerto.openPort()) {
                JOptionPane.showMessageDialog(this, "No se pudo abrir el puerto.", "Error", JOptionPane.ERROR_MESSAGE);
                leyendoArduino = false;
                return;
            }

            System.out.println("Conectado al Arduino en " + puertoSeleccionado);

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(puerto.getInputStream()))) {
                while (leyendoArduino) {
                    if (puerto.bytesAvailable() > 0) {
                        String linea = reader.readLine();
                        if (linea != null && !linea.trim().isEmpty()) {
                            System.out.println("Datos recibidos: " + linea);

                            // Procesar el formato "x:123,y:456,z:789"
                            String[] partes = linea.split(",");
                            if (partes.length == 3) {
                                try {
                                    int x = Integer.parseInt(partes[0].split(":")[1].trim());
                                    int y = Integer.parseInt(partes[1].split(":")[1].trim());
                                    int z = Integer.parseInt(partes[2].split(":")[1].trim());

                                    String fecha = new java.text.SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date());
                                    String hora = new java.text.SimpleDateFormat("HH:mm:ss").format(new java.util.Date());

                                    client.enviarDato(fecha, hora, x, y, z);
                                    chart.agregarDato(x, y, z);

                                    System.out.println("Datos procesados - X:" + x + " Y:" + y + " Z:" + z);
                                } catch (Exception ex) {
                                    System.err.println("Error procesando datos: " + ex.getMessage());
                                }
                            }
                        }
                    } else {
                        // Pequeña pausa si no hay datos disponibles
                        try {
                            Thread.sleep(100);
                        } catch (InterruptedException e) {
                            break;
                        }
                    }
                }
            } catch (IOException e) {
                if (leyendoArduino) {
                    System.err.println("Error en comunicación Arduino: " + e.getMessage());
                }
            } finally {
                puerto.closePort();
                System.out.println("Conexión Arduino cerrada");
            }
        });
        arduinoThread.start();
    }


    private void detenerLecturaArduino() {
        leyendoArduino = false;
        if (arduinoThread != null) {
            arduinoThread.interrupt();
        }
    }

    private JButton crearBotonEstilizado(String texto, Color fondo, Color borde) {
        JButton boton = new JButton(texto);
        boton.setBackground(fondo);
        boton.setForeground(Color.WHITE);
        boton.setFocusPainted(false);
        boton.setBorder(BorderFactory.createLineBorder(borde, 2, true));
        boton.setPreferredSize(new Dimension(180, 45));
        boton.setFont(new Font("Segoe UI", Font.BOLD, 16));
        return boton;
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(new FlatLightLaf());
        } catch (Exception ignored) {}

        new Thread(() -> new TCPServer().iniciarServidor(5000)).start();
        SwingUtilities.invokeLater(() -> new MainApp().setVisible(true));
    }
}
