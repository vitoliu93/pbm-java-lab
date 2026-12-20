package com.pbm.member.mapper;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class MapperXmlTest {

    @Test
    @DisplayName("Mapper XML 里不允许出现 ${}，防止 SQL 注入")
    void noStringSubstitution() throws Exception {
        Resource[] files = new PathMatchingResourcePatternResolver().getResources("classpath:mapper/*.xml");

        assertThat(files).isNotEmpty();
        for (Resource file : files) {
            assertThat(file.getContentAsString(StandardCharsets.UTF_8))
                    .as(file.getFilename())
                    .doesNotContain("${");
        }
    }
}
