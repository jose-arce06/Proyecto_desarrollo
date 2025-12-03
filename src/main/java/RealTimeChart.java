import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.data.time.Second;
import org.jfree.data.time.TimeSeries;
import org.jfree.data.time.TimeSeriesCollection;

import javax.swing.*;
import java.awt.*;

public class RealTimeChart extends JPanel {
    private TimeSeries seriesX = new TimeSeries("X");
    private TimeSeries seriesY = new TimeSeries("Y");
    private TimeSeries seriesZ = new TimeSeries("Z");

    public RealTimeChart() {
        TimeSeriesCollection dataset = new TimeSeriesCollection();
        dataset.addSeries(seriesX);
        dataset.addSeries(seriesY);
        dataset.addSeries(seriesZ);

        JFreeChart chart = ChartFactory.createTimeSeriesChart(
                "Datos en Tiempo Real",
                "Tiempo",
                "Valor",
                dataset,
                true, true, false);

        ChartPanel chartPanel = new ChartPanel(chart);
        setLayout(new BorderLayout());
        add(chartPanel, BorderLayout.CENTER);
    }

    public void agregarDato(int x, int y, int z) {
        Second ahora = new Second();
        seriesX.addOrUpdate(ahora, x);
        seriesY.addOrUpdate(ahora, y);
        seriesZ.addOrUpdate(ahora, z);
    }
}
