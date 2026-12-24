package dev.frostbound.tale;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;

/** What somebody has painted on a sign. The words are in the language file; tools/assets/sweet_words.py writes them. */
public final class LoreSigns {
    public static void write(SignBlockEntity sign, String key) {
        List<Component> lines = new ArrayList<>();
        for (int k = 1; k <= SignText.LINES; k++) lines.add(Component.translatable("sign.frostbound." + key + "." + k));
        SignText text = new SignText(lines, lines, DyeColor.BLACK, false);
        sign.applyComponents(DataComponentMap.EMPTY, DataComponentPatch.builder().set(DataComponents.SIGN_TEXT_FRONT, text).set(DataComponents.SIGN_TEXT_BACK, text).build());
    }

    private LoreSigns() {}
}
