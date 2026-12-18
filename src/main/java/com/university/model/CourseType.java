package com.university.model;

/**
 * Enumerates the supported course categories.
 * Design pattern: Domain model (used by Factory pattern in {@link com.university.factory.CourseFactory}).
 */
public enum CourseType {
    CORE,
    ELECTIVE,
    LAB
}
