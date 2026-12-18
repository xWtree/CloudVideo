package com.github.squi2rel.vp.creation;

import com.github.squi2rel.vp.danmaku.BiliQrLoginClient;
import com.github.squi2rel.vp.i18n.VpTexts;
import com.github.squi2rel.vp.i18n.VpTranslation;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.mojang.blaze3d.platform.NativeImage;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CancellationException;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import static com.github.squi2rel.vp.creation.CloudVideoSkin.*;

public class BiliLoginScreen extends Screen {
    private static final AtomicInteger TEXTURE_COUNTER = new AtomicInteger();
    private static final int PANEL_WIDTH = 420;
    private static final int PANEL_HEIGHT = 328;
    private static final int QR_PIXELS = 256;
    private static final long POLL_INTERVAL_MS = 1000L;

    private final Screen parent;

    private CloudVideoButton refreshButton;
    private BiliQrLoginClient.QrCode qrCode;
    private BiliQrLoginClient.State state = BiliQrLoginClient.State.WAITING;
    private VpTranslation status = VpTranslation.of("message.videoplayer.bili_login_loading", "Loading QR code");
    private CompletableFuture<?> activeRequest;
    private long nextPollAt;
    private int requestToken;
    private boolean closing;

    private Identifier qrIdentifier;
    private DynamicTexture qrTexture;

    public BiliLoginScreen(Screen parent) {
        super(VpTexts.tr("screen.videoplayer.bili_login", "Bilibili Login"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        closing = false;
        int panelW = panelWidth();
        int left = (width - panelW) / 2;
        int top = panelTop();
        int buttonY = top + panelHeight() - 36;
        int buttonW = Math.min(120, (panelW - 42) / 2);
        int gap = 8;
        int rightButtonX = left + panelW - 17 - buttonW;

        refreshButton = new CloudVideoButton(rightButtonX - gap - buttonW, buttonY, buttonW, 24,
                VpTexts.tr("button.videoplayer.refresh", "Refresh"), false, false, this::startGenerate);
        addRenderableWidget(refreshButton);
        addRenderableWidget(new CloudVideoButton(rightButtonX, buttonY, buttonW, 24,
                VpTexts.tr("button.videoplayer.close", "Close"), true, false, this::onClose));
        syncButtons();

        if (qrCode == null && activeRequest == null) {
            startGenerate();
        }
    }

    @Override
    public void tick() {
        if (closing || activeRequest != null || qrCode == null) {
            syncButtons();
            return;
        }
        if ((state == BiliQrLoginClient.State.WAITING || state == BiliQrLoginClient.State.SCANNED)
                && System.currentTimeMillis() >= nextPollAt) {
            startPoll();
        }
        syncButtons();
    }

    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.gui.setScreen(parent);
        }
    }

    @Override
    public void removed() {
        closing = true;
        requestToken++;
        CompletableFuture<?> task = activeRequest;
        activeRequest = null;
        if (task != null) task.cancel(true);
        destroyQrTexture();
        qrCode = null;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0x88000000);

        int panelW = panelWidth();
        int panelH = panelHeight();
        int left = (width - panelW) / 2;
        int top = panelTop();
        int right = left + panelW;
        int bottom = top + panelH;

        card(context, left, top, panelW, panelH, BASE);
        label(context, font, semibold(title), left + 16, top + 18, panelW - 32, TEXT);
        context.fill(left + 1, top + 34, right - 1, top + 35, LINE);

        int qrSize = qrDisplaySize(panelW, panelH);
        int qrX = left + (panelW - qrSize) / 2;
        int qrY = top + 47;
        card(context, qrX - 5, qrY - 5, qrSize + 10, qrSize + 10, qrIdentifier == null ? CARD : 0xFFFFFFFF);
        if (qrIdentifier != null) {
            context.blit(qrIdentifier, qrX, qrY, qrX + qrSize, qrY + qrSize, 0, 1, 0, 1);
        }

        Component statusText = fit(font, VpTexts.text(status), panelW - 32);
        int statusY = Math.min(bottom - 53, qrY + qrSize + 20);
        context.text(font, statusText, (width - font.width(statusText)) / 2, statusY, statusColor(), false);
        context.fill(left + 1, bottom - 44, right - 1, bottom - 43, LINE);

        super.extractRenderState(context, mouseX, mouseY, delta);
    }

    private void startGenerate() {
        if (closing) return;
        int token = ++requestToken;
        CompletableFuture<?> old = activeRequest;
        if (old != null) old.cancel(true);
        qrCode = null;
        state = BiliQrLoginClient.State.WAITING;
        status = VpTranslation.of("message.videoplayer.bili_login_loading", "Loading QR code");
        destroyQrTexture();
        syncButtons();

        CompletableFuture<BiliQrLoginClient.QrCode> task = BiliQrLoginClient.generateAsync();
        activeRequest = task;
        task.whenComplete((qr, error) -> runOnClient(() -> {
            if (!isCurrent(token)) return;
            activeRequest = null;
            if (error != null) {
                if (!isCancellation(error)) setError(error);
                syncButtons();
                return;
            }
            try {
                qrCode = qr;
                createQrTexture(qr.url());
                state = BiliQrLoginClient.State.WAITING;
                status = VpTranslation.of("message.videoplayer.bili_login_waiting", "Waiting for scan");
                nextPollAt = 0L;
            } catch (Exception e) {
                setError(e);
            }
            syncButtons();
        }));
    }

    private void startPoll() {
        if (closing || qrCode == null) return;
        int token = ++requestToken;
        nextPollAt = System.currentTimeMillis() + POLL_INTERVAL_MS;
        CompletableFuture<BiliQrLoginClient.PollResult> task = BiliQrLoginClient.pollAsync(qrCode.qrcodeKey());
        activeRequest = task;
        syncButtons();
        task.whenComplete((result, error) -> runOnClient(() -> {
            if (!isCurrent(token)) return;
            activeRequest = null;
            if (error != null) {
                if (!isCancellation(error)) setError(error);
                syncButtons();
                return;
            }
            state = result.state();
            status = result.message();
            if (state == BiliQrLoginClient.State.WAITING || state == BiliQrLoginClient.State.SCANNED) {
                nextPollAt = System.currentTimeMillis() + POLL_INTERVAL_MS;
            }
            syncButtons();
        }));
    }

    private void createQrTexture(String url) throws WriterException {
        NativeImage image = createQrImage(url);
        Identifier identifier = Identifier.fromNamespaceAndPath("videoplayer", "bili_login/qr/" + TEXTURE_COUNTER.incrementAndGet());
        DynamicTexture texture = null;
        boolean registered = false;
        try {
            texture = new DynamicTexture(() -> "VideoPlayer Bilibili QR", image);
            Minecraft.getInstance().getTextureManager().register(identifier, texture);
            registered = true;
            qrIdentifier = identifier;
            qrTexture = texture;
        } finally {
            if (!registered) {
                if (texture != null) texture.close();
                else image.close();
            }
        }
    }

    private NativeImage createQrImage(String url) throws WriterException {
        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.CHARACTER_SET, StandardCharsets.UTF_8.name());
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
        hints.put(EncodeHintType.MARGIN, 2);
        BitMatrix matrix = new QRCodeWriter().encode(url, BarcodeFormat.QR_CODE, QR_PIXELS, QR_PIXELS, hints);
        NativeImage image = new NativeImage(QR_PIXELS, QR_PIXELS, false);
        for (int y = 0; y < QR_PIXELS; y++) {
            for (int x = 0; x < QR_PIXELS; x++) {
                image.setPixel(x, y, matrix.get(x, y) ? 0xFF000000 : 0xFFFFFFFF);
            }
        }
        return image;
    }

    private void destroyQrTexture() {
        Identifier identifier = qrIdentifier;
        DynamicTexture texture = qrTexture;
        qrIdentifier = null;
        qrTexture = null;
        if (identifier != null) {
            TextureManager textureManager = Minecraft.getInstance().getTextureManager();
            try {
                textureManager.release(identifier);
                return;
            } catch (RuntimeException ignored) {
                // Fall through to close the texture directly.
            }
        }
        if (texture != null) texture.close();
    }

    private void setError(Throwable error) {
        state = BiliQrLoginClient.State.ERROR;
        status = VpTranslation.of("message.videoplayer.bili_login_failed", "Bilibili login failed: %s", publicMessage(error));
    }

    private String publicMessage(Throwable error) {
        Throwable root = unwrap(error);
        String message = root.getMessage();
        if (message == null || message.isBlank()) return root.getClass().getSimpleName();
        return message;
    }

    private Throwable unwrap(Throwable error) {
        Throwable result = error == null ? new RuntimeException("unknown") : error;
        while (result instanceof CompletionException && result.getCause() != null) {
            result = result.getCause();
        }
        return result;
    }

    private boolean isCancellation(Throwable error) {
        Throwable root = unwrap(error);
        return root instanceof CancellationException;
    }

    private boolean isCurrent(int token) {
        return !closing && token == requestToken;
    }

    private void runOnClient(Runnable task) {
        Minecraft client = Minecraft.getInstance();
        if (client == null) return;
        client.execute(task);
    }

    private void syncButtons() {
        if (refreshButton != null) refreshButton.active = activeRequest == null && !closing;
    }

    private int statusColor() {
        return switch (state) {
            case SCANNED -> ACCENT;
            case EXPIRED, ERROR -> 0xFFFFB2BE;
            case SUCCESS -> 0xFF9DDBBD;
            default -> MUTED;
        };
    }

    private int panelWidth() {
        return Math.max(120, Math.min(PANEL_WIDTH, width - 20));
    }

    private int panelHeight() {
        return Math.max(148, Math.min(PANEL_HEIGHT, height - 16));
    }

    private int panelTop() {
        return (height - panelHeight()) / 2;
    }

    private int qrDisplaySize(int panelW, int panelH) {
        return Math.min(220, Math.min(panelW - 32, panelH - 120));
    }
}
