package com.ainjob.approval.domain.code;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class CodeEnumTest {

    @Test
    void 코드값은_enum_안에서_중복되지_않는다() {
        assertUniqueCodes(DocumentStatus.values());
        assertUniqueCodes(StepResult.values());
        assertUniqueCodes(ApprovalAction.values());
    }

    @Test
    void 변환기는_SMALLINT_코드와_enum을_서로_바꾼다() {
        DocumentStatusConverter converter = new DocumentStatusConverter();

        for (DocumentStatus status : DocumentStatus.values()) {
            Short code = converter.convertToDatabaseColumn(status);
            assertThat(converter.convertToEntityAttribute(code)).isEqualTo(status);
        }
        assertThat(converter.convertToDatabaseColumn(DocumentStatus.ON_HOLD)).isEqualTo((short) 2);
        assertThat(converter.convertToDatabaseColumn(null)).isNull();
        assertThat(converter.convertToEntityAttribute(null)).isNull();
    }

    @Test
    void 정의되지_않은_코드는_예외() {
        assertThatThrownBy(() -> CodeEnum.fromCode(DocumentStatus.class, (short) 9))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("DocumentStatus");
    }

    @Test
    void 승인완료_반려_회수만_종료_상태() {
        assertThat(DocumentStatus.APPROVED.isTerminal()).isTrue();
        assertThat(DocumentStatus.REJECTED.isTerminal()).isTrue();
        assertThat(DocumentStatus.WITHDRAWN.isTerminal()).isTrue();
        assertThat(DocumentStatus.IN_PROGRESS.isTerminal()).isFalse();
        assertThat(DocumentStatus.ON_HOLD.isTerminal()).isFalse();
    }

    private static void assertUniqueCodes(CodeEnum[] values) {
        long distinct = Arrays.stream(values).map(CodeEnum::getCode).distinct().count();
        assertThat(distinct).isEqualTo(values.length);
    }
}
