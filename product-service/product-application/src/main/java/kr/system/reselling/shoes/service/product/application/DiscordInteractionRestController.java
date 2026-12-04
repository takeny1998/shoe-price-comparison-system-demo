package kr.system.reselling.shoes.service.product.application;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import kr.system.reselling.shoes.service.product.domain.exception.ProductNotFoundException;
import kr.system.reselling.shoes.service.product.domain.exception.ProfitCalculationNotFoundException;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.ProductApplicationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Optional;

@RestController
@RequiredArgsConstructor
public class DiscordInteractionRestController {

    private final DiscordInteractionVerifier verifier;
    private final ProductApplicationService productApplicationService;
    private final ProductDiscordProfitRenderer renderer;
    private final ObjectMapper objectMapper;

    @PostMapping("/discord/interactions")
    public ResponseEntity<InteractionResponse> interact(
            @RequestHeader(value = "X-Signature-Ed25519", required = false) final @Nullable String signature,
            @RequestHeader(value = "X-Signature-Timestamp", required = false) final @Nullable String timestamp,
            @RequestBody final byte @NonNull [] rawBody) throws JacksonException {
        verifier.verify(timestamp, signature, rawBody);
        final Interaction input = objectMapper.readValue(rawBody, Interaction.class);
        if (input.type() == 1) {
            return ResponseEntity.ok(InteractionResponse.pong());
        }
        final Optional<AuthorizedButton> authorized = verifier.authorize(input);
        if (authorized.isEmpty()) {
            return ResponseEntity.ok(InteractionResponse.denied());
        }
        final AuthorizedButton button = authorized.get();
        final var detail = productApplicationService.findDiscordProfitDetail(
                button.profitCalculationId());
        return ResponseEntity.ok(renderer.render(detail, button.customId()));
    }

    @ExceptionHandler({ProfitCalculationNotFoundException.class, ProductNotFoundException.class})
    ResponseEntity<InteractionResponse> unavailable() {
        return ResponseEntity.ok(InteractionResponse.unavailable());
    }

    @ExceptionHandler(JacksonException.class)
    ResponseEntity<Void> invalidPayload() {
        return ResponseEntity.badRequest().build();
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Void> rejectedRequest(final @NonNull ResponseStatusException exception) {
        return ResponseEntity.status(exception.getStatusCode()).build();
    }
}

@JsonIgnoreProperties(ignoreUnknown = true)
record Interaction(
        @JsonProperty("id") @Nullable String id,
        @JsonProperty("application_id") @Nullable String applicationId,
        int type,
        @Nullable Integer context,
        @JsonProperty("guild_id") @Nullable String guildId,
        @JsonProperty("channel_id") @Nullable String channelId,
        @Nullable User user,
        @Nullable Message message,
        @Nullable InteractionButtonData data) { }

@JsonIgnoreProperties(ignoreUnknown = true)
record User(@Nullable String id) { }

@JsonIgnoreProperties(ignoreUnknown = true)
record Message(
        @Nullable String id,
        @JsonProperty("channel_id") @Nullable String channelId,
        @Nullable User author) { }

@JsonIgnoreProperties(ignoreUnknown = true)
record InteractionButtonData(
        @JsonProperty("component_type") @Nullable Integer componentType,
        @JsonProperty("custom_id") @Nullable String customId) { }

@JsonInclude(JsonInclude.Include.NON_NULL)
record InteractionResponse(int type, @Nullable InteractionResponseData data) {
    static InteractionResponse pong() {
        return new InteractionResponse(1, null);
    }

    static InteractionResponse denied() {
        return new InteractionResponse(4,
                new InteractionResponseData(
                        "이 알림의 상세 정보를 조회할 수 없습니다.",
                        null, null, new AllowedMentions(List.of()), 64));
    }

    static InteractionResponse unavailable() {
        return new InteractionResponse(4,
                new InteractionResponseData(
                        "상세 정보를 찾을 수 없습니다.",
                        null, null, new AllowedMentions(List.of()), 64));
    }
}

@JsonInclude(JsonInclude.Include.NON_NULL)
record InteractionResponseData(
        @NonNull String content,
        @Nullable List<DiscordEmbed> embeds,
        @Nullable List<DiscordActionRow> components,
        @JsonProperty("allowed_mentions") @NonNull AllowedMentions allowedMentions,
        @Nullable Integer flags) { }

record AllowedMentions(@NonNull List<String> parse) { }

record DiscordActionRow(int type, @NonNull List<DiscordButton> components) { }

record DiscordButton(
        int type,
        int style,
        @NonNull String label,
        @JsonProperty("custom_id") @NonNull String customId) { }

@JsonInclude(JsonInclude.Include.NON_NULL)
record DiscordEmbed(@Nullable String title, @Nullable List<DiscordEmbedField> fields, @NonNull DiscordEmbedImage image) { }

record DiscordEmbedField(@NonNull String name, @NonNull String value, boolean inline) { }

record DiscordEmbedImage(@NonNull String url) { }
