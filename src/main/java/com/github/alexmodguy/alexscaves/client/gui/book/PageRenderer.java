package com.github.alexmodguy.alexscaves.client.gui.book;

import com.github.alexmodguy.alexscaves.client.gui.book.widget.BookWidget;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.network.chat.Component;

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

    // TODO(26.2-render): MultiBufferSource and Font#drawInBatch/drawInBatch8xOutline were removed in 26.2. Page text was
    //  drawn into a GUI MultiBufferSource.BufferSource; this now needs the new SubmitNodeCollector / Font#prepareText
    //  pipeline (see GuiGraphicsExtractor PiP render states). The layout/link math below is preserved; the actual text
    //  and widget draws are stubbed until the book PiP render path is wired up. The CaveBookScreen caller currently
    //  passes a null collector while its 3D book model draw is itself stubbed.
    protected void renderPage(CaveBookScreen screen, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int mouseX, int mouseY, float partialTicks, boolean onFlippingPage) {
        int pgNumber = getDisplayPageNumber();

        if(entry != null){
            if(pgNumber == 1 && !entry.getTranslatableTitle().isEmpty()){
                Component title = Component.translatable(entry.getTranslatableTitle());
                poseStack.pushPose();
                int titleLength = Math.max(net.minecraft.client.Minecraft.getInstance().font.width(title), 1);
                float titleScale =  Math.min(135F / (float) titleLength, 2.5F);
                poseStack.translate(65, 7 - 5 * titleScale, 0);
                poseStack.scale(titleScale, titleScale, 1F);
                poseStack.translate(-titleLength / 2F, 0, 0);
                // TODO(26.2-render): font.drawInBatch8xOutline(title.getVisualOrderText(), 0, 0, 0XFFE7BF, 0XAA977F, ...)
                poseStack.popPose();
            }
            if (!entry.getEntryText().isEmpty()) {
                int startReadingAt = (pgNumber - 1) * CaveBookScreen.PAGE_SIZE_IN_LINES;
                printLinesFromEntry(net.minecraft.client.Minecraft.getInstance().font, poseStack, submitNodeCollector, entry, startReadingAt);
            }
            // TODO(26.2-render): page-number text draw (font.drawInBatch(String.valueOf(pgNumber), ...))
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
                    // TODO(26.2-render): font.drawInBatch(printLine, 0, (i - startReadingAt) * 10, TEXT_COLOR, ...)
                    for (BookLink bookLink : bookEntry.getEntryLinks()) {
                        if (bookLink.getLineNumber() == i) {
                            int fontWidth = font.width(printLine.substring(0, bookLink.getCharacterStartsAt()));
                            Component component = Component.literal(bookLink.getDisplayText()).withStyle(ChatFormatting.UNDERLINE);
                            int linkColor = bookLink.isEnabled() ? bookLink.isHovered() ? CaveBookScreen.TEXT_LINK_HOVER_COLOR : CaveBookScreen.TEXT_LINK_COLOR : CaveBookScreen.TEXT_LINK_LOCKED_COLOR;
                            // TODO(26.2-render): font.drawInBatch(component, fontWidth, (i - startReadingAt) * 10, linkColor, ...)
                        }
                    }
                }
            }
        }
    }
}
