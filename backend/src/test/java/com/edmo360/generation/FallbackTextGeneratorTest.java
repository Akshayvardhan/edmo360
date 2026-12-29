package com.edmo360.generation;

import com.edmo360.planning.Channel;
import com.edmo360.support.TestData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FallbackTextGeneratorTest {

    private static final GenerationRequest REQUEST =
            new GenerationRequest(TestData.mbaWebinar(), CopyFormat.ad(Channel.EMAIL), 0);

    @Mock
    private TextGenerator llm;

    @Mock
    private TextGenerator templates;

    @Test
    void usesTheModelWhenItWorks() {
        GeneratedCopy copy = copy(GeneratedCopy.Generator.LLM);
        when(llm.generate(REQUEST)).thenReturn(copy);

        assertThat(new FallbackTextGenerator(llm, templates).generate(REQUEST)).isSameAs(copy);
        verifyNoInteractions(templates);
    }

    @Test
    void usesTemplatesWhenTheModelFails() {
        GeneratedCopy copy = copy(GeneratedCopy.Generator.TEMPLATE);
        when(llm.generate(any())).thenThrow(new TextGenerationException("provider returned HTTP 503"));
        when(templates.generate(REQUEST)).thenReturn(copy);

        assertThat(new FallbackTextGenerator(llm, templates).generate(REQUEST)).isSameAs(copy);
    }

    private static GeneratedCopy copy(GeneratedCopy.Generator generator) {
        return new GeneratedCopy("Headline", "Text", "Description", "Register", List.of(), generator);
    }
}
