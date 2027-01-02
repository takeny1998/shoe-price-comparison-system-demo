package demo;

import demo.common.messaging.CollectionMessages.ApprovalRequest;
import demo.common.messaging.CollectionMessages.ApprovalResponse;
import demo.common.messaging.CollectionMessages.ReplacementRequest;
import demo.common.messaging.MarketMessages.CancellationRequest;
import demo.common.messaging.MarketMessages.ConfirmRequest;
import demo.common.messaging.MarketMessages.ProfitFound;
import demo.common.messaging.MarketMessages.UpdateRequest;
import demo.common.messaging.MarketMessages.UpdateResponse;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** 서비스들이 실제로 주고받은 메시지를 보낸 쪽과 받는 쪽이 보이는 문장으로 옮긴다. */
final class MessageLog {
    private final List<String> lines = new ArrayList<>();

    /** 답과 취소 요청에는 가격이 없어, 반영을 요청할 때의 가격을 교체 번호로 찾는다. */
    private final Map<UUID, String> pricesByReplacementId = new HashMap<>();

    void record(Object payload) {
        switch (payload) {
            case ReplacementRequest request ->
                    add("수집", "교체", request.revision() > 1
                            ? won(request.price()) + "의 사이즈를 다시 식별했습니다"
                            : won(request.price()) + "을 새로 수집했습니다");
            case UpdateRequest request -> {
                pricesByReplacementId.put(request.replacementId(), won(request.price()));
                add("교체", "시장", won(request.price()) + "을 반영해 주세요");
            }
            case UpdateResponse response -> add("시장", "교체", switch (response.status()) {
                case "COMPLETED" -> "반영했습니다";
                case "CANCELLED" -> "취소했습니다";
                default -> "반영하지 못했습니다. " + String.join(" ", response.failures());
            });
            case ApprovalRequest request ->
                    add("교체", "수집", price(request.replacementId()) + "이 아직 최신인가요?");
            case ApprovalResponse response -> add("수집", "교체", response.status().equals("APPROVED")
                    ? "네, 최신입니다"
                    : "아니요. " + String.join(" ", response.failures()));
            case ConfirmRequest request ->
                    add("교체", "시장", price(request.replacementId()) + "으로 비교를 시작해 주세요");
            case CancellationRequest request ->
                    add("교체", "시장", price(request.replacementId()) + " 반영을 취소해 주세요");
            case ProfitFound profit ->
                    add("시장", "회원별 알림", won(profit.buyingPrice()) + "에 사서 "
                            + won(profit.sellingPrice()) + "에 팔 수 있습니다");
            default -> throw new IllegalArgumentException("보여 줄 수 없는 메시지입니다. " + payload.getClass());
        }
    }

    /** 지금까지 모은 문장을 돌려주고 비운다. */
    List<String> takeLines() {
        List<String> taken = List.copyOf(lines);
        lines.clear();
        return taken;
    }

    private void add(String from, String to, String text) {
        lines.add(from + " → " + to + "  " + text);
    }

    private String price(UUID replacementId) {
        return pricesByReplacementId.getOrDefault(replacementId, "이 가격");
    }

    private static String won(BigDecimal amount) {
        return String.format(Locale.KOREA, "%,d원", amount.longValueExact());
    }
}
