package com.github.alexmodguy.alexscaves.client.gui;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.server.inventory.SpelunkeryTableMenu;
import com.github.alexmodguy.alexscaves.server.item.ACItemRegistry;
import com.github.alexmodguy.alexscaves.server.item.CaveInfoItem;
import com.github.alexmodguy.alexscaves.server.message.SpelunkeryTableChangeMessage;
import com.github.alexmodguy.alexscaves.server.misc.ACSoundRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.Vec3;
import org.apache.commons.io.IOUtils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.util.*;

public class SpelunkeryTableScreen extends AbstractContainerScreen<SpelunkeryTableMenu> {

    protected static final Style GLYPH_FONT = Style.EMPTY
            .withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath("minecraft", "alt")));

    public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID,
            "textures/gui/spelunkery_table.png");
    public static final Identifier TABLET_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID,
            "textures/gui/spelunkery_table_tablet.png");
    public static final Identifier WIDGETS_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID,
            "textures/gui/spelunkery_table_widgets.png");
    public static final Identifier DEFAULT_WORDS = Identifier.fromNamespaceAndPath(AlexsCaves.MODID,
            "minigame/en_us/magnetic_caves.txt");
    private int tickCount = 0;

    private int attemptsLeft = 0;

    private boolean draggingMagnify = false;

    private float magnifyPosX;
    private float magnifyPosY;

    private float prevMagnifyPosX;
    private float prevMagnifyPosY;

    private int lastMouseX;
    private int lastMouseY;

    private Identifier prevWordsFile = null;
    private List<SpelunkeryTableWordButton> wordButtons = new ArrayList<>();
    private SpelunkeryTableWordButton targetWordButton = null;
    private int highlightColor = 0XFFFFFF;
    private int level = 0;
    private boolean finishedLevel;

    private float prevPassLevelProgress = 0;
    private float passLevelProgress = 0;

    private int tutorialStep = 0;
    private boolean hasClickedLens = false;
    private boolean doneWithTutorial = false;
    private boolean invalidTablet = false;
    private ItemStack lastTablet;

    private Random random = new Random();

    public SpelunkeryTableScreen(SpelunkeryTableMenu menu, Inventory inventory, Component name) {
        super(menu, inventory, name, 208, 256);
        this.titleLabelX = this.imageWidth / 2;
    }

    // Forge/NeoForge add getGuiLeft()/getGuiTop() to AbstractContainerScreen; vanilla exposes only the protected
    // leftPos/topPos fields. AC's widgets (SpelunkeryTableWordButton) read these, so we surface them here for both
    // loaders (accessible because this subclass can see the protected fields).
    public int getGuiLeft() {
        return this.leftPos;
    }

    public int getGuiTop() {
        return this.topPos;
    }

    protected void init() {
        super.init();
        this.leftPos = (this.width - this.imageWidth) / 2;
        magnifyPosX = this.leftPos + 170;
        prevMagnifyPosX = magnifyPosX;
        magnifyPosY = this.topPos + 130;
        prevMagnifyPosY = magnifyPosY;
        for (SpelunkeryTableWordButton button : wordButtons) {
            this.addRenderableWidget(button);
        }
    }

    @Override
    public void extractContents(GuiGraphicsExtractor guiGraphics, int x, int y, float partialTick) {
        this.renderBg(guiGraphics, partialTick, x, y);
        super.extractContents(guiGraphics, x, y, partialTick);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int x, int y, float partialTick) {
        super.extractRenderState(guiGraphics, x, y, partialTick);
        this.renderMagnify(guiGraphics, partialTick);
        this.renderTutorialMarker(guiGraphics, x, y);
        this.renderDescText(guiGraphics);
        this.renderTabletText(guiGraphics);
    }

    private void renderDescText(GuiGraphicsExtractor guiGraphics) {
        int i = this.leftPos - 58;
        int j = this.topPos;
        if (invalidTablet) {
            Component badTablet = Component.translatable("alexscaves.container.spelunkery_table.bad_tablet");
            //26.2 dropped Font's implicit alpha fixup, so a bare rgb colour draws fully transparent
            guiGraphics.text(font, badTablet, leftPos + 105 - (font.width(badTablet) / 2), j + 60, ARGB.opaque(0X000000),
                    false);
            // Invalid tablet display simplified for 1.21 - uses DataComponents instead of NBT

        } else if (targetWordButton != null && hasTablet() && hasPaper()) {
            Component find = Component.translatable("alexscaves.container.spelunkery_table.find");
            Component attempts = Component.translatable("alexscaves.container.spelunkery_table.attempts");
            guiGraphics.text(font, find, i + 20 - (font.width(find) / 2), j + 20, ARGB.opaque(0X99876C), false);
            guiGraphics.text(font, targetWordButton.getNormalText(),
                    i + 20 - (font.width(targetWordButton.getNormalText()) / 2), j + 35, ARGB.opaque(highlightColor),
                    false);
            guiGraphics.text(font, attempts, i + 20 - (font.width(attempts) / 2), j + 60, ARGB.opaque(0X99876C), false);
            int tallySpace = 0;
            for (int tally = 1; tally <= attemptsLeft; tally++) {
                if (tally % 5 == 0) {
                    guiGraphics.blit(RenderPipelines.GUI_TEXTURED, WIDGETS_TEXTURE, i + 10 + tallySpace - 22, j + 70, 3, 52, 27, 14, 256, 256);
                    tallySpace += 7;
                } else {
                    guiGraphics.blit(RenderPipelines.GUI_TEXTURED, WIDGETS_TEXTURE, i + 10 + tallySpace, j + 70, 0, 52, 3, 14, 256, 256);
                    guiGraphics.blit(RenderPipelines.GUI_TEXTURED, WIDGETS_TEXTURE, i + 10 + tallySpace, j + 70, 0, 52, 3, 14, 256, 256);
                    tallySpace += 4;
                }
            }
        }
    }

    private void renderTabletText(GuiGraphicsExtractor guiGraphics) {
        float partialTick = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float x = getMagnifyPosX(partialTick);
        float y = getMagnifyPosY(partialTick);
        if (hasTablet()) {
            guiGraphics.pose().pushMatrix();
            for (SpelunkeryTableWordButton tableWordButton : wordButtons) {
                tableWordButton.renderTranslationText(tickCount, highlightColor, guiGraphics, font, x + 5, x + 32,
                        y + 6, y + 32);
            }
            guiGraphics.pose().popMatrix();
        }
    }

    private void renderTutorialMarker(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY) {
        if (isFirstTimeUsing() && tutorialStep < 6) {
            int i = this.leftPos;
            int j = this.topPos;
            int exclaimX = 0;
            int exclaimY = 0;
            if (tutorialStep == 0) {
                exclaimX = 54;
                exclaimY = 143;
                if (mouseX > i + exclaimX - 5 && mouseY > j + exclaimY - 5 && mouseX < i + exclaimX + 15
                        && mouseY < j + exclaimY + 15) {
                    Component tabletName = Component.translatable(ACItemRegistry.CAVE_TABLET.get().getDescriptionId())
                            .withStyle(ChatFormatting.BOLD).withStyle(ChatFormatting.YELLOW);
                    List<Component> step1Tooltip = List.of(
                            Component.translatable("alexscaves.container.spelunkery_table.slot_info_tablet_0",
                                    tabletName).withStyle(ChatFormatting.GRAY),
                            Component.translatable("alexscaves.container.spelunkery_table.slot_info_tablet_1")
                                    .withStyle(ChatFormatting.GRAY));
                    guiGraphics.setComponentTooltipForNextFrame(font, step1Tooltip, mouseX, mouseY);
                }
            } else if (tutorialStep == 1) {
                exclaimX = 74;
                exclaimY = 143;
                if (mouseX > i + exclaimX - 5 && mouseY > j + exclaimY - 5 && mouseX < i + exclaimX + 15
                        && mouseY < j + exclaimY + 15) {
                    Component paperName = Component.translatable(Items.PAPER.getDescriptionId())
                            .withStyle(ChatFormatting.BOLD).withStyle(ChatFormatting.WHITE);
                    List<Component> step1Tooltip = List.of(
                            Component.translatable("alexscaves.container.spelunkery_table.slot_info_paper", paperName)
                                    .withStyle(ChatFormatting.GRAY));
                    guiGraphics.setComponentTooltipForNextFrame(font, step1Tooltip, mouseX, mouseY);
                }
            } else if (tutorialStep == 2) {
                exclaimX = 170;
                exclaimY = 23;
                if (mouseX > i + exclaimX - 5 && mouseY > j + exclaimY - 5 && mouseX < i + exclaimX + 15
                        && mouseY < j + exclaimY + 15) {
                    List<Component> step1Tooltip = List
                            .of(Component.translatable("alexscaves.container.spelunkery_table.translate")
                                    .withStyle(ChatFormatting.GRAY));
                    guiGraphics.setComponentTooltipForNextFrame(font, step1Tooltip, mouseX, mouseY);
                }
            } else if (tutorialStep == 3) {
                exclaimX = 185;
                exclaimY = 140;
                if (mouseX > i + exclaimX - 5 && mouseY > j + exclaimY - 5 && mouseX < i + exclaimX + 15
                        && mouseY < j + exclaimY + 15) {
                    List<Component> step1Tooltip = List
                            .of(Component.translatable("alexscaves.container.spelunkery_table.glass")
                                    .withStyle(ChatFormatting.GRAY));
                    guiGraphics.setComponentTooltipForNextFrame(font, step1Tooltip, mouseX, mouseY);
                }
            } else if (tutorialStep == 4) {
                exclaimX = -15;
                exclaimY = 15;
                if (mouseX > i + exclaimX - 5 && mouseY > j + exclaimY - 5 && mouseX < i + exclaimX + 15
                        && mouseY < j + exclaimY + 15) {
                    List<Component> step1Tooltip = List
                            .of(Component.translatable("alexscaves.container.spelunkery_table.guess_name")
                                    .withStyle(ChatFormatting.GRAY));
                    guiGraphics.setComponentTooltipForNextFrame(font, step1Tooltip, mouseX, mouseY);
                }
            } else if (tutorialStep == 5) {
                exclaimX = 35;
                exclaimY = 142;
                if (mouseX > i + exclaimX - 5 && mouseY > j + exclaimY - 5 && mouseX < i + exclaimX + 15
                        && mouseY < j + exclaimY + 15) {
                    Component scrollName = Component.translatable(ACItemRegistry.CAVE_CODEX.get().getDescriptionId())
                            .withStyle(ChatFormatting.BOLD).withStyle(ChatFormatting.YELLOW);
                    int toDoLevels = Math.max(0, 3 - level);
                    List<Component> step1Tooltip = List.of(Component
                            .translatable(toDoLevels == 1 ? "alexscaves.container.spelunkery_table.level"
                                    : "alexscaves.container.spelunkery_table.levels", toDoLevels, scrollName)
                            .withStyle(ChatFormatting.GRAY));
                    guiGraphics.setComponentTooltipForNextFrame(font, step1Tooltip, mouseX, mouseY);
                }
            }
            guiGraphics.blit(RenderPipelines.GUI_TEXTURED, WIDGETS_TEXTURE, i + exclaimX, j + exclaimY, tickCount % 20 < 10 ? 7 : 0, 70, 7, 16, 256, 256);

        }
    }

    public float getMagnifyPosX(float f) {
        return prevMagnifyPosX + (magnifyPosX - prevMagnifyPosX) * f;
    }

    public float getMagnifyPosY(float f) {
        return prevMagnifyPosY + (magnifyPosY - prevMagnifyPosY) * f;
    }

    /**
     * NOTE(26.2-render): the lens' two z levels are gone and cannot be restored. 1.21.1 drew it as a hand-built
     * POSITION_TEX quad at {@code zOffset = draggingMagnify ? 500 : 200}, which layered it above the base GUI
     * and the slots either way, but above the carried item stack (drawn at z 232) and the tooltips (400) only
     * while it was being dragged. 26.2 has no per-quad depth in a GUI at all — {@code guiGraphics.pose()} is a
     * {@code Matrix3x2fStack} and {@code GuiRenderState} orders overlapping elements purely by submission order,
     * with {@code nextStratum} the one manual lift. This draw is submitted after {@code super.extractRenderState},
     * which is after vanilla's carried-item stratum, so the lens now sits above the carried stack in both states:
     * the two levels collapse onto the old 500. The 400 half is unreachable no matter how it is submitted, since
     * 26.2 tooltips are deferred to {@code extractDeferredElements} and that runs after every stratum.
     */
    private void renderMagnify(GuiGraphicsExtractor guiGraphics, float partialTick) {
        float actualPartialTick = Minecraft.getInstance().getDeltaTracker().getRealtimeDeltaTicks();
        // The position goes on the pose instead of into the blit's int x/y: the original fed float vertices, and
        // the lens chases the cursor by up to 20 px a tick, so rounding it to whole pixels put a visible stutter
        // on the follow. RenderPipelines.GUI_TEXTURED is position_tex_color with TRANSLUCENT blend, so the glass
        // stays see-through - the word translations renderTabletText draws over it afterwards still read.
        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(getMagnifyPosX(actualPartialTick), getMagnifyPosY(actualPartialTick));
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, WIDGETS_TEXTURE, 0, 0, 0, 14, 38, 38, 256, 256);
        guiGraphics.pose().popMatrix();
    }

    protected void renderBg(GuiGraphicsExtractor guiGraphics, float f, int x, int y) {
        int i = this.leftPos;
        int j = this.topPos;
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, i, j, 0, 0, this.imageWidth, this.imageHeight, 256, 256);
        for (int bulb = 0; bulb < Math.min(level, 3); bulb++) {
            guiGraphics.blit(RenderPipelines.GUI_TEXTURED, WIDGETS_TEXTURE, i + 92 + bulb * 15, j + 143, 0, 0, 13, 14, 256, 256);
        }
        if (hasPaper()) {
            guiGraphics.blit(RenderPipelines.GUI_TEXTURED, WIDGETS_TEXTURE, i - 80, j + 10, 176, 0, 80, 149, 256, 256);
        }
        int tablet = hasTablet() ? attemptsLeft <= 1 ? 2 : 1 : 0;
        if (tablet > 0) {
            guiGraphics.blit(RenderPipelines.GUI_TEXTURED, TABLET_TEXTURE, i + 20, j + 19, 0, (tablet - 1) * 121, 168, 120, 256, 256);
        }
    }

    public boolean hasTablet() {
        return menu.getSlot(0).hasItem() && menu.getSlot(0).getItem().is(ACItemRegistry.CAVE_TABLET.get());
    }

    public boolean hasPaper() {
        return menu.getSlot(1).hasItem() && menu.getSlot(1).getItem().is(Items.PAPER);
    }

    public boolean isFirstTimeUsing() {
        return !AlexsCaves.PROXY.isSpelunkeryTutorialComplete();
    }

    protected void containerTick() {
        tickCount++;
        if (lastTablet == null && hasTablet()) {
            lastTablet = menu.getSlot(0).getItem();
        } else if (lastTablet != null && hasTablet() && lastTablet != menu.getSlot(0).getItem()) {
            lastTablet = menu.getSlot(0).getItem();
            invalidTablet = false;
            fullResetWords();
        }
        this.prevMagnifyPosX = magnifyPosX;
        this.prevMagnifyPosY = magnifyPosY;
        this.prevPassLevelProgress = passLevelProgress;
        int targetMagnifyX;
        int targetMagnifyY;
        int maxDistance;
        if (draggingMagnify) {
            targetMagnifyX = lastMouseX - 19;
            targetMagnifyY = lastMouseY - 19;
            maxDistance = 15;
        } else {
            targetMagnifyX = this.leftPos + 170;
            targetMagnifyY = this.topPos + 130;
            maxDistance = 20;
        }
        Vec3 vec3 = new Vec3(targetMagnifyX - this.magnifyPosX, targetMagnifyY - this.magnifyPosY, 0.0);
        if (vec3.length() > maxDistance) {
            vec3 = vec3.normalize().scale(maxDistance);
        }
        this.magnifyPosX += vec3.x;
        this.magnifyPosY += vec3.y;

        if (finishedLevel && passLevelProgress < 10.0F) {
            passLevelProgress += 0.5F;
        }
        if (!finishedLevel && passLevelProgress > 0.0F) {
            passLevelProgress -= 0.5F;
        }
        boolean resetTabletFromWin = finishedLevel && passLevelProgress >= 10.0F && attemptsLeft > 0;
        if (!menu.getSlot(0).hasItem()) {
            prevWordsFile = null;
            invalidTablet = false;
        } else if (prevWordsFile == null || resetTabletFromWin) {
            prevWordsFile = getWordsForItem(menu.getSlot(0).getItem());
            if (prevWordsFile == null) {
                clearWordWidgets();
            } else {
                finishedLevel = false;
                generateWords(prevWordsFile);
            }
        }
        int currentColor = menu.getHighlightColor(Minecraft.getInstance().level);
        if (currentColor != -1) {
            highlightColor = currentColor;
        }
        if (resetTabletFromWin && level >= 3) {
            doneWithTutorial = true;
            menu.setTutorialComplete(Minecraft.getInstance().player, true);
            com.github.alexmodguy.alexscaves.platform.Network.sendToServer(new SpelunkeryTableChangeMessage(true));
            level = 0;
            fullResetWords();
        } else if (finishedLevel && passLevelProgress >= 10.0F && attemptsLeft <= 0) {
            level = 0;
            com.github.alexmodguy.alexscaves.platform.Network.sendToServer(new SpelunkeryTableChangeMessage(false));
            fullResetWords();
            Minecraft.getInstance().setScreenAndShow(null);
        }
        if (!hasTablet() && !wordButtons.isEmpty()) {
            clearWordWidgets();
        }
        if (doneWithTutorial) {
            tutorialStep = 6;
        } else if (!hasTablet()) {
            tutorialStep = 0;
        } else if (!hasPaper()) {
            tutorialStep = 1;
        } else if (attemptsLeft == 5 && level == 0) {
            tutorialStep = 2;
        } else if (!hasClickedLens) {
            tutorialStep = 3;
        } else if (level == 0) {
            tutorialStep = 4;
        } else {
            tutorialStep = 5;
        }
    }

    public void fullResetWords() {
        clearWordWidgets();
        prevWordsFile = getWordsForItem(menu.getSlot(0).getItem());
        if (prevWordsFile != null) {
            generateWords(prevWordsFile);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        boolean prev = super.mouseDragged(event, dx, dy);
        //1.21.1's AbstractContainerScreen#mouseDragged returned true from every branch, so gating the lens on it
        //worked there. 26.2 only returns true over a slot or while carrying a stack, and otherwise defers to a
        //focused child - dragging empty GUI space now reports false, which left the lens impossible to pick up.
        lastMouseX = (int) event.x();
        lastMouseY = (int) event.y();
        if (!draggingMagnify && lastMouseX >= this.magnifyPosX && lastMouseX <= this.magnifyPosX + 38
                && lastMouseY >= this.magnifyPosY && lastMouseY <= this.magnifyPosY + 38) {
            draggingMagnify = true;
            if (tutorialStep > 2) {
                hasClickedLens = true;
            }
        }
        return prev || draggingMagnify;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        draggingMagnify = false;
        return super.mouseReleased(event);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor guiGraphics, int x, int y) {
        guiGraphics.text(font, this.title, this.titleLabelX - (font.width(title) / 2), this.titleLabelY,
                ARGB.opaque(4210752), false);
    }

    private Identifier getWordsForItem(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem() != ACItemRegistry.CAVE_TABLET.get()) {
            return null;
        }
        String s1 = getMinigameStr(stack) + ".txt";
        String lang = Minecraft.getInstance().getLanguageManager().getSelected().toLowerCase();
        Identifier resourceLocation = Identifier.fromNamespaceAndPath(AlexsCaves.MODID,
                "minigame/" + lang + "/" + s1);
        try {
            InputStream is = Minecraft.getInstance().getResourceManager().open(resourceLocation);
            is.close();
        } catch (Exception var4) {
            AlexsCaves.LOGGER.warn("Could not find language file for translation, defaulting to english");
            resourceLocation = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "minigame/en_us/" + s1);
        }
        return resourceLocation;
    }

    private String getMinigameStr(ItemStack stack) {
        ResourceKey<Biome> biomeResourceKey = CaveInfoItem.getCaveBiome(stack);
        return biomeResourceKey == null ? "magnetic_caves" : biomeResourceKey.identifier().getPath();
    }

    private void clearWordWidgets() {
        for (SpelunkeryTableWordButton button : wordButtons) {
            this.removeWidget(button);
        }
        wordButtons.clear();
    }

    private void addWordWidget(SpelunkeryTableWordButton button) {
        wordButtons.add(button);
        this.addRenderableWidget(button);
    }

    private void generateWords(Identifier file) {
        clearWordWidgets();
        List<String> allWords;
        try {
            BufferedReader bufferedreader = Minecraft.getInstance().getResourceManager().openAsReader(file);
            allWords = IOUtils.readLines(bufferedreader);
        } catch (IOException e) {
            allWords = new ArrayList<>();
            this.invalidTablet = true;
            AlexsCaves.LOGGER.error("Could not load in spelunkery minigame file {}", file);
        }
        int maxWidth = 160;
        int maxLines = 8;
        int wordLines = 0;
        int wordLineWidth = 0;
        int letterWidth = 6;
        Collections.shuffle(allWords);
        while (wordLines < maxLines && !allWords.isEmpty()) {
            MutableComponent component = Component.literal(allWords.remove(0));
            int maxWordWidth = component.getString().length() * letterWidth;
            while (wordLineWidth + maxWordWidth + 30 < maxWidth && !allWords.isEmpty()) {
                component = Component.literal(allWords.remove(0).toUpperCase());
                maxWordWidth = component.getString().length() * letterWidth;
                SpelunkeryTableWordButton tableWordButton = new SpelunkeryTableWordButton(this, this.font,
                        25 + wordLineWidth, 25 + 12 * wordLines, maxWordWidth, 12, component.withStyle(Style.EMPTY));
                this.addWordWidget(tableWordButton);
                wordLineWidth += maxWordWidth;
            }
            wordLineWidth = 0;
            wordLines++;
        }
        if (!wordButtons.isEmpty()) {
            if (Minecraft.getInstance().level != null) {
                targetWordButton = wordButtons.size() <= 1 ? wordButtons.get(0)
                        : wordButtons.get(random.nextInt(wordButtons.size()));
            }
            attemptsLeft = 5;
        } else {
            targetWordButton = null;
        }
    }

    public int getHighlightColor() {
        return highlightColor;
    }

    public void onClickWord(SpelunkeryTableWordButton tableWordButton) {
        if (finishedLevel) {
            return;
        }
        if (tableWordButton == targetWordButton) {
            level++;
            Minecraft.getInstance().getSoundManager()
                    .play(SimpleSoundInstance.forUI(level >= 3 ? ACSoundRegistry.SPELUNKERY_TABLE_SUCCESS_COMPLETE.get()
                            : ACSoundRegistry.SPELUNKERY_TABLE_SUCCESS.get(), 1.0F));
            finishedLevel = true;
        } else {
            if (attemptsLeft > 0) {
                attemptsLeft--;
            }
            if (attemptsLeft <= 1) {
                Minecraft.getInstance().getSoundManager()
                        .play(SimpleSoundInstance.forUI(ACSoundRegistry.SPELUNKERY_TABLE_CRACK.get(), 1.0F));
            } else {
                Minecraft.getInstance().getSoundManager()
                        .play(SimpleSoundInstance.forUI(ACSoundRegistry.SPELUNKERY_TABLE_ATTEMPT_FAIL.get(), 1.0F));
            }
            if (attemptsLeft <= 0) {
                finishedLevel = true;
            }
        }
    }

    public float getRevealWordsAmount(float partialTick) {
        if (finishedLevel) {
            return Math.min((prevPassLevelProgress + (passLevelProgress - prevPassLevelProgress) * partialTick) * 0.33F,
                    1F);
        } else {
            return 0.0F;
        }
    }

    public boolean isTargetWord(SpelunkeryTableWordButton tableWordButton) {
        return targetWordButton == tableWordButton;
    }

    private boolean hasClickedAnyWord() {
        boolean flag = false;
        for (SpelunkeryTableWordButton button : wordButtons) {
            if (!button.active) {
                flag = true;
            }
        }
        return flag;
    }

    public void onClose() {
        if (hasPaper() && hasTablet() && hasClickedAnyWord() && level < 3) {
            com.github.alexmodguy.alexscaves.platform.Network.sendToServer(new SpelunkeryTableChangeMessage(false));
        }
        super.onClose();
    }
}
