package org.tdddd.epca.impl.client.entity;

public interface IMotionAligned {

    default boolean usesReversedForwardAxis() {
        return false;
    }
}
