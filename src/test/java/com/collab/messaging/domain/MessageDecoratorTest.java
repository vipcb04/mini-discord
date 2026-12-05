package com.collab.messaging.domain;

import com.collab.messaging.domain.decorator.MessageDecoratorPipeline;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MessageDecoratorTest {

    @Test
    void wrapsSpoilerMentionAndEditedBadgeInOrder() {
        String rendered = MessageDecoratorPipeline.render("Hey @42 check ||secret answer||!", true);
        assertThat(rendered).isEqualTo("Hey [[MENTION:42]] check [[SPOILER:secret answer]]! (đã chỉnh sửa)");
    }

    @Test
    void omitsEditedBadgeWhenNotEdited() {
        String rendered = MessageDecoratorPipeline.render("Normal message", false);
        assertThat(rendered).isEqualTo("Normal message");
    }

    @Test
    void formatsMarkdownBoldItalicStrikeAndInlineCode() {
        String rendered = MessageDecoratorPipeline.render("**bold** *italic* ~~old~~ `mvn test`", false);
        assertThat(rendered).isEqualTo("[[BOLD:bold]] [[ITALIC:italic]] [[STRIKE:old]] [[CODE:mvn test]]");
    }

    @Test
    void protectsAsterisksAndTildesInsideInlineCode() {
        String rendered = MessageDecoratorPipeline.render("Calc `2 * 3 * 4` and **sum**", false);
        assertThat(rendered).isEqualTo("Calc [[CODE:2 * 3 * 4]] and [[BOLD:sum]]");
    }
}
