import dev.meak.boot.MeakBootApplication;
import dev.meak.boot.MeakBootRunner;
import dev.meak.context.Inject;

@MeakBootApplication
class Application {
    @Inject ExamplePage page;
    public static void main(String[] args) {
        MeakBootRunner.run(Application.class, args);
    }
}
