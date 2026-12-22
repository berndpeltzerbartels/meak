import dev.meak.boot.MeakBootApplication;
import dev.meak.boot.MeakBootRunner;
import dev.meak.context.Inject;
import dev.meak.context.Scheduled;

@MeakBootApplication
class Application {
    @Inject ExamplePage page;
    @Scheduled(at = "*:15")
    void hourly() {}

    @Scheduled(cron = "0 0 9 * * MON-FRI", zone = "Europe/Berlin")
    void workdays() {}

    public static void main(String[] args) {
        MeakBootRunner.run(Application.class, args);
    }
}
