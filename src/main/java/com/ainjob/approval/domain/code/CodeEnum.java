package com.ainjob.approval.domain.code;

import java.util.Arrays;

/**
 * DB 에 SMALLINT 코드로 저장되는 enum 공통 규약.
 */
public interface CodeEnum {

    short getCode();

    String getDescription();

    static <E extends Enum<E> & CodeEnum> E fromCode(Class<E> type, short code) {
        return Arrays.stream(type.getEnumConstants())
                .filter(e -> e.getCode() == code)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "알 수 없는 코드: " + type.getSimpleName() + "(" + code + ")"));
    }
}
