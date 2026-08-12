package com.github.alexmodguy.alexscaves.client.gui.book;

import com.github.alexmodguy.alexscaves.client.gui.book.widget.BookWidget;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;

public class PageRenderer {

    public boolean enteringNewPageFlag;
    public boolean leavingNewPageFlag;
    private int relativePageNumber;
    private int entryPageNumber;

    private BookEntry entry;


    public PageRenderer(int relativePageNumber) {
        this.relativePageNumber = relativePageNumber;
    }

    public void setEntryPageNumber(int entryPageNumber) {
        this.entryPageNumber = entryPageNumber;
    }

    public int getDisplayPageNumber() {
        int i = relativePageNumber;
        if (enteringNewPageFlag) {
            i -= 2;
        }
        if (leavingNewPageFlag) {
            i += 2;
        }
        return 1 + i + (entryPageNumber * 2);
    }

    public void setEntry(BookEntry entry) {
        this.entry = entry;
    }

    /**
     * Font#drawInBatch and drawInBatch8xOutline are gone in 26.2; text is submitted like any other geometry,
     * through {@code SubmitNodeCollector#submitText}, whose last argument is the 8x outline colour. Every colour
     * here goes through {@link ARGB#opaque}: 26.2's Font lost its implicit alpha fixup, so a bare RGB constant
     * has alpha 0 and draws fully transparent.
     */
    protected void renderPage(CaveBookScreen screen, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int mouseX, int mouseY, float partialTicks, boolean onFlippingPage) {
        int pgNumber = getDisplayPageNumber();
        Font font = Minecraft.getInstance().font;
        com.github.alexmodguy.alexscaves.client.render.ACRenderDebug.log("book/renderPage", "pg=" + pgNumber + " entry=" + (entry == null ? "NULL" : "ok") + " lines=" + (entry == null ? -1 : entry.getEntryText().size()) + " widgets=" + (entry == null ? -1 : entry.getWidgets().length));

        if(entry != null){
            if(pgNumber == 1 && !entry.getTranslatableTitle().isEmpty()){
                Component title = Component.translatable(entry.getTranslatableTitle());
                poseStack.pushPose();
                int titleLength = Math.max(font.width(title), 1);
                float titleScale =  Math.min(135F / (float) titleLength, 2.5F);
                poseStack.translate(65, 7 - 5 * titleScale, 0);
                poseStack.scale(titleScale, titleScale, 1F);
                poseStack.translate(-titleLength / 2F, 0, 0);
                submitNodeCollector.submitText(poseStack, 0, 0, title.getVisualOrderText(), false,
                        Font.DisplayMode.POLYGON_OFFSET, LightCoordsUtil.FULL_BRIGHT, ARGB.opaque(0XFFE7BF), 0, ARGB.opaque(0XAA977F));
                poseStack.popPose();
            }
            if (!entry.getEntryText().isEmpty()) {
                int startReadingAt = (pgNumber - 1) * CaveBookScreen.PAGE_SIZE_IN_LINES;
                printLinesFromEntry(font, poseStack, submitNodeCollector, entry, startReadingAt);
            }
            submitNodeCollector.submitText(poseStack, 60, 155, Component.literal(String.valueOf(pgNumber)).getVisualOrderText(),
                    false, Font.DisplayMode.POLYGON_OFFSET, LightCoordsUtil.FULL_BRIGHT, ARGB.opaque(CaveBookScreen.TEXT_COLOR), 0, 0);
            for (BookWidget widget : entry.getWidgets()) {
                if (widget.getDisplayPage() == pgNumber) {
                    widget.render(poseStack, submitNodeCollector, partialTicks, onFlippingPage);
                }
            }
        }
    }

    private void printLinesFromEntry(Font font, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, BookEntry bookEntry, int startReadingAt) {
        if (startReadingAt >= 0) {
            for (int i = startReadingAt; i < startReadingAt + CaveBookScreen.PAGE_SIZE_IN_LINES; i++) {
                if (bookEntry.getEntryText().size() > i) {
                    String printLine = bookEntry.getEntryText().get(i);
                    float y = (i - startReadingAt) * 10;
                    submitNodeCollector.submitText(poseStack, 0, y, Component.literal(printLine).getVisualOrderText(), false,
                            Font.DisplayMode.POLYGON_OFFSET, LightCoordsUtil.FULL_BRIGHT, ARGB.opaque(CaveBookScreen.TEXT_COLOR), 0, 0);
                    for (BookLink bookLink : bookEntry.getEntryLinks()) {
                        if (bookLink.getLineNumber() == i) {
                            int fontWidth = font.width(printLine.substring(0, bookLink.getCharacterStartsAt()));
                            Component component = Component.literal(bookLink.getDisplayText()).withStyle(ChatFormatting.UNDERLINE);
                            int linkColor = bookLink.isEnabled() ? bookLink.isHovered() ? CaveBookScreen.TEXT_LINK_HOVER_COLOR : CaveBookScreen.TEXT_LINK_COLOR : CaveBookScreen.TEXT_LINK_LOCKED_COLOR;
                            submitNodeCollector.submitText(poseStack, fontWidth, y, component.getVisualOrderText(), false,
                                    Font.DisplayMode.POLYGON_OFFSET, LightCoordsUtil.FULL_BRIGHT, ARGB.opaque(linkColor), 0, 0);
                        }
                    }
                }
            }
        }
    }
}
