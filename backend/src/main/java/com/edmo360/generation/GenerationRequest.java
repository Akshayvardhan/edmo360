package com.edmo360.generation;

import com.edmo360.planning.Brief;

/** @param variant 0 for the first draft, then one higher each time the user regenerates */
public record GenerationRequest(Brief brief, CopyFormat format, int variant) {
}
