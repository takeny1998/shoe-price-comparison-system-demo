package demo;

import demo.asis.SingleFlow;
import demo.collection.domain.exception.CollectionDomainException;
import demo.common.domain.valueobject.TradeType;
import demo.notification.domain.valueobject.PurchaseOffer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

final class NotebookCommands implements AutoCloseable {
    private static final ObjectMapper JSON = new ObjectMapper();
    private Optional<Notebook> session = Optional.empty();

    static void run(InputStream input, PrintStream output) throws IOException {
        try (NotebookCommands commands = new NotebookCommands();
                BufferedReader lines =
                        new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String line;
            while ((line = lines.readLine()) != null) {
                output.println(commands.reply(line));
                output.flush();
            }
        }
    }

    String reply(String line) throws JsonProcessingException {
        JsonNode input;
        try {
            input = JSON.readTree(line);
        } catch (JsonProcessingException invalid) {
            return JSON.writeValueAsString(Map.of("error", "JSON 요청을 확인하세요."));
        }
        if (input == null || !input.isObject()) {
            return JSON.writeValueAsString(Map.of("error", "요청 객체가 필요합니다."));
        }
        Object result;
        try {
            result = execute(input);
        } catch (IllegalArgumentException | IllegalStateException | CollectionDomainException rejected) {
            return JSON.writeValueAsString(Map.of("error", String.valueOf(rejected.getMessage())));
        }
        return JSON.writeValueAsString(Map.of("result", result));
    }

    private Object execute(JsonNode input) {
        String action = input.path("action").asText();
        if (action.equals("reset")) {
            boolean failFirst = input.has("failFirst") && flag(input, "failFirst");
            Notebook next = new Notebook(failFirst);
            session.ifPresent(Notebook::close);
            session = Optional.of(next);
            return Map.of("size", 260, "failFirst", failFirst);
        }
        if (action.equals("asIsFlow")) {
            return SingleFlow.run(
                    count(input, "products"), count(input, "callsPerMinute"), count(input, "identificationChangedAt"));
        }
        Notebook notebook =
                session.orElseThrow(() -> new IllegalStateException("먼저 reset 셀을 실행하세요."));
        return switch (action) {
            case "sell" -> sell(notebook, input);
            case "buy", "hold" -> {
                JsonNode discounts = input.path("discounts");
                if (!discounts.isMissingNode() && !discounts.isArray()) {
                    throw new IllegalArgumentException("discounts는 할인액 목록이어야 합니다.");
                }
                List<Long> amounts = new ArrayList<>();
                for (JsonNode value : discounts) {
                    if (!value.isIntegralNumber() || !value.canConvertToLong()) {
                        throw new IllegalArgumentException("할인액은 원 단위 정수여야 합니다.");
                    }
                    amounts.add(value.longValue());
                }
                PurchaseOffer offer = new PurchaseOffer(won(input, "price", 1), amounts);
                yield notebook.buy(offer, action.equals("hold"));
            }
            case "correct" ->
                    notebook.correctSize(UUID.fromString(input.path("collectionId").asText()));
            case "resume" -> notebook.resume();
            case "messages" -> notebook.messages();
            case "request" -> notebook.request();
            case "settings" ->
                    notebook.settings(
                            member(input),
                            won(input, "discount", 0),
                            won(input, "minimum", 0),
                            flag(input, "subscribed"));
            case "evaluate" -> notebook.evaluate();
            case "failReservation" -> notebook.failReservation(member(input));
            case "progress" -> notebook.progress();
            case "deliver" -> notebook.deliver();
            case "asIsBuy" -> notebook.uncheckedPrices().buy(size(input), won(input, "price", 1));
            case "asIsHold" -> {
                notebook.uncheckedPrices().hold(size(input), won(input, "price", 1));
                yield Map.of();
            }
            case "asIsResume" -> notebook.uncheckedPrices().resume(size(input));
            case "asIsSell" -> notebook.uncheckedPrices().sell(size(input), won(input, "price", 1));
            case "asIsCorrect" -> notebook.uncheckedPrices().correct(260, 265);
            case "asIsReadMembers" -> notebook.readTogether();
            case "asIsEvaluate" -> notebook.evaluateTogether();
            case "asIsFailReservation" -> notebook.failTogether(member(input));
            case "asIsEveryMember" -> notebook.calculateEveryMember();
            case "asIsDeliver" -> notebook.deliverUnsaved(count(input, "attempts"));
            default -> throw new IllegalArgumentException("등록되지 않은 명령입니다.");
        };
    }

    private static Notebook.PriceChange sell(Notebook notebook, JsonNode input) {
        long price = won(input, "price", 1);
        return size(input) == 260
                ? notebook.observe(TradeType.SELLING, price, false)
                : notebook.sellCorrectedSize(price);
    }

    private static int size(JsonNode input) {
        int size = input.path("size").asInt(260);
        if (size != 260 && size != 265) {
            throw new IllegalArgumentException("사이즈는 260이나 265로 입력하세요.");
        }
        return size;
    }

    private static String member(JsonNode input) {
        String member = input.path("member").asText("A");
        if (!member.equals("A") && !member.equals("B")) {
            throw new IllegalArgumentException("회원은 A나 B로 입력하세요.");
        }
        return member;
    }

    private static boolean flag(JsonNode input, String key) {
        JsonNode field = input.path(key);
        if (!field.isBoolean()) throw new IllegalArgumentException(key + " 값은 참 또는 거짓이어야 합니다.");
        return field.booleanValue();
    }

    private static int count(JsonNode input, String key) {
        JsonNode field = input.path(key);
        if (!field.isIntegralNumber() || !field.canConvertToInt() || field.intValue() < 1 || field.intValue() > 10_000) {
            throw new IllegalArgumentException(key + " 값은 1부터 10,000까지 정수로 입력하세요.");
        }
        return field.intValue();
    }

    private static long won(JsonNode input, String key, int min) {
        JsonNode field = input.path(key);
        if (!field.isIntegralNumber()
                || !field.canConvertToInt()
                || field.intValue() < min
                || field.intValue() > 999999999) {
            throw new IllegalArgumentException(
                    key + " 값은 " + min + "원부터 999,999,999원까지 정수로 입력하세요.");
        }
        return field.longValue();
    }

    @Override
    public void close() {
        session.ifPresent(Notebook::close);
    }
}
