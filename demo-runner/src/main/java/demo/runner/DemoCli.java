package demo.runner;

import java.io.PrintStream;

public final class DemoCli {
    private DemoCli() {}

    public static void main(String[] args) {
        int status = run(args, System.out, System.err);
        if (status != 0) {
            System.exit(status);
        }
    }

    static int run(String[] args, PrintStream out, PrintStream err) {
        if (args.length == 2 && args[0].equals("--case")) {
            switch (args[1]) {
                case "publication" -> DemoScenarios.publication(out);
                case "personalization" -> DemoScenarios.personalization(out);
                case "notification" -> DemoScenarios.notification(out);
                case "all" -> {
                    DemoScenarios.publication(out);
                    DemoScenarios.personalization(out);
                    DemoScenarios.notification(out);
                }
                default -> {
                    err.println("알 수 없는 시연입니다. publication, personalization, notification, all 중 하나를 지정하세요.");
                    return 2;
                }
            }
            return 0;
        }
        err.println("사용법  java -jar <실행 JAR> --case publication|personalization|notification|all");
        return 2;
    }
}
