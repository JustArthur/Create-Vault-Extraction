package net.suaptinstallkuma.create_vault_extraction.client.config;

import com.google.common.collect.ImmutableList;
import me.shedaniel.clothconfig2.gui.entries.TooltipListEntry;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class ActionButtonEntry extends TooltipListEntry<Object> {

    private static final int BUTTON_WIDTH = 150;

    private final Button button;
    private final List<AbstractWidget> widgets;
    private final BooleanSupplier enabledSupplier;

    public ActionButtonEntry(Component fieldName, Component buttonLabel, BooleanSupplier enabledSupplier,
                              Supplier<Optional<Component[]>> tooltipSupplier, Consumer<ActionButtonEntry> onPress) {
        super(fieldName, tooltipSupplier);
        this.enabledSupplier = enabledSupplier;
        this.button = Button.builder(buttonLabel, btn -> onPress.accept(this)).build();
        this.widgets = ImmutableList.of(button);
    }

    @Override
    public List<? extends GuiEventListener> children() {
        return widgets;
    }

    @Override
    public List<? extends NarratableEntry> narratables() {
        return widgets;
    }

    @Override
    public Optional<Object> getValue() {
        return Optional.empty();
    }

    @Override
    public Optional<Object> getDefaultValue() {
        return Optional.empty();
    }

    @Override
    public void save() {
    }

    @Override
    public void render(GuiGraphics graphics, int index, int y, int x, int entryWidth, int entryHeight, int mouseX, int mouseY, boolean isHovered, float delta) {
        super.render(graphics, index, y, x, entryWidth, entryHeight, mouseX, mouseY, isHovered, delta);
        button.active = enabledSupplier.getAsBoolean();
        button.setWidth(BUTTON_WIDTH);
        button.setX(x + entryWidth - BUTTON_WIDTH);
        button.setY(y);
        button.render(graphics, mouseX, mouseY, delta);
    }
}
