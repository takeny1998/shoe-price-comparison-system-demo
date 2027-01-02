import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;
import java.util.concurrent.TimeUnit;

// java Demo.java는 상황을 고르는 메뉴를 열고, java Demo.java cases는 일곱 상황을 차례로 실행한다.
class Demo {
    private static final int LAST = 7;
    private static final Scanner input = new Scanner(System.in);
    private static boolean built;

    public static void main(String[] args) throws Exception {
        if (Runtime.version().feature() < 21) {
            System.err.println("JDK 21 이상으로 실행해 주세요.");
            System.exit(1);
        }
        if (args.length > 0) {
            run(Arrays.asList(args));
            return;
        }
        int next = 1;
        while (true) {
            String choice = choose(next);
            if (choice.equals("0")) {
                return;
            }
            if (!choice.matches("[1-" + LAST + "]")) {
                System.out.println("0부터 " + LAST + "까지의 번호를 입력하세요.");
                continue;
            }
            System.out.println();
            run(List.of(choice));
            next = Integer.parseInt(choice) % LAST + 1;
        }
    }

    private static String choose(int next) {
        System.out.print(
                """

                ── 상황을 고르세요 ──
                1  한쪽 가격만 바뀌었을 때
                2  반영하는 사이 새 가격이 왔을 때
                3  사이즈를 잘못 식별했을 때
                4  같은 상품을 여러 회원이 볼 때
                5  계산을 기다리는 사이 설정을 바꿨을 때
                6  한 회원의 저장이 실패했을 때
                7  알림 전송이 실패했을 때
                0  종료
                """);
        System.out.printf("번호 [%d] > ", next);
        if (!input.hasNextLine()) {
            return "0";
        }
        String choice = input.nextLine().strip();
        return choice.isEmpty() ? String.valueOf(next) : choice;
    }

    private static void run(List<String> arguments) throws IOException, InterruptedException {
        if (!built) {
            built = true;
            String name = "통합 데모";
            System.out.printf("%s 준비 중 · 첫 실행에는 Maven과 의존성을 내려받습니다.%n", name);
            ArrayList<String> build = new ArrayList<>(java.io.File.separatorChar == '\\'
                    ? List.of("cmd", "/c", "mvnw.cmd") : List.of("sh", "mvnw"));
            build.addAll(List.of("-q", "-B", "-ntp", "-pl", "demo", "-am",
                    "clean", "package", "-Dmaven.test.skip=true"));
            ProcessBuilder builder = new ProcessBuilder(build);
            builder.environment().put("JAVA_HOME", System.getProperty("java.home"));
            long started = System.nanoTime();
            Process process = builder.inheritIO().start();
            while (!process.waitFor(15, TimeUnit.SECONDS)) {
                long seconds = TimeUnit.NANOSECONDS.toSeconds(System.nanoTime() - started);
                System.out.printf("%s 빌드 대기 %d초 · 준비가 끝나면 자동으로 실행합니다.%n", name, seconds);
            }
            int exit = process.exitValue();
            if (exit != 0) {
                System.err.printf("%s 빌드 실패 · 위 오류를 확인하세요. 다운로드 오류라면 인터넷 연결을 확인하세요.%n", name);
                System.err.println("문제를 해결한 뒤 같은 명령을 다시 실행하세요.");
                System.exit(exit);
            }
        }
        ArrayList<String> command =
                new ArrayList<>(
                        List.of(
                                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                                "-Djava.util.logging.config.file=docs/demo-logging.properties",
                                "-jar",
                                "demo/target/demo.jar"));
        command.addAll(arguments);
        int exit = new ProcessBuilder(command).inheritIO().start().waitFor();
        if (exit != 0) System.exit(exit);
    }
}
