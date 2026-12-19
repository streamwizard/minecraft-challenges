package org.streamwizard.challenges.shared.ui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

/**
 * Clickable chat buttons that look like buttons: [Open], [Change], [Yes], so players see what to
 * click.
 */
public final class Buttons {

    private Buttons() {}

    /** Runs the command when clicked. */
    public static Component run(String label, NamedTextColor color, String command, String hover) {
        return button(label, color, ClickEvent.runCommand(command), hover);
    }

    /** Puts the command in the chat box when clicked, to add a value and press Enter. */
    public static Component type(String label, NamedTextColor color, String command, String hover) {
        return button(label, color, ClickEvent.suggestCommand(command), hover);
    }

    private static Component button(String label, NamedTextColor color, ClickEvent click, String hover) {
        return Component.text("[" + label + "]", color, TextDecoration.BOLD)
                .clickEvent(click)
                .hoverEvent(HoverEvent.showText(Component.text(hover)));
    }
}
