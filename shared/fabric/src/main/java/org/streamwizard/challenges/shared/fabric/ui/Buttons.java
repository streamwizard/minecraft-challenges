package org.streamwizard.challenges.shared.fabric.ui;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;

/**
 * Clickable chat buttons that look like buttons: [Open], [Change], [Start], so players see what
 * to click.
 */
public final class Buttons {

    private Buttons() {}

    /** Runs the command when clicked. */
    public static MutableComponent run(String label, ChatFormatting color, String command, String hover) {
        return button(label, color, new ClickEvent.RunCommand(command), hover);
    }

    /** Puts the command in the chat box when clicked, to add a value and press Enter. */
    public static MutableComponent type(String label, ChatFormatting color, String command, String hover) {
        return button(label, color, new ClickEvent.SuggestCommand(command), hover);
    }

    private static MutableComponent button(String label, ChatFormatting color, ClickEvent click, String hover) {
        return Component.literal("[" + label + "]").withStyle(s -> s
                .withColor(color)
                .withBold(true)
                .withClickEvent(click)
                .withHoverEvent(new HoverEvent.ShowText(Component.literal(hover))));
    }
}
