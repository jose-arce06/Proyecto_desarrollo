
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Random;
import java.util.Timer;
import java.util.TimerTask;

public class DataSimulator {
    private Timer timer;
    private Random random = new Random();
    private TCPClient client;
    private RealTimeChart chart;

    public DataSimulator(TCPClient client, RealTimeChart chart) {
        this.client = client;
        this.chart = chart;
    }

    public void iniciar() {
        timer = new Timer();
        timer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                int x = random.nextInt(101);
                int y = random.nextInt(101);
                int z = random.nextInt(101);

                // Fecha y hora separadas
                String fecha = new SimpleDateFormat("yyyy-MM-dd").format(new Date());
                String hora = new SimpleDateFormat("HH:mm:ss").format(new Date());

                // Enviar al servidor
                client.enviarDato(fecha, hora, x, y, z);

                // Actualizar gráfica
                chart.agregarDato(x, y, z);
            }
        }, 0, 1000);
    }

    public void detener() {
        if (timer != null) {
            timer.cancel();
        }
    }
}
