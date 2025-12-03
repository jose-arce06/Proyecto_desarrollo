import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.data.category.DefaultCategoryDataset;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.List;

public class HistoryPanel extends JPanel {
    private TCPClient client;
    private JTextField inicioDateField, finDateField;
    private JTextField inicioTimeField, finTimeField;
    private JPanel chartContainer;
    private JLabel statusLabel;

    public HistoryPanel(TCPClient client) {
        this.client = client;
        setLayout(new BorderLayout());

        // Panel de filtros
        JPanel filtros = crearPanelFiltros();
        add(filtros, BorderLayout.NORTH);

        // Contenedor para la gráfica
        chartContainer = new JPanel(new BorderLayout());
        add(chartContainer, BorderLayout.CENTER);

        // Etiqueta de estado
        statusLabel = new JLabel(" ");
        statusLabel.setHorizontalAlignment(SwingConstants.CENTER);
        add(statusLabel, BorderLayout.SOUTH);
    }

    private JPanel crearPanelFiltros() {
        JPanel filtros = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 10, 5, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Fecha y hora de inicio
        gbc.gridx = 0; gbc.gridy = 0;
        filtros.add(new JLabel("Inicio (yyyy-MM-dd):"), gbc);
        gbc.gridx = 1;
        inicioDateField = new JTextField(10);
        filtros.add(inicioDateField, gbc);
        gbc.gridx = 2;
        filtros.add(new JLabel("Hora (HH:mm:ss):"), gbc);
        gbc.gridx = 3;
        inicioTimeField = new JTextField(8);
        inicioTimeField.setText("00:00:00");
        filtros.add(inicioTimeField, gbc);

        // Fecha y hora de fin
        gbc.gridx = 0; gbc.gridy = 1;
        filtros.add(new JLabel("Fin (yyyy-MM-dd):"), gbc);
        gbc.gridx = 1;
        finDateField = new JTextField(10);
        filtros.add(finDateField, gbc);
        gbc.gridx = 2;
        filtros.add(new JLabel("Hora (HH:mm:ss):"), gbc);
        gbc.gridx = 3;
        finTimeField = new JTextField(8);
        finTimeField.setText("23:59:59");
        filtros.add(finTimeField, gbc);

        // Botón de búsqueda centrado
        gbc.gridx = 0; gbc.gridy = 2;
        gbc.gridwidth = 4;
        gbc.anchor = GridBagConstraints.CENTER;
        JButton buscarBtn = new JButton("Buscar");
        buscarBtn.setPreferredSize(new Dimension(120, 30));
        filtros.add(buscarBtn, gbc);

        // Acción del botón
        buscarBtn.addActionListener(this::buscarDatos);

        return filtros;
    }

    private void buscarDatos(ActionEvent e) {
        String inicioDate = inicioDateField.getText().trim();
        String inicioTime = inicioTimeField.getText().trim();
        String finDate = finDateField.getText().trim();
        String finTime = finTimeField.getText().trim();

        if (inicioDate.isEmpty() || finDate.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Ingrese al menos las fechas de inicio y fin.",
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Normalizar horas
        inicioTime = normalizarHora(inicioTime, true);
        finTime = normalizarHora(finTime, false);

        // Validar formato de hora
        if (!esFormatoHoraValido(inicioTime) || !esFormatoHoraValido(finTime)) {
            JOptionPane.showMessageDialog(this,
                    "Formato de hora inválido. Use HH:mm:ss",
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Asegurar formato correcto
        String inicioStr = inicioDate + " " + inicioTime;
        String finStr = finDate + " " + finTime;

        statusLabel.setText("Conectando al servidor...");
        chartContainer.removeAll();
        chartContainer.add(new JLabel("Cargando datos...", SwingConstants.CENTER), BorderLayout.CENTER);
        chartContainer.revalidate();
        chartContainer.repaint();

        new Thread(() -> {
            try {
                List<String[]> datos = client.solicitarDatos(inicioStr, finStr);

                SwingUtilities.invokeLater(() -> {
                    if (datos == null) {
                        statusLabel.setText("Error: No se pudo conectar al servidor");
                        mostrarMensajeError("No se recibió respuesta del servidor");
                        return;
                    }

                    if (datos.isEmpty()) {
                        statusLabel.setText("No se encontraron datos");
                        mostrarMensajeSinDatos();
                        return;
                    }

                    procesarYMostrarDatos(datos, inicioStr, finStr);
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    statusLabel.setText("Error: " + ex.getMessage());
                    mostrarMensajeError(ex.getMessage());
                });
            }
        }).start();
    }

    private void procesarYMostrarDatos(List<String[]> datos, String inicioStr, String finStr) {
        try {
            DefaultCategoryDataset dataset = new DefaultCategoryDataset();
            int registrosProcesados = 0;

            for (String[] fila : datos) {
                if (fila.length >= 4) {
                    try {
                        String timestamp = fila[0];
                        int x = Integer.parseInt(fila[1]);
                        int y = Integer.parseInt(fila[2]);
                        int z = Integer.parseInt(fila[3]);

                        dataset.addValue(x, "X", timestamp);
                        dataset.addValue(y, "Y", timestamp);
                        dataset.addValue(z, "Z", timestamp);
                        registrosProcesados++;
                    } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
                        // Ignorar registros con formato incorrecto
                        continue;
                    }
                }
            }

            if (registrosProcesados == 0) {
                statusLabel.setText("No se pudieron procesar los datos");
                mostrarMensajeError("Formato de datos incorrecto");
                return;
            }

            JFreeChart chart = ChartFactory.createLineChart(
                    "Histórico: " + inicioStr + " a " + finStr,
                    "Tiempo",
                    "Valor",
                    dataset
            );

            chartContainer.removeAll();
            ChartPanel chartPanel = new ChartPanel(chart);
            chartPanel.setPreferredSize(new Dimension(800, 400));
            chartContainer.add(chartPanel, BorderLayout.CENTER);
            chartContainer.revalidate();
            chartContainer.repaint();

            statusLabel.setText("Datos cargados: " + registrosProcesados + " registros");

        } catch (Exception e) {
            statusLabel.setText("Error al crear gráfico");
            mostrarMensajeError(e.getMessage());
        }
    }

    private void mostrarMensajeSinDatos() {
        chartContainer.removeAll();
        chartContainer.add(new JLabel(
                "<html><div style='text-align: center; padding: 20px;'>" +
                        "<h3>No hay datos disponibles</h3>" +
                        "<p>No se encontraron registros para el rango seleccionado.</p>" +
                        "<p>Intente con un rango de fechas diferente.</p>" +
                        "</div></html>",
                SwingConstants.CENTER), BorderLayout.CENTER);
        chartContainer.revalidate();
        chartContainer.repaint();
    }

    private void mostrarMensajeError(String mensaje) {
        chartContainer.removeAll();
        chartContainer.add(new JLabel(
                "<html><div style='text-align: center; padding: 20px; color: red;'>" +
                        "<h3>Error al cargar datos</h3>" +
                        "<p>" + mensaje + "</p>" +
                        "</div></html>",
                SwingConstants.CENTER), BorderLayout.CENTER);
        chartContainer.revalidate();
        chartContainer.repaint();
    }

    private String normalizarHora(String hora, boolean esInicio) {
        hora = hora.trim();
        if (hora.isEmpty()) {
            return esInicio ? "00:00:00" : "23:59:59";
        }

        // Convertir HHmmss a HH:mm:ss
        if (hora.length() == 6 && hora.matches("\\d{6}")) {
            return hora.substring(0, 2) + ":" + hora.substring(2, 4) + ":" + hora.substring(4, 6);
        }

        return hora;
    }

    private boolean esFormatoHoraValido(String hora) {
        return hora.matches("^([01]?[0-9]|2[0-3]):[0-5][0-9]:[0-5][0-9]$");
    }
}