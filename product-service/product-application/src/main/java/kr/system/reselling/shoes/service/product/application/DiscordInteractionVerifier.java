package kr.system.reselling.shoes.service.product.application;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Component
public class DiscordInteractionVerifier {

    private static final byte[] ED25519_SPKI_PREFIX =
            HexFormat.of().parseHex("302a300506032b6570032100");

    private final DiscordInteractionProperties properties;
    private final PublicKey discordPublicKey;

    public DiscordInteractionVerifier(final @NonNull DiscordInteractionProperties properties)
            throws GeneralSecurityException {
        this.properties = properties;
        final byte[] rawKey = HexFormat.of().parseHex(properties.publicKey());
        if (rawKey.length != 32) {
            throw new IllegalArgumentException("Discord public key must be 32 bytes");
        }
        final byte[] spki = Arrays.copyOf(
                ED25519_SPKI_PREFIX, ED25519_SPKI_PREFIX.length + rawKey.length);
        System.arraycopy(rawKey, 0, spki, ED25519_SPKI_PREFIX.length, rawKey.length);
        this.discordPublicKey = KeyFactory.getInstance("Ed25519")
                .generatePublic(new X509EncodedKeySpec(spki));
    }

    public void verify(
            final @Nullable String timestamp,
            final @Nullable String signatureHex,
            final byte @NonNull [] rawBody) {
        if (timestamp == null || timestamp.isBlank()
                || signatureHex == null || signatureHex.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        try {
            final Signature verifier = Signature.getInstance("Ed25519");
            verifier.initVerify(discordPublicKey);
            verifier.update(timestamp.getBytes(StandardCharsets.UTF_8));
            verifier.update(rawBody);
            if (!verifier.verify(HexFormat.of().parseHex(signatureHex))) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
            }
        } catch (GeneralSecurityException | IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
    }

    public Optional<AuthorizedButton> authorize(final @NonNull Interaction input) {
        if (input.type() != 3
                || !Objects.equals(input.context(), 1)
                || input.guildId() != null
                || !properties.applicationId().equals(input.applicationId())
                || input.user() == null
                || input.message() == null || input.message().author() == null
                || !properties.botUserId().equals(input.message().author().id())
                || input.channelId() == null
                || !input.channelId().equals(input.message().channelId())
                || input.data() == null
                || !Objects.equals(input.data().componentType(), 2)) {
            return Optional.empty();
        }
        final String customId = input.data().customId();
        if (customId == null || customId.length() > 100) {
            return Optional.empty();
        }
        final String[] parts = customId.split(":", -1);
        if (parts.length != 3 || !"pc".equals(parts[0])
                || !parts[2].matches("[0-9]{1,20}")
                || !parts[2].equals(input.user().id())) {
            return Optional.empty();
        }
        try {
            final UUID calculationId = UUID.fromString(parts[1]);
            if (!calculationId.toString().equalsIgnoreCase(parts[1])) {
                return Optional.empty();
            }
            return Optional.of(new AuthorizedButton(calculationId, customId));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }
}

record AuthorizedButton(
        @NonNull UUID profitCalculationId,
        @NonNull String customId) { }
