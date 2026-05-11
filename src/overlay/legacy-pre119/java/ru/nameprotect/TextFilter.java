package ru.nameprotect;

import net.minecraft.text.LiteralText;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

public final class TextFilter {
    private TextFilter() {}

    public static Text apply(Text in) {
        if (in == null) return null;
        String raw = in.getString();
        if (raw == null || raw.isEmpty()) return in;
        String filtered = ProtectConfig.filter(raw);
        if (filtered.equals(raw)) return in;
        MutableText out = new LiteralText(filtered);
        if (in.getStyle() != null) {
            out.setStyle(in.getStyle());
        }
        return out;
    }
}
