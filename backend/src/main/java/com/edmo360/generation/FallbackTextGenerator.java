package com.edmo360.generation;

import java.util.logging.Level;
import java.util.logging.Logger;

/** Tries the preferred generator and falls back to the offline one, so a provider outage never blocks a campaign. */
public class FallbackTextGenerator implements TextGenerator {

    private static final Logger LOG = Logger.getLogger(FallbackTextGenerator.class.getName());

    private final TextGenerator preferred;
    private final TextGenerator fallback;

    public FallbackTextGenerator(TextGenerator preferred, TextGenerator fallback) {
        this.preferred = preferred;
        this.fallback = fallback;
    }

    @Override
    public GeneratedCopy generate(GenerationRequest request) {
        try {
            return preferred.generate(request);
        } catch (TextGenerationException e) {
            LOG.log(Level.WARNING, "Using template copy for {0}: {1}",
                    new Object[]{request.format().key(), e.getMessage()});
            return fallback.generate(request);
        }
    }
}
