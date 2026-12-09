package com.ainjob.approval.domain.code;

import jakarta.persistence.AttributeConverter;

/**
 * CodeEnum <-> SMALLINT 변환. 상태값을 문자열로 저장하지 않기 위함.
 */
public abstract class AbstractCodeConverter<E extends Enum<E> & CodeEnum>
        implements AttributeConverter<E, Short> {

    private final Class<E> type;

    protected AbstractCodeConverter(Class<E> type) {
        this.type = type;
    }

    @Override
    public Short convertToDatabaseColumn(E attribute) {
        return attribute == null ? null : attribute.getCode();
    }

    @Override
    public E convertToEntityAttribute(Short dbData) {
        return dbData == null ? null : CodeEnum.fromCode(type, dbData);
    }
}
