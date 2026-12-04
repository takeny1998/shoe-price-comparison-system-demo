package kr.system.reselling.shoes.service.product.domain.valueobject;

import kr.system.reselling.shoes.domain.valueobject.BindingText;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BindingTextTest {

    @Test
    void uppercasesWithoutRemovingWhitespace() {
        assertThat(new BindingText("dd1391-100").value()).isEqualTo("DD1391-100");
        assertThat(new BindingText("abc").value()).isEqualTo("ABC");
        assertThat(new BindingText("ABC").value()).isEqualTo("ABC");
        assertThat(new BindingText(" dd1391-100 ").value()).isEqualTo(" DD1391-100 ");
    }
}
