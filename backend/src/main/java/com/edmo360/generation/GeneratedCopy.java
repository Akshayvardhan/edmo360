package com.edmo360.generation;

import java.util.List;

/** @param generator which implementation wrote the copy, shown to the reviewer */
public record GeneratedCopy(
        String headline,
        String primaryText,
        String description,
        String callToAction,
        List<String> benefits,
        Generator generator) {

    public enum Generator { TEMPLATE, LLM }
}
