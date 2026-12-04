package kr.system.reselling.shoes.service.member.domain.valueobject;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationSettingsTest {

    @Test
    void defaultsNullMinimumProfit() {
        final NotificationSettings settings = new NotificationSettings(
                Map.of(),
                List.of(),
                null,
                null,
                false,
                null);

        assertThat(settings.minimumProfit())
                .isEqualTo(NotificationSettings.DEFAULT_MINIMUM_PROFIT);

    }
}
