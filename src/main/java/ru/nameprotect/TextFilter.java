package ru.nameprotect;

import net.minecraft.text.MutableText;
import net.minecraft.text.PlainTextContent;
import net.minecraft.text.Text;
import net.minecraft.text.TextContent;

public final class TextFilter {
    private TextFilter() {}

    public static Text apply(Text in) {
        if (in == null) return null;
        TextContent content = in.getContent();
        MutableText out;
        if (content instanceof PlainTextContent plain) {
            String filtered = ProtectConfig.filter(plain.string());
            out = Text.literal(filtered);
        } else {
            String raw = in.getString();
            String filtered = ProtectConfig.filter(raw);
            if (filtered.equals(raw)) {
                out = MutableText.of(content);
            } else {
                out = Text.literal(filtered);
            }
        }
        out.setStyle(in.getStyle());
        for (Text sibling : in.getSiblings()) {
            out.append(apply(sibling));
        }
        return out;
    }
}
