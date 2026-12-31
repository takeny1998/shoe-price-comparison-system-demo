import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;
import java.util.concurrent.TimeUnit;

// java Demo.java cases로 두 사례를 실행한다. java Demo.java는 기존 실험 메뉴를 연다.
class Demo {
    private static final Scanner input = new Scanner(System.in);
    private static boolean built;

    public static void main(String[] args) throws Exception {
        if (Runtime.version().feature() < 21) {
            System.err.println("JDK 21 이상으로 실행해 주세요.");
            System.exit(1);
        }
        if (args.length == 1 && args[0].equals("tour")) {
            System.out.println("1/4  구매가가 10만 원에서 12만 원으로 바뀐 뒤 첫 번째 요청을 취소합니다.");
            run(List.of("late", "100000", "120000", "150000"));
            System.out.println("\n2/4  같은 두 가격을 수집하고, 이번에는 두 번째 요청을 취소합니다.");
            run(List.of("restore", "100000", "120000", "150000"));
            System.out.println("\n3/4  A만 5천 원 할인받습니다. 최소 수익은 A가 5만 원, B가 6만 원입니다.");
            run(List.of("member", "5000", "60000", "0", "0"));
            System.out.println("\n4/4  A가 견적을 기다리며 할인을 없애고 최소 수익을 6만 원으로 올립니다.");
            run(List.of("member", "5000", "60000", "0", "3"));
            return;
        }
        String choice;
        if (args.length == 0) {
            System.out.println("시장별 가격 갱신 · 판매가 15만 원을 한 번 수집하고 구매가만 변경합니다.");
            run(List.of("history", "100000", "120000", "150000"));
            choice = chooseExperiment();
        } else if (args.length == 1 && args[0].matches("[0-9]+")) {
            choice = args[0];
        } else {
            run(Arrays.asList(args));
            return;
        }
        while (!choice.equals("0")) {
            runExperiment(choice);
            choice = chooseExperiment();
        }
    }

    private static String chooseExperiment() {
        System.out.print(
                """

                ── 다시 실험하기 · 매번 새 데이터로 시작합니다 ──
                가격 도착   5 구매가 먼저    8 판매가 먼저    6 구매가 만료
                가격 변경   9 구매시장 추가  11 같은 시장의 구매가 변경과 이력
                승인 순서   2 순서대로       1 첫 승인 지연   3 이전 가격 복원
                260 → 265   4 정정 후 판매가 도착    12 정정 전 판매가 도착
                회원 알림   7 회원 설정 변경         10 차액부터 회원별 알림까지

                Enter  새 구매가만 바꾸기 (처음 10만 원 · 판매 15만 원)    0 종료
                번호를 고르세요 >\s\
                """);
        return input.hasNextLine() ? input.nextLine().strip() : "0";
    }

    private static void runExperiment(String choice) throws IOException, InterruptedException {
        if (choice.isEmpty()) {
            String next = ask("새 구매가 (원)", "160000", Input.PRICE);
            run(List.of("history", "100000", next, "150000"));
            return;
        }
        if (choice.equals("10")) {
            System.out.println("최대 할인으로 후보를 고르고 회원별로 수익을 다시 계산합니다. Enter는 기본값입니다.");
            String buying = ask("구매 기준가", "110000", Input.PRICE);
            String selling = ask("판매가", "155000", Input.PRICE);
            System.out.println();
            run(List.of("integrated", buying, selling));
            return;
        }
        String mode;
        switch (choice) {
            case "1" -> mode = "late";
            case "2" -> mode = "order";
            case "3" -> mode = "restore";
            case "4" -> mode = "resize";
            case "5" -> mode = "price";
            case "6" -> mode = "expired";
            case "7" -> mode = "member";
            case "8" -> mode = "sale-first";
            case "9" -> mode = "markets";
            case "11" -> mode = "history";
            case "12" -> mode = "sale-before-resize";
            default -> {
                System.out.println("0부터 12까지 메뉴 번호를 입력하세요.");
                return;
            }
        }
        System.out.println("Enter를 누르면 대괄호 안의 값을 사용합니다. 금액은 원 단위입니다.");
        ArrayList<String> command = new ArrayList<>(List.of(mode));
        if (mode.equals("member")) {
            command.add(ask("회원 A 할인", "5000", Input.AMOUNT));
            command.add(ask("회원 B 최소 수익", "60000", Input.AMOUNT));
            command.add(ask("회원 C 구독 (1 켜기 / 0 끄기)", "0", Input.SUBSCRIPTION));
            command.add(
                    ask(
                            "회원 A 상황 (0 정상 / 1 첫 전달 실패 / 2 구독 해제 / 3 할인과 최소 수익 변경)",
                            "0",
                            Input.SCENARIO));
        } else {
            command.add(ask("구매가", "100000", Input.PRICE));
            if (mode.equals("markets")) {
                command.add(ask("추가 시장 구매가", "120000", Input.PRICE));
            } else if (mode.equals("history")) {
                command.add(ask("판매가 도착 후 다시 수집한 구매가", "160000", Input.PRICE));
            } else if (mode.equals("late") || mode.equals("order") || mode.equals("restore")) {
                command.add(ask("새 구매가", "120000", Input.PRICE));
            }
            command.add(ask("판매가", "150000", Input.PRICE));
        }
        run(command);
    }

    private enum Input {
        PRICE("[1-9][0-9]{0,8}", "1원부터 999999999원까지 쉼표 없이 입력하세요. 예) 100000"),
        AMOUNT("[0-9]{1,9}", "0원을 포함해 9자리 이내로 입력하세요. 예) 5000"),
        SUBSCRIPTION("[01]", "구독하려면 1, 구독하지 않으려면 0을 입력하세요."),
        SCENARIO("[0123]", "정상은 0, 첫 전달 실패는 1, 구독 해제는 2, 설정 변경은 3을 입력하세요.");

        private final String format;
        private final String hint;

        Input(String format, String hint) {
            this.format = format;
            this.hint = hint;
        }
    }

    private static String ask(String label, String fallback, Input expected) {
        while (true) {
            System.out.printf("%s [%s] > ", label, fallback);
            if (!input.hasNextLine()) System.exit(0);
            String value = input.nextLine().strip();
            if (value.isEmpty()) return fallback;
            if (value.matches(expected.format)) return value;
            System.out.println(expected.hint);
        }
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
                System.err.println("문제를 해결한 뒤 같은 명령을 다시 실행하세요. 메뉴로 시작하려면 java Demo.java");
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
