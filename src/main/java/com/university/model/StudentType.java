package com.university.model;

/**
 * Enumerates the supported student enrollment categories.
 * Design pattern: Domain model (used by Factory pattern in {@link com.university.factory.StudentFactory}).
 */
public enum StudentType {
    UNDERGRADUATE,
    GRADUATE,
    PART_TIME
}
