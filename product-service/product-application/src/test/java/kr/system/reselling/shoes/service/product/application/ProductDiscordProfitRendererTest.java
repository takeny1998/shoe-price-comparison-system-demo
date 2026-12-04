package kr.system.reselling.shoes.service.product.application;

import kr.system.reselling.shoes.domain.valueobject.ProfitCalculationStatus;
import kr.system.reselling.shoes.domain.valueobject.ProductId;
import kr.system.reselling.shoes.domain.valueobject.ProductMarketId;
import kr.system.reselling.shoes.domain.valueobject.BenefitType;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.ProductApplicationService;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.ProductApplicationService.BenefitResult;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.ProductApplicationService.PaymentMethod;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.ProductApplicationService.DiscordProductTarget;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.metadata.OptionMetadataCandidate;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.metadata.ProductMetadata;
import org.junit.jupiter.api.Test;
import org.springframework.context.MessageSource;
import org.springframework.context.support.ResourceBundleMessageSource;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ProductDiscordProfitRendererTest {

    private static final UUID BUYING_ID =
            UUID.fromString("00000000-0000-4000-8000-000000000010");
    private static final UUID SELLING_ID =
            UUID.fromString("00000000-0000-4000-8000-000000000020");
    private static final String CUSTOM_ID =
            "pc:00000000-0000-4000-8000-000000000001:123456789012345678";

    private final ProductDiscordProfitRenderer renderer =
            new ProductDiscordProfitRenderer(messageSource());

    private static MessageSource messageSource() {
        final var source = new ResourceBundleMessageSource();
        source.setBasename("messages");
        source.setDefaultEncoding("UTF-8");
        return source;
    }

    @Test
    void rendersSelectedOptionsWithoutReselectingByHistoricalPriceOrStock() {
        final ProductApplicationService.DiscordProfitDetail detail = detail(
                new BigDecimal("100000.00"), new BigDecimal("150000.00"), List.of(),
                List.of(
                        option(2, "https://seller.example/2", "150000.00", true, "270"),
                        option(1, "https://seller.example/1", "150000", true, "270"),
                        option(3, "https://seller.example/3", "145000", true, "280"),
                        option(4, "https://seller.example/4", "150000", false, "260"),
                        option(5, null, "150000", true, "250"),
                        option(6, " ", "150000", true, "250")));

        final InteractionResponse response = renderer.render(detail, CUSTOM_ID);
        final String content = response.data().content();

        assertThat(response.type()).isEqualTo(7);
        assertThat(content).contains("사이즈: 250 / 260 / 270 / 280");
        assertThat(content).contains("[입찰 등록 1](<https://seller.example/1>)")
                .contains("[입찰 등록 2](<https://seller.example/2>)");
        assertThat(content.indexOf("[입찰 등록 1](<https://seller.example/1>)"))
                .isLessThan(content.indexOf("[입찰 등록 2](<https://seller.example/2>)"));
        assertThat(content).contains("https://seller.example/3")
                .contains("https://seller.example/4");
        assertThat(response.data().components().getFirst().components().getFirst().customId())
                .isEqualTo(CUSTOM_ID);
        assertThat(response.data().allowedMentions().parse()).isEmpty();
        assertThat(response.data().flags()).isNull();
    }

    @Test
    void subtractsCashDiscountsButKeepsEarningsOutOfCashPayment() {
        final List<BenefitResult> benefits = List.of(
                benefit(BenefitType.GRADE_DISCOUNT, "1000"),
                benefit(BenefitType.COUPON_DISCOUNT, "2000"),
                benefit(BenefitType.EXTRA_DISCOUNT, "3000"),
                benefit(BenefitType.PAYMENT_DISCOUNT, "4000"),
                benefit(BenefitType.GRADE_EARNING, "500"),
                benefit(BenefitType.ADDITIONAL_EARNING, "1500"),
                benefit(BenefitType.PAYMENT_EARNING, "3000"));
        final ProductApplicationService.DiscordProfitDetail detail = detail(
                new BigDecimal("85000.00"), new BigDecimal("296000.00"), benefits, List.of());

        final InteractionResponse response = renderer.render(detail, CUSTOM_ID);
        final String content = response.data().content();

        assertThat(content)
                .contains("100,000원 │ 기준 가격")
                .contains("10,000원 │ 할인 합계")
                .contains("90,000원 │ 실제 결제액")
                .contains("-500원 │ LV.6 구매 적립")
                .contains("-1,500원 │ 상품 추가 적립")
                .contains("-3,000원 │ 무신사머니 적립")
                .contains("5,000원 │ 적립 합계")
                .contains("85,000원 │ 적립 반영 구매가")
                .contains("15,000원 │ 총 혜택")
                .contains("296,000원 │ 예상 판매가")
                .contains("211,000원 │ 예상 차익");
    }

    @Test
    void rendersBenefitLabelsFromAppliedPromotionSnapshots() {
        final PaymentMethod card = new PaymentMethod("카드", "결제사");
        final PaymentMethod money = new PaymentMethod("무신사머니", null);
        final List<BenefitResult> benefits = List.of(
                new BenefitResult(BenefitType.COUPON_DISCOUNT,
                        new BigDecimal("1500"), "C-1", "실제 쿠폰명", null),
                new BenefitResult(BenefitType.COUPON_DISCOUNT,
                        new BigDecimal("1000"), null, null, null),
                new BenefitResult(BenefitType.PAYMENT_DISCOUNT,
                        new BigDecimal("1000"), "P-1", "즉시 할인", card),
                new BenefitResult(BenefitType.PAYMENT_EARNING,
                        new BigDecimal("3000"), "M_MONEY", "무신사머니 적립", money),
                new BenefitResult(BenefitType.GRADE_DISCOUNT,
                        new BigDecimal("500"), "6", null, null));
        final ProductApplicationService.DiscordProfitDetail base = detail(
                new BigDecimal("93000"), new BigDecimal("120000"), benefits, List.of());
        final ProductApplicationService.DiscordProfitDetail detail =
                new ProductApplicationService.DiscordProfitDetail(
                        base.calculation(), base.buyingProduct(), base.sellingProduct(),
                        List.of(), List.of());

        final String content = renderer.render(detail, CUSTOM_ID).data().content();

        assertThat(content).contains(
                "실제 쿠폰명",
                "쿠폰",
                "카드/결제사 결제 할인 · 즉시 할인",
                "무신사머니 적립",
                "등급 할인");
    }

    @Test
    void missingMetadataFallsBackToMarketCodesAndDisplaysProfit() {
        final ProductApplicationService.DiscordProfitDetail detail = detail(
                new BigDecimal("100000.00"), new BigDecimal("300000.00"), List.of(), List.of());

        final String content = renderer.render(detail, CUSTOM_ID).data().content();

        assertThat(content).contains("판매: SELL-CODE [POIZON:SELL-CODE]")
                .contains("구매: BUY-CODE [MUSINSA:BUY-CODE]")
                .contains("200,000원 │ 예상 차익");
    }

    @Test
    void rendersProductLabelsPurchaseLinkAndSellingThenBuyingThumbnail() {
        final String purchaseUrl = "https://www.musinsa.com/products/12345";
        final String sellingImage = "https://img.example/selling.jpg";
        final String buyingImage = "https://img.example/buying.jpg";
        final List<ProductMetadata> metadata = List.of(
                new ProductMetadata(SELLING_ID, "Selling", sellingImage, null),
                new ProductMetadata(BUYING_ID, "Buying", buyingImage, purchaseUrl));
        final ProductApplicationService.DiscordProfitDetail detail = detail(
                new BigDecimal("100000.00"), new BigDecimal("150000.00"), List.of(), List.of(
                        option(1, "https://seller.example/1", "150000", true, "270")));

        final InteractionResponse response = renderer.render(
                new ProductApplicationService.DiscordProfitDetail(
                        detail.calculation(), detail.buyingProduct(), detail.sellingProduct(),
                        metadata, detail.sellingOptionCandidates()), CUSTOM_ID);

        assertThat(response.data().content())
                .contains("판매: Selling [POIZON:SELL-CODE]")
                .contains("구매: Buying [MUSINSA:BUY-CODE]")
                .contains("사이즈: 270")
                .contains("[무신사 상품 보기](<" + purchaseUrl + ">)");
        assertThat(response.data().embeds()).singleElement()
                .extracting(DiscordEmbed::image)
                .extracting(DiscordEmbedImage::url)
                .isEqualTo(sellingImage);

        final InteractionResponse buyingFallback = renderer.render(
                new ProductApplicationService.DiscordProfitDetail(
                        detail.calculation(), detail.buyingProduct(), detail.sellingProduct(),
                        List.of(new ProductMetadata(SELLING_ID, "Selling", null, null),
                                new ProductMetadata(BUYING_ID, "Buying", buyingImage, purchaseUrl)),
                        detail.sellingOptionCandidates()), CUSTOM_ID);
        assertThat(buyingFallback.data().embeds()).singleElement()
                .extracting(DiscordEmbed::image)
                .extracting(DiscordEmbedImage::url)
                .isEqualTo(buyingImage);
    }

    @Test
    void omitsUnsafePurchaseAndBidMarkdownUrls() {
        final ProductApplicationService.DiscordProfitDetail detail = detail(
                new BigDecimal("100000.00"), new BigDecimal("150000.00"), List.of(), List.of(
                        option(1, "http://seller.example/1", "150000", true, "270"),
                        option(2, "https://seller.example/(unsafe)", "150000", true, "280"),
                        option(3, "https://seller.example/3\n[Injected]", "150000", true, "290")));
        final ProductApplicationService.DiscordProfitDetail unsafeUrls =
                new ProductApplicationService.DiscordProfitDetail(
                        detail.calculation(), detail.buyingProduct(), detail.sellingProduct(),
                        List.of(new ProductMetadata(BUYING_ID, "Buying", null,
                                "https://www.musinsa.com/products/(unsafe)")),
                        detail.sellingOptionCandidates());

        final String content = renderer.render(unsafeUrls, CUSTOM_ID).data().content();

        assertThat(content).doesNotContain(
                "[무신사 상품 보기]", "[입찰 등록 1]", "[입찰 등록 2]", "[입찰 등록 3]");
    }

    @Test
    void capsLongMessagesAndReportsOmittedBidCandidatesAndBenefits() {
        final List<OptionMetadataCandidate> options = new ArrayList<>();
        for (int index = 1; index <= 40; index++) {
            options.add(option(index,
                    "https://seller.example/bid/" + index + "?value=" + "x".repeat(70),
                    "150000", true, "270"));
        }
        final ProductApplicationService.DiscordProfitDetail detail = detail(
                new BigDecimal("100000.00"), new BigDecimal("150000.00"), List.of(), options);

        final String content = renderer.render(detail, CUSTOM_ID).data().content();
        final long includedCount = content.lines()
                .filter(line -> line.startsWith("[입찰 등록 "))
                .count();

        assertThat(content.length()).isLessThanOrEqualTo(2000);
        assertThat(includedCount).isGreaterThan(0).isLessThan(40);
        assertThat(content).contains("외 " + (40 - includedCount) + "개 생략");

        final List<BenefitResult> benefits = new ArrayList<>();
        for (int index = 1; index <= 30; index++) {
            benefits.add(new BenefitResult(BenefitType.COUPON_DISCOUNT,
                    new BigDecimal("10.00"),
                    "혜택-%02d-%s".formatted(index, "긴쿠폰명".repeat(20)), null, null));
        }
        final String purchaseUrl = "https://www.musinsa.com/products/12345";
        final String firstBidUrl = "https://seller.example/bid/first";
        final String longBid2 = "https://seller.example/bid/2?value=" + "x".repeat(900);
        final String longBid3 = "https://seller.example/bid/3?value=" + "x".repeat(900);
        final ProductApplicationService.DiscordProfitDetail withBenefits =
                new ProductApplicationService.DiscordProfitDetail(
                        detail.calculation(), detail.buyingProduct(), detail.sellingProduct(),
                        List.of(new ProductMetadata(BUYING_ID, "Buying", null, purchaseUrl)),
                        List.of(
                                option(1, firstBidUrl, "2000", true, "270"),
                                option(2, longBid2, "2000", true, "270"),
                                option(3, longBid3, "2000", true, "270")));
        final ProductApplicationService.DiscordProfitDetail benefitCalculation =
                new ProductApplicationService.DiscordProfitDetail(
                        new ProductApplicationService.ProfitCalculationFindResult(
                                detail.calculation().articleId(), detail.calculation().sizeId(),
                                ProfitCalculationStatus.COMPLETED,
                                new BigDecimal("1800.00"), new BigDecimal("1500.00"),
                                new BigDecimal("2000.00"), benefits),
                        detail.buyingProduct(), detail.sellingProduct(),
                        withBenefits.productMetadata(), withBenefits.sellingOptionCandidates());
        final String benefitContent = renderer.render(benefitCalculation, CUSTOM_ID)
                .data().content();
        final long includedBenefits = benefitContent.lines()
                .filter(line -> line.contains("│ 쿠폰 혜택-"))
                .count();

        assertThat(benefitContent.length()).isLessThanOrEqualTo(2000);
        assertThat(includedBenefits).isPositive().isLessThan(30);
        assertThat(benefitContent).contains(
                "│ 쿠폰 혜택-01-", "[입찰 등록 1](<" + firstBidUrl + ">)",
                "[무신사 상품 보기](<" + purchaseUrl + ">)",
                "외 " + (30 - includedBenefits) + "개 혜택 생략",
                "외 2개 생략",
                "300원 │ 할인 합계",
                "1,500원 │ 실제 결제액",
                "0원 │ 적립 합계",
                "1,500원 │ 적립 반영 구매가",
                "300원 │ 총 혜택",
                "500원 │ 예상 차익");
        assertThat(benefitContent).doesNotContain(longBid2, longBid3);
        assertThat(benefitContent.split("```", -1)).hasSize(5);
    }

    private static ProductApplicationService.DiscordProfitDetail detail(
            final BigDecimal buyingPrice,
            final BigDecimal sellingPrice,
            final List<BenefitResult> benefits,
            final List<OptionMetadataCandidate> options) {
        final ProductApplicationService.ProfitCalculationFindResult calculation =
                new ProductApplicationService.ProfitCalculationFindResult(
                        UUID.randomUUID(), UUID.randomUUID(),
                        ProfitCalculationStatus.COMPLETED,
                        new BigDecimal("100000.00"), buyingPrice, sellingPrice, benefits);
        final DiscordProductTarget buying = new DiscordProductTarget(
                new ProductId(BUYING_ID),
                new ProductMarketId("MUSINSA", "BUY-CODE"));
        final DiscordProductTarget selling = new DiscordProductTarget(
                new ProductId(SELLING_ID),
                new ProductMarketId("POIZON", "SELL-CODE"));
        return new ProductApplicationService.DiscordProfitDetail(
                calculation, buying, selling, List.of(), options);
    }

    private static OptionMetadataCandidate option(
            final int id,
            final String detailUrl,
            final String calculatedPrice,
            final boolean inStock,
            final String sizeText) {
        return new OptionMetadataCandidate(
                UUID.fromString("00000000-0000-4000-8000-%012d".formatted(id)),
                detailUrl,
                calculatedPrice == null ? null : new BigDecimal(calculatedPrice),
                inStock,
                sizeText);
    }

    private static BenefitResult benefit(final BenefitType type, final String amount) {
        final String referenceCode = switch (type) {
            case GRADE_DISCOUNT, GRADE_EARNING -> "6";
            case COUPON_DISCOUNT -> "C-1";
            case PAYMENT_DISCOUNT -> "P-1";
            case PAYMENT_EARNING -> "M_MONEY";
            case EXTRA_DISCOUNT, ADDITIONAL_EARNING -> null;
        };

        final PaymentMethod method = switch (type) {
            case PAYMENT_DISCOUNT -> new PaymentMethod("카드", "결제사");
            case PAYMENT_EARNING -> new PaymentMethod("무신사머니", null);
            default -> null;
        };

        return new BenefitResult(type, new BigDecimal(amount), referenceCode, null, method);
    }
}
