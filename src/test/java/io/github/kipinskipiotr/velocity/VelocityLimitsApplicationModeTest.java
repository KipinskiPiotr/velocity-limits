package io.github.kipinskipiotr.velocity;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class VelocityLimitsApplicationModeTest {

    @Test
    void runsInFileModeOnlyWithInputOption() {
        assertThat(VelocityLimitsApplication.isFileMode(new String[] {"--input=in.txt", "--output=out.txt"})).isTrue();
        assertThat(VelocityLimitsApplication.isFileMode(new String[] {"--inputs=in.txt"})).isFalse();
        assertThat(VelocityLimitsApplication.isFileMode(new String[] {"in.txt"})).isFalse();
        assertThat(VelocityLimitsApplication.isFileMode(new String[] {})).isFalse();
    }
}
