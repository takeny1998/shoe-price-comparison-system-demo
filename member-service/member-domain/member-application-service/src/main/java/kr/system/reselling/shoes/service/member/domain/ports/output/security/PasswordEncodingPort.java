package kr.system.reselling.shoes.service.member.domain.ports.output.security;

import org.jspecify.annotations.NonNull;

public interface PasswordEncodingPort {

    @NonNull String encode(@NonNull String rawPassword);
}
