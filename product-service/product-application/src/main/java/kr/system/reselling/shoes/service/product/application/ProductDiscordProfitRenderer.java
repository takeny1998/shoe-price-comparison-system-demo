package kr.system.reselling.shoes.service.product.application;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import kr.system.reselling.shoes.domain.valueobject.BenefitType;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.ProductApplicationService;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.ProductApplicationService.BenefitResult;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.ProductApplicationService.DiscordProductTarget;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.metadata.OptionMetadataCandidate;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.metadata.ProductMetadata;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.net.URI;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Component
@RequiredArgsConstructor
public class ProductDiscordProfitRenderer {

    private static final int MAX_CONTENT_LENGTH = 2000;

    private final MessageSource messageSource;

    public InteractionResponse render(
            final ProductApplicationService.@NonNull DiscordProfitDetail detail,
            final @NonNull String customId) {
        final ProductApplicationService.ProfitCalculationFindResult calculation = detail.calculation();
        final DiscordProductTarget buying = detail.buyingProduct();
        final DiscordProductTarget selling = detail.sellingProduct();
        final List<ProductMetadata> metadata = detail.productMetadata();
        final List<OptionMetadataCandidate> options = detail.sellingOptionCandidates();
        final List<OptionMetadataCandidate> eligible =
                "POIZON".equals(selling.marketId().marketCode())
                        ? options.stream()
                                .filter(option -> isSafeHttpsUrl(option.detailUrl()))
                                .sorted(Comparator.comparing(
                                        OptionMetadataCandidate::observationOptionId))
                                .toList()
                        : List.of();
        final List<String> sizeTexts = options.stream()
                .map(OptionMetadataCandidate::sizeText)
                .filter(text -> text != null && !text.isBlank())
                .distinct()
                .sorted()
                .toList();

        final String content = detailedContent(
                calculation, buying, selling, metadata, eligible, sizeTexts);
        final String imageUrl = imageUrl(buying, selling, metadata);
        final List<DiscordEmbed> embeds = imageUrl == null
                ? List.of()
                : List.of(new DiscordEmbed(null, null, new DiscordEmbedImage(imageUrl)));
        final List<DiscordActionRow> components = List.of(new DiscordActionRow(1, List.of(
                new DiscordButton(2, 2, "상세 다시 보기", customId))));
        return new InteractionResponse(7, new InteractionResponseData(
                content, embeds, components, new AllowedMentions(List.of()), null));
    }

    private String detailedContent(
            final ProductApplicationService.@NonNull ProfitCalculationFindResult calculation,
            final @NonNull DiscordProductTarget buying,
            final @NonNull DiscordProductTarget selling,
            final @NonNull List<ProductMetadata> metadata,
            final @NonNull List<OptionMetadataCandidate> bidOptions,
            final @NonNull List<String> sizeTexts) {
        final List<String> bidUrls = "POIZON".equals(selling.marketId().marketCode())
                ? bidOptions.stream()
                        .map(OptionMetadataCandidate::detailUrl)
                        .toList()
                : List.of();
        final int minimumBidLength = minimumBidBlockLength(bidUrls, calculation.sellingPrice());
        final int reservedBaseLimit = minimumBidLength > 0
                && minimumBidLength < MAX_CONTENT_LENGTH
                ? MAX_CONTENT_LENGTH - minimumBidLength
                : MAX_CONTENT_LENGTH;
        String content = baseContent(
                calculation, buying, selling, metadata, sizeTexts, reservedBaseLimit);
        final int protectedBidLength = minimumBidLength > 0
                && content.length() + minimumBidLength <= MAX_CONTENT_LENGTH
                ? minimumBidLength
                : 0;
        final String purchaseUrl = purchaseUrl(buying, metadata);
        if (purchaseUrl != null) {
            final String purchaseLink = "\n[무신사 상품 보기](<%s>)".formatted(purchaseUrl);
            if (content.length() + purchaseLink.length() + protectedBidLength
                    <= MAX_CONTENT_LENGTH) {
                content += purchaseLink;
            }
        }
        if (!bidUrls.isEmpty()) {
            content = appendBidLinks(content, bidUrls, calculation.sellingPrice());
        }
        return content;
    }

    private String baseContent(
            final ProductApplicationService.@NonNull ProfitCalculationFindResult calculation,
            final @NonNull DiscordProductTarget buying,
            final @NonNull DiscordProductTarget selling,
            final @NonNull List<ProductMetadata> metadata,
            final @NonNull List<String> sizeTexts,
            final int reservedBaseLimit) {
        final List<BenefitResult> shown = new ArrayList<>(calculation.benefits());
        int nameLimit = Integer.MAX_VALUE;
        int sizeLimit = Integer.MAX_VALUE;
        String content = composeBase(
                calculation, buying, selling, metadata, sizeTexts,
                shown, nameLimit, sizeLimit);
        while (content.length() > reservedBaseLimit && !shown.isEmpty()) {
            shown.remove(shown.size() - 1);
            content = composeBase(
                    calculation, buying, selling, metadata, sizeTexts,
                    shown, nameLimit, sizeLimit);
        }
        nameLimit = 256;
        sizeLimit = 768;
        while (content.length() > reservedBaseLimit
                && (nameLimit > 16 || sizeLimit > 64)) {
            nameLimit = Math.max(16, nameLimit / 2);
            sizeLimit = Math.max(64, sizeLimit / 2);
            content = composeBase(
                    calculation, buying, selling, metadata, sizeTexts,
                    shown, nameLimit, sizeLimit);
        }
        return content;
    }

    private String composeBase(
            final ProductApplicationService.@NonNull ProfitCalculationFindResult calculation,
            final @NonNull DiscordProductTarget buying,
            final @NonNull DiscordProductTarget selling,
            final @NonNull List<ProductMetadata> metadata,
            final @NonNull List<String> sizeTexts,
            final @NonNull List<BenefitResult> shown,
            final int nameLimit,
            final int sizeLimit) {
        final List<BenefitResult> all = calculation.benefits();
        final BigDecimal discountTotal = all.stream()
                .filter(b -> isCashDiscount(b.type()))
                .map(BenefitResult::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        final BigDecimal earningTotal = all.stream()
                .filter(b -> !isCashDiscount(b.type()))
                .map(BenefitResult::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        final String line = "──────────────────────\n";
        final String fence = "```\n";
        final StringBuilder out = new StringBuilder()
                .append("**").append(message("receipt.title")).append("**\n")
                .append("**").append(message("receipt.product")).append("**\n")
                .append(message("receipt.selling")).append(": ")
                .append(productLabel(selling, metadata, nameLimit)).append('\n')
                .append(message("receipt.buying")).append(": ")
                .append(productLabel(buying, metadata, nameLimit)).append('\n')
                .append(message("receipt.sizes")).append(": ")
                .append(sizeLabel(sizeTexts, sizeLimit)).append("\n\n**")
                .append(message("receipt.purchase")).append("**\n")
                .append(fence)
                .append(receiptRow(calculation.baseBuyingPrice(), false,
                        message("receipt.base"))).append('\n');
        for (final boolean discount : new boolean[]{true, false}) {
            int included = 0;
            for (final BenefitResult benefit : shown) {
                if (isCashDiscount(benefit.type()) != discount) continue;
                final String label = truncate(benefitLabel(benefit)
                        .replaceAll("\\p{Cntrl}", " ").replace('`', '｀'), 96);
                out.append(receiptRow(benefit.amount(), true, label)).append('\n');
                included++;
            }
            final long omitted = all.stream()
                    .filter(b -> isCashDiscount(b.type()) == discount)
                    .count() - included;
            if (omitted > 0) out.append(message("receipt.omitted", omitted)).append('\n');
            out.append(line);
            if (discount) {
                out.append(receiptRow(discountTotal, false,
                        message("receipt.discounts"))).append('\n')
                        .append(receiptRow(cashPayment(calculation), false,
                                message("receipt.cash"))).append("\n\n");
            } else {
                out.append(receiptRow(earningTotal, false,
                        message("receipt.earnings"))).append('\n')
                        .append(receiptRow(calculation.buyingPrice(), false,
                                message("receipt.cost"))).append("\n\n");
            }
        }
        return out.append(receiptRow(discountTotal.add(earningTotal), false,
                        message("receipt.total"))).append('\n')
                .append(fence).append("\n**")
                .append(message("receipt.profitability")).append("**\n")
                .append(fence)
                .append(receiptRow(calculation.sellingPrice(), false,
                        message("receipt.sale"))).append('\n')
                .append(receiptRow(calculation.buyingPrice(), true,
                        message("receipt.cost"))).append('\n')
                .append(line)
                .append(receiptRow(calculation.sellingPrice()
                        .subtract(calculation.buyingPrice()), false,
                        message("receipt.profit"))).append('\n')
                .append("```").toString();
    }

    private String message(final @NonNull String key, final Object @NonNull ... args) {
        return messageSource.getMessage(key, args, Locale.KOREAN);
    }

    private String benefitLabel(
            final @NonNull BenefitResult benefit) {
        final String code = benefit.referenceCode();
        final ProductApplicationService.PaymentMethod method = benefit.paymentMethod();
        final String promotionName = benefit.promotionName();

        final String methodName = method == null ? "" :
                Stream.of(method.categoryName(), method.providerName())
                        .filter(Objects::nonNull)
                        .filter(name -> !name.isBlank())
                        .collect(Collectors.joining("/"));

        return switch (benefit.type()) {
            case GRADE_DISCOUNT -> message("benefit.grade.discount", code);

            case GRADE_EARNING -> message("benefit.grade.earning", code);

            case COUPON_DISCOUNT -> {
                yield promotionName != null && !promotionName.isBlank()
                        ? promotionName : code == null
                        ? message("benefit.coupon")
                        : message("benefit.coupon.code", code);
            }

            case EXTRA_DISCOUNT -> promotionName != null && !promotionName.isBlank()
                    ? promotionName : message("benefit.extra");

            case ADDITIONAL_EARNING -> promotionName != null && !promotionName.isBlank()
                    ? promotionName : message("benefit.additional");

            case PAYMENT_DISCOUNT -> {
                final String label = methodName.isEmpty()
                        ? message("benefit.payment.discount")
                        : message("benefit.payment.discount.method", methodName);
                yield promotionName == null || promotionName.isBlank()
                        ? label : label + " · " + promotionName;
            }

            case PAYMENT_EARNING -> {
                if (promotionName != null && !promotionName.isBlank()) {
                    yield promotionName;
                }
                if ("M_MONEY".equals(code) || "MPAY_GENERAL".equals(code)
                        || "MUSINSA_SAMSUNG_CARD".equals(code)) {
                    yield message("benefit.payment.earning." + code);
                }

                yield methodName.isEmpty() ? message("benefit.payment.earning")
                        : message("benefit.payment.earning.method", methodName);
            }
        };
    }

    private static boolean isCashDiscount(final @NonNull BenefitType type) {
        return switch (type) {
            case GRADE_DISCOUNT, COUPON_DISCOUNT, EXTRA_DISCOUNT, PAYMENT_DISCOUNT -> true;
            case GRADE_EARNING, ADDITIONAL_EARNING, PAYMENT_EARNING -> false;
        };
    }

    private BigDecimal cashPayment(
            final ProductApplicationService.@NonNull ProfitCalculationFindResult calculation) {
        final BigDecimal discounts = calculation.benefits().stream()
                .filter(benefit -> isCashDiscount(benefit.type()))
                .map(BenefitResult::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return calculation.baseBuyingPrice().subtract(discounts).max(BigDecimal.ZERO);
    }

    private String productLabel(
            final @NonNull DiscordProductTarget product,
            final @NonNull List<ProductMetadata> metadata,
            final int maxLength) {
        final String displayName = metadata.stream()
                .filter(item -> product.productId().getValue().equals(item.productId()))
                .map(ProductMetadata::displayName)
                .filter(name -> name != null && !name.isBlank())
                .findFirst()
                .orElse(product.marketId().marketProductCode());
        final String market = product.marketId().marketCode();
        final String code = product.marketId().marketProductCode();
        return truncate(displayName, maxLength) + " [" + market + ":" + code + "]";
    }

    private String purchaseUrl(
            final @NonNull DiscordProductTarget buying,
            final @NonNull List<ProductMetadata> metadata) {
        if (!"MUSINSA".equals(buying.marketId().marketCode())) {
            return null;
        }
        return metadata.stream()
                .filter(item -> buying.productId().getValue().equals(item.productId()))
                .map(ProductMetadata::detailUrl)
                .filter(ProductDiscordProfitRenderer::isSafeHttpsUrl)
                .findFirst()
                .orElse(null);
    }

    private String imageUrl(
            final @NonNull DiscordProductTarget buying,
            final @NonNull DiscordProductTarget selling,
            final @NonNull List<ProductMetadata> metadata) {
        final String sellingThumbnail = thumbnailFor(selling, metadata);
        if (isValidHttpsUrl(sellingThumbnail)) {
            return sellingThumbnail;
        }
        final String buyingThumbnail = thumbnailFor(buying, metadata);
        return isValidHttpsUrl(buyingThumbnail) ? buyingThumbnail : null;
    }

    private String thumbnailFor(
            final @NonNull DiscordProductTarget product,
            final @NonNull List<ProductMetadata> metadata) {
        return metadata.stream()
                .filter(item -> product.productId().getValue().equals(item.productId()))
                .map(ProductMetadata::thumbnailUrl)
                .filter(url -> url != null && !url.isBlank())
                .findFirst()
                .orElse(null);
    }

    private int minimumBidBlockLength(
            final @NonNull List<String> bidUrls,
            final @Nullable BigDecimal sellingPrice) {
        if (bidUrls.isEmpty()) {
            return 0;
        }
        final String header = "\n입찰 등록 후보 — 판매가 %s\n".formatted(amount(sellingPrice));
        final String firstLink = "[입찰 등록 1](<%s>)".formatted(bidUrls.getFirst());
        final String omitted = bidUrls.size() > 1
                ? "\n외 %d개 생략".formatted(bidUrls.size() - 1)
                : "";
        return header.length() + firstLink.length() + omitted.length();
    }

    private String appendBidLinks(
            final @NonNull String content,
            final @NonNull List<String> bidUrls,
            final @NonNull BigDecimal sellingPrice) {
        final String header = "\n입찰 등록 후보 — 판매가 %s\n".formatted(amount(sellingPrice));
        int includedCount = 0;
        int visibleLinkLength = 0;
        for (int candidateCount = 0; candidateCount <= bidUrls.size(); candidateCount++) {
            final int omittedCount = bidUrls.size() - candidateCount;
            final String omitted = omittedCount == 0
                    ? "" : "\n외 %d개 생략".formatted(omittedCount);
            final int separatorLength = candidateCount == 0 ? 0 : candidateCount - 1;
            if (content.length() + header.length() + visibleLinkLength
                    + separatorLength + omitted.length() > MAX_CONTENT_LENGTH) {
                break;
            }
            includedCount = candidateCount;
            if (candidateCount < bidUrls.size()) {
                visibleLinkLength += "[입찰 등록 %d](<%s>)"
                        .formatted(candidateCount + 1, bidUrls.get(candidateCount)).length();
            }
        }
        final StringBuilder block = new StringBuilder(header);
        for (int index = 0; index < includedCount; index++) {
            if (index > 0) {
                block.append('\n');
            }
            block.append("[입찰 등록 %d](<%s>)".formatted(index + 1, bidUrls.get(index)));
        }
        final int omittedCount = bidUrls.size() - includedCount;
        if (omittedCount > 0) {
            block.append("\n외 %d개 생략".formatted(omittedCount));
        }
        if (content.length() + block.length() <= MAX_CONTENT_LENGTH) {
            return content + block;
        }
        final String omittedOnly = "\n외 %d개 생략".formatted(bidUrls.size());
        return content.length() + omittedOnly.length() <= MAX_CONTENT_LENGTH
                ? content + omittedOnly
                : content;
    }

    private String sizeLabel(final @NonNull List<String> sizeTexts, final int maxLength) {
        if (sizeTexts.isEmpty()) {
            return "사이즈 정보 없음";
        }
        final String full = String.join(" / ", sizeTexts);
        if (full.length() <= maxLength) {
            return full;
        }
        int includedCount = 0;
        int visibleLength = 0;
        for (int candidateCount = 0; candidateCount < sizeTexts.size(); candidateCount++) {
            final int omittedCount = sizeTexts.size() - candidateCount;
            final String omitted = "외 %d개 생략".formatted(omittedCount);
            final int separatorLength = candidateCount == 0 ? 0 : 3;
            if (visibleLength + separatorLength + omitted.length() > maxLength) {
                break;
            }
            includedCount = candidateCount;
            visibleLength += separatorLength + sizeTexts.get(candidateCount).length();
        }
        if (includedCount == sizeTexts.size()) {
            return String.join(" / ", sizeTexts);
        }
        final String visible = String.join(" / ", sizeTexts.subList(0, includedCount));
        final String omitted = "외 %d개 생략".formatted(sizeTexts.size() - includedCount);
        final String candidate = visible.isEmpty() ? omitted : visible + " / " + omitted;
        return candidate.length() <= maxLength ? candidate : truncate(sizeTexts.getFirst(), maxLength);
    }

    private String truncate(final @NonNull String value, final int maxLength) {
        if (maxLength == Integer.MAX_VALUE || value.length() <= maxLength) {
            return value;
        }
        if (maxLength <= 1) {
            return "…";
        }
        return value.substring(0, maxLength - 1) + "…";
    }

    private static boolean isSafeHttpsUrl(final @Nullable String value) {
        if (value == null || value.isBlank()) {
            return false;
        }
        for (final char character : value.toCharArray()) {
            if (Character.isISOControl(character)
                    || character == '<' || character == '>'
                    || character == '(' || character == ')'
                    || character == '[' || character == ']'
                    || character == '\\') {
                return false;
            }
        }
        try {
            final URI uri = URI.create(value);
            return uri.isAbsolute()
                    && "https".equalsIgnoreCase(uri.getScheme())
                    && uri.getHost() != null;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private static boolean isValidHttpsUrl(final @Nullable String value) {
        if (value == null || value.isBlank()) {
            return false;
        }
        try {
            final URI uri = URI.create(value);
            return uri.isAbsolute()
                    && "https".equalsIgnoreCase(uri.getScheme())
                    && uri.getHost() != null;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private String amount(final @Nullable BigDecimal value) {
        if (value == null) return "-";
        final NumberFormat format = NumberFormat.getNumberInstance(Locale.KOREA);
        format.setGroupingUsed(true);
        format.setMinimumFractionDigits(0);
        format.setMaximumFractionDigits(2);
        return format.format(value);
    }

    private String receiptRow(final @Nullable BigDecimal value, final boolean negative,
                              final @NonNull String label) {
        return "%15s │ %s".formatted(
                (negative ? "-" : "") + amount(value) + "원",
                label);
    }
}
