package io.github.naiitder.kontor.account;

import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class SwissIbanGeneratorTest {

    private final SwissIbanGenerator generator = new SwissIbanGenerator();

    @RepeatedTest(100)
    void generatesValidSwissIbans(){
        String iban = generator.generate();

        assertThat(iban).hasSize(21).startsWith("CH");
        assertThat(iban.substring(4,9)).isEqualTo("99999");
        assertThat(SwissIbanGenerator.isValid(iban)).isTrue();
    }

    @Test
    void acceptsOfficialExampleIban() {
        assertThat(SwissIbanGenerator.isValid("CH9300762011623852957")).isTrue();
    }

    @Test
    void rejectsIbanWithWrongCheckDigits(){
        assertThat(SwissIbanGenerator.isValid("CH9400762011623852957")).isFalse();
    }

    @Test
    void rejectsMalformedIbans(){
        assertThat(SwissIbanGenerator.isValid(null)).isFalse();
        assertThat(SwissIbanGenerator.isValid("DE89370400440532013000")).isFalse();
        assertThat(SwissIbanGenerator.isValid("CH93")).isFalse();
    }
}
