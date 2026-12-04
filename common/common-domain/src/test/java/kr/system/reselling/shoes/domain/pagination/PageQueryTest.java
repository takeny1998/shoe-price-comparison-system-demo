package kr.system.reselling.shoes.domain.pagination;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PageQueryTest {

    @Test
    void validatesPageAndSizeAtConstruction() {
        assertThatCode(() -> new PageQuery(0, 1)).doesNotThrowAnyException();
        assertThatThrownBy(() -> new PageQuery(-1, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Page index must not be less than zero");
        assertThatThrownBy(() -> new PageQuery(0, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Page size must not be less than one");
    }
}
