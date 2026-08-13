package com.github.alexmodguy.alexscaves.client.gui.book;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.CaveBookModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACRenderDebug;
import com.github.alexmodguy.alexscaves.mixin.client.GuiGraphicsExtractorAccessor;
import com.github.alexmodguy.alexscaves.server.misc.ACSoundRegistry;
import com.github.alexmodguy.alexscaves.server.misc.CaveBookProgress;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;

import javax.annotation.Nullable;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CaveBookScreen extends Screen {

    private static final CaveBookModel BOOK_MODEL = new CaveBookModel();
    private static final Identifier BOOK_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/gui/book/cave_book_model.png");
    public static final float MOUSE_LEAN_THRESHOLD = 0.75F;
    public static final int PAGE_SIZE_IN_LINES = 15;

    public static final int TEXT_COLOR = 0X826A41;
    public static final int TEXT_LINK_COLOR = 0X111111;
    public static final int TEXT_LINK_HOVER_COLOR = 0X0094FF;
    public static final int TEXT_LINK_LOCKED_COLOR = 0XD3C9AB;
    private final CaveBookProgress caveBookProgress;
    public boolean unlockTooltip;
    private boolean incrementingPage;
    private boolean decrementingPage;
    private float prevFlipProgress;
    private float flipProgress;
    private float prevOpenBookProgress;
    private float openBookProgress;
    private int tickCount = 0;
    private float flipSpeed = 0.1F;
    private int lastTurnClickTimestamp = -1;
    private boolean hoveringPageLeft;
    private boolean hoveringPageRight;
    protected Identifier prevEntryJSON = null;
    protected Identifier currentEntryJSON;
    protected Identifier nextEntryJSON;

    private BookEntry currentEntry;
    private BookEntry prevEntry;
    private BookEntry nextEntry;
    private int entryPageNumber = 0;
    private int lastEntryPageBeforeLinkClick = -1;
    private int closeBookForTicks;
    private PageRenderer prevLeftPageRenderer = new PageRenderer(-2);
    private PageRenderer prevRightPageRenderer = new PageRenderer(-1);
    private PageRenderer leftPageRenderer = new PageRenderer(0);
    private PageRenderer rightPageRenderer = new PageRenderer(1);
    private PageRenderer nextLeftPageRenderer = new PageRenderer(2);
    private PageRenderer nextRightPageRenderer = new PageRenderer(3);

    public CaveBookScreen(String openTo) {
        super(Component.translatable("item.alexscaves.cave_book"));
        caveBookProgress = CaveBookProgress.getCaveBookProgress(Minecraft.getInstance().player);
        currentEntryJSON = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, openTo);
        resetEntry();
    }

    public CaveBookScreen(){
        this("books/root.json");
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    public void init() {
    }

    @Override
    public void tick() {
        prevFlipProgress = flipProgress;
        prevOpenBookProgress = openBookProgress;
        tickCount++;
        if (flipProgress < 1F && (openBookProgress >= 1F) && (decrementingPage || incrementingPage)) {
            flipProgress = Math.min(1.0F, flipProgress + flipSpeed);
        } else {
            if (incrementingPage) {
                if(nextEntryJSON != null){
                    this.prevEntryJSON = this.currentEntryJSON;
                    this.currentEntryJSON = nextEntryJSON;
                    this.nextEntryJSON = null;
                    this.nextEntry = null;
                    resetEntry();
                }else{
                    entryPageNumber++;
                }
                incrementingPage = false;
                updatePageRenderers();
            }
            if (decrementingPage) {
                entryPageNumber--;
                if(entryPageNumber < 0 && prevEntry != null){
                    int i = lastEntryPageBeforeLinkClick == -1 ? 0 : lastEntryPageBeforeLinkClick;
                    lastEntryPageBeforeLinkClick = -1;
                    this.currentEntryJSON = prevEntryJSON;
                    resetEntry();

                    this.entryPageNumber = i;
                }
                decrementingPage = false;
                updatePageRenderers();
            }
            prevFlipProgress = flipProgress = 0;
        }
        if (isBookOpened()) {
            if(openBookProgress == 0F){
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ACSoundRegistry.CAVE_BOOK_OPEN.get(), 1.0F));
            }
            if(openBookProgress < 1F){
                openBookProgress += 0.1F;
            }
        }else{
            if(openBookProgress > 0F){
                openBookProgress = Math.max(openBookProgress - 0.15F, 0);
            }
            if(closeBookForTicks > 0){
                closeBookForTicks--;
            }
            if(closeBookForTicks == 0 && nextEntryJSON != null){
                this.prevEntryJSON = this.currentEntryJSON;
                this.currentEntryJSON = nextEntryJSON;
                this.nextEntryJSON = null;
                this.nextEntry = null;
                resetEntry();
            }
        }
    }

    public void resetEntry() {
        if (currentEntryJSON != null) {
            currentEntry = readBookEntry(currentEntryJSON);
            if(currentEntry != null){
                currentEntry.init(this);
            }
        }
        if(this.currentEntry != null && this.currentEntry.getParent() != null && !this.currentEntry.getParent().isEmpty()){
            this.prevEntryJSON = Identifier.parse(getBookFileDirectory() + this.currentEntry.getParent());
        }else{
            this.prevEntryJSON = null;
        }
        if (prevEntryJSON != null) {
            prevEntry = readBookEntry(prevEntryJSON);
            if(prevEntry != null){
                prevEntry.init(this);
            }
        }
        if (nextEntryJSON != null) {
            nextEntry = readBookEntry(nextEntryJSON);
            if(nextEntry != null){
                nextEntry.init(this);
            }
        }
        if (currentEntry != null) {
            entryPageNumber = 0;
        }
        updatePageRenderers();
    }

    public void updatePageRenderers() {
        boolean flag = prevEntryJSON != null && entryPageNumber == 0;
        int pgOffsetReturningFromLink = lastEntryPageBeforeLinkClick != -1 && entryPageNumber == 0 ? lastEntryPageBeforeLinkClick : 0;
        leftPageRenderer.setEntryPageNumber(entryPageNumber);
        leftPageRenderer.setEntry(currentEntry);
        rightPageRenderer.setEntryPageNumber(entryPageNumber);
        rightPageRenderer.setEntry(currentEntry);
        prevLeftPageRenderer.setEntryPageNumber(entryPageNumber + pgOffsetReturningFromLink);
        prevLeftPageRenderer.setEntry(entryPageNumber == 0 && prevEntry != null ? prevEntry : currentEntry);
        prevRightPageRenderer.setEntryPageNumber(entryPageNumber + pgOffsetReturningFromLink);
        prevRightPageRenderer.setEntry(entryPageNumber == 0 && prevEntry != null ? prevEntry : currentEntry);
        nextLeftPageRenderer.setEntryPageNumber(entryPageNumber);
        nextLeftPageRenderer.setEntry(nextEntryJSON != null ? nextEntry : currentEntry);
        nextRightPageRenderer.setEntryPageNumber(entryPageNumber);
        nextRightPageRenderer.setEntry(nextEntryJSON != null ? nextEntry : currentEntry);
        if(nextEntryJSON != null){
            nextLeftPageRenderer.enteringNewPageFlag = true;
            nextRightPageRenderer.enteringNewPageFlag = true;
        }else{
            nextLeftPageRenderer.enteringNewPageFlag = false;
            nextRightPageRenderer.enteringNewPageFlag = false;
        }
        if(flag){
            prevLeftPageRenderer.leavingNewPageFlag = true;
            prevRightPageRenderer.leavingNewPageFlag = true;
        }else{
            prevLeftPageRenderer.leavingNewPageFlag = false;
            prevRightPageRenderer.leavingNewPageFlag = false;
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        guiGraphics.fillGradient(0, 0, this.width, this.height, -1072689136, -804253680);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float fakePartialTickThatsZeroForSomeReason) {
        float partialTick = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float ageInTicks = tickCount + partialTick;
        float openGuiAmount = Math.min(ageInTicks, 5F) / 5F;
        float invOpenGuiAmount = 1F - openGuiAmount;
        float openBookAmount = prevOpenBookProgress + (openBookProgress - prevOpenBookProgress) * partialTick;
        float bookScale = 221 - invOpenGuiAmount * 180F;
        float flip = prevFlipProgress + (flipProgress - prevFlipProgress) * partialTick;
        float pageAngle = (float) Math.PI * (incrementingPage ? 1F - flip : flip);
        float pageFlipBump = (float) Math.sin(flip * Math.PI);
        float pageUp = incrementingPage ? 1F - flip : 0.0F;
        int i = this.width / 2;
        int j = this.height / 2;
        float mouseLeanX = (mouseX - i) / (float) bookScale;
        float mouseLeanY = (mouseY - j) / (float) bookScale;
        this.hoveringPageLeft = mouseLeanX < -MOUSE_LEAN_THRESHOLD && canGoLeft();
        this.hoveringPageRight = mouseLeanX > MOUSE_LEAN_THRESHOLD && canGoRight();
        // 26.2 draws 3D content in a GUI by rendering it offscreen and blitting the result, so the whole book —
        // model, pages and widgets — is submitted as a picture-in-picture state and drawn later, from
        // ACBookRenderer.renderToTexture, which calls renderBook below. The state has to carry every animation
        // value computed here, because that pass sees only the state.
        ACRenderDebug.log("book/submitState", "screen=" + this.width + "x" + this.height + " tick=" + tickCount
                + " openGui=" + openGuiAmount + " bookScale=" + bookScale + " entry=" + (currentEntry == null ? "NULL" : "ok")
                + " opened=" + isBookOpened());
        ((GuiGraphicsExtractorAccessor) guiGraphics).ac_getGuiRenderState().addPicturesInPictureState(
                new ACBookRenderState(this, openGuiAmount, openBookAmount, pageAngle, pageUp, pageFlipBump, flip,
                        bookScale, mouseLeanX, mouseLeanY, ageInTicks, mouseX, mouseY, partialTick,
                        0, 0, this.width, this.height));
        if(currentEntry != null){
            currentEntry.mouseOver(this, entryPageNumber, mouseLeanX, mouseLeanY);
        }
        super.extractRenderState(guiGraphics, mouseX, mouseY, fakePartialTickThatsZeroForSomeReason);
        if(unlockTooltip){
            List<Component> list = new ArrayList<>();
            list.add(Component.translatable("book.alexscaves.page_locked_0").withStyle(ChatFormatting.GRAY));
            list.add(Component.translatable("book.alexscaves.page_locked_1").withStyle(ChatFormatting.GRAY));
            guiGraphics.setComponentTooltipForNextFrame(this.font, list, mouseX - 5, mouseY - 5);
        }
    }

    /**
     * Called from {@link ACBookRenderer} during the picture-in-picture pass. The PoseStack arrives centred on
     * the screen with one unit per GUI pixel (and Z flipped, which is what makes the GUI's into-the-screen
     * convention hold), so this applies the same transform the pre-26.2 screen did, minus its absolute centring
     * and its GUI-depth translate.
     */
    public void renderBook(ACBookRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector) {
        float invOpenGuiAmount = 1F - state.openGuiAmount();
        BOOK_MODEL.setupAnim(null, state.openBookAmount(), state.pageAngle(), state.pageUp(),
                -20 * state.openBookAmount() - 10 * state.pageFlipBump(), 0);
        BOOK_MODEL.mouseOver(state.mouseLeanX(), state.mouseLeanY(), state.ageInTicks(), state.flip(), canGoLeft(), canGoRight());
        poseStack.pushPose();
        // PictureInPictureRenderer's base transform ends with scale(s, s, -s). That NEGATIVE Z leaves a
        // left-handed space, and everything below was authored against the pre-26.2 GUI PoseStack, which was
        // right-handed — so the whole book came out with reversed winding and inverted depth: it drew, every
        // frame, and was invisible. Vanilla's own GuiBookModelRenderer avoids this by rotating 180 degrees twice
        // (YP then XP); AC's transform chain is different, so it undoes the flip directly instead.
        poseStack.scale(1.0F, 1.0F, -1.0F);
        poseStack.translate(invOpenGuiAmount * (this.width / 2F) * 0.5F, 6 + 15 * state.pageFlipBump(), 0.0F);
        poseStack.mulPose(Axis.XP.rotationDegrees(90F));
        poseStack.mulPose(Axis.ZN.rotationDegrees(180));
        poseStack.mulPose(Axis.YN.rotationDegrees(50 * invOpenGuiAmount));
        poseStack.scale(state.bookScale(), state.bookScale(), state.bookScale());
        // TEMP BISECTION PROBE: a magenta quad at the book's own origin and scale, through the SAME render type
        // the book uses. If this shows and the book does not, the fault is the model geometry; if NEITHER
        // shows, the fault is the pass, the render type or the blit — and the log already proves both are
        // running, so those are the only two possibilities left. Delete with ACRenderDebug.
        submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(BOOK_TEXTURE), (pose, vc) -> {
            org.joml.Matrix4f m = pose.pose();
            org.joml.Vector4f probe = new org.joml.Vector4f(0, 0, 0, 1).mul(m);
            ACRenderDebug.log("book/probeOrigin", "model origin lands at x=" + probe.x() + " y=" + probe.y() + " z=" + probe.z());
            int light = LightCoordsUtil.FULL_BRIGHT;
            vc.addVertex(m, -0.5F, -0.5F, 0F).setColor(255, 0, 255, 255).setUv(0F, 0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0F, 0F, 1F);
            vc.addVertex(m, -0.5F, 0.5F, 0F).setColor(255, 0, 255, 255).setUv(0F, 1F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0F, 0F, 1F);
            vc.addVertex(m, 0.5F, 0.5F, 0F).setColor(255, 0, 255, 255).setUv(1F, 1F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0F, 0F, 1F);
            vc.addVertex(m, 0.5F, -0.5F, 0F).setColor(255, 0, 255, 255).setUv(1F, 0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0F, 0F, 1F);
        });

        // The book model is a Citadel model: its vanilla root is empty, so submitModel would draw nothing.
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack, RenderTypes.entityTranslucent(BOOK_TEXTURE),
                BOOK_MODEL, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1,
                () -> ACRenderDebug.log("book/modelDraw", "deferred book geometry actually ran"));
        renderBookContents(state, poseStack, submitNodeCollector, state.mouseX(), state.mouseY(), state.partialTick());
        poseStack.popPose();
    }

    private void renderBookContents(ACBookRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int mouseX, int mouseY, float partialTick) {
        boolean left = hoveringPageLeft || decrementingPage;
        boolean right = hoveringPageRight || incrementingPage;
        float flip = state.flip();
        if (left) {
            renderForPageType(leftPageRenderer, 2, poseStack, submitNodeCollector, mouseX, mouseY, partialTick);
        } else if (flip < 0.9F) {
            renderForPageType(leftPageRenderer, 0, poseStack, submitNodeCollector, mouseX, mouseY, partialTick);
        }
        if (right) {
            renderForPageType(rightPageRenderer, 3, poseStack, submitNodeCollector, mouseX, mouseY, partialTick);
        } else if (flip < 0.9F) {
            renderForPageType(rightPageRenderer, 1, poseStack, submitNodeCollector, mouseX, mouseY, partialTick);
        }
        if (incrementingPage) {
            renderForPageType(nextLeftPageRenderer, 2, poseStack, submitNodeCollector, mouseX, mouseY, partialTick);
            if(flip > 0.1F){
                renderForPageType(nextRightPageRenderer, 1, poseStack, submitNodeCollector, mouseX, mouseY, partialTick);
            }
        }
        if (decrementingPage) {
            renderForPageType(prevRightPageRenderer, 3, poseStack, submitNodeCollector, mouseX, mouseY, partialTick);
            if(flip > 0.1F) {
                renderForPageType(prevLeftPageRenderer, 0, poseStack, submitNodeCollector, mouseX, mouseY, partialTick);
            }
        }
    }

    //"kind" - what kind of transform. 0 = left page, 1 = right page, 2 = right side of flipping page, 3 = left side of flipping page
    private void renderForPageType(PageRenderer contents, int kind, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int mouseX, int mouseY, float partialTick) {
        poseStack.pushPose();
        BOOK_MODEL.translateToPage(poseStack, Math.min(kind, 2));
        switch (kind) {
            case 0:
                poseStack.translate(-0.1F, -0.1885F, -0.005F);
                break;
            case 1:
                poseStack.translate(-0.725F, -0.1885F, -0.005F);
                break;
            case 2:
                poseStack.translate(-0.0375F, -0.015F, -0.01F);
                break;
            case 3:
                poseStack.translate(-0.7125F, 0.0054F, -0.005F);
                break;
        }
        poseStack.translate(0.75F, 0, 0.4F);
        poseStack.scale(0.005F, 0.005F, 0.005F);
        poseStack.mulPose(Axis.XP.rotationDegrees(90F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(180F));
        if (kind == 3) {
            poseStack.mulPose(Axis.YP.rotationDegrees(180F));
        }
        poseStack.scale(1F, 1F, 0.01F);
        ACRenderDebug.log("book/pageType" + kind, "drawing page kind=" + kind);
        contents.renderPage(this, poseStack, submitNodeCollector, mouseX, mouseY, partialTick, kind >= 2);
        poseStack.popPose();
    }


    private boolean isBookOpened() {
        return tickCount >= 12 && currentEntry != null && closeBookForTicks <= 0;
    }

    public boolean canGoLeft() {
        return isBookOpened() && (entryPageNumber > 0 || prevEntryJSON != null);
    }

    public boolean canGoRight() {
        return isBookOpened() && entryPageNumber + 1 < currentEntry.getPageCount();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int i = this.width / 2;
        float distFromMiddleX = (float) ((event.x() - i) / (float) 220);
        boolean prev = super.mouseClicked(event, doubleClick);
        if (!prev) {
            if(currentEntry != null && currentEntry.consumeMouseClick(this)){
                return true;
            }else{
                if (tickCount - lastTurnClickTimestamp < 8) {
                    flipSpeed = 0.3F;
                } else {
                    flipSpeed = 0.1F;
                }
                lastTurnClickTimestamp = tickCount;
                if (!decrementingPage && !incrementingPage) {
                    if (distFromMiddleX < -MOUSE_LEAN_THRESHOLD && canGoLeft()) {
                        decrementingPage = true;
                        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ACSoundRegistry.CAVE_BOOK_TURN.get(), 1.0F));
                        return true;
                    } else if (distFromMiddleX > MOUSE_LEAN_THRESHOLD && canGoRight()) {
                        incrementingPage = true;
                        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ACSoundRegistry.CAVE_BOOK_TURN.get(), 1.0F));
                        return true;
                    }
                }
            }
            return false;
        } else {
            return true;
        }
    }

    @Nullable
    protected BookEntry readBookEntry(Identifier res) {
        Optional<Resource> resource = null;
        BookEntry page = null;
        try {
            resource = Minecraft.getInstance().getResourceManager().getResource(res);
            if (resource.isPresent()) {
                BufferedReader inputstream = resource.get().openAsReader();
                page = BookEntry.deserialize(inputstream);
            }
        } catch (IOException e1) {
            if(!(e1 instanceof AccessDeniedException)){
                e1.printStackTrace();
            }
        }
        return page;
    }

    public CaveBookProgress getCaveBookProgress() {
        return caveBookProgress;
    }

    public int getEntryPageNumber() {
        return entryPageNumber;
    }

    public static String getBookFileDirectory() {
        return AlexsCaves.MODID + ":books/";
    }

    public boolean attemptChangePage(Identifier changePageTo, boolean goingForwards) {
        if(!currentEntryJSON.equals(changePageTo)){
            lastEntryPageBeforeLinkClick = this.entryPageNumber;
        }
        if(goingForwards){
            prevEntryJSON = currentEntryJSON;
        }
        nextEntryJSON = changePageTo;
        if(goingForwards){
            closeBookForTicks = 10;
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ACSoundRegistry.CAVE_BOOK_CLOSE.get(), 1.0F));
        }
        return  true;
    }

    public static void fixLighting(){
        // TODO(26.2-render): RenderSystem.setShaderLights(Vector3f, Vector3f) was removed in 26.2. GUI model lighting is
        //  now configured via the render pipeline / submit node setup. This was used to flatten the book model lighting;
        //  re-apply equivalent light directions when the book model draw is reinstated. (Currently unused.)
    }

    public int getEntryVisiblity(String linkTo) {
        Identifier resourceLocation = Identifier.parse(CaveBookScreen.getBookFileDirectory() + linkTo);
        BookEntry dummyEntry = readBookEntry(resourceLocation);
        int visiblity = 0;
        if(dummyEntry != null){
            visiblity = dummyEntry.getVisibility(this);
        }
        if(visiblity != 2 && Minecraft.getInstance().player != null && Minecraft.getInstance().player.isCreative()){
            visiblity = 0;
        }
        return visiblity;
    }
}
