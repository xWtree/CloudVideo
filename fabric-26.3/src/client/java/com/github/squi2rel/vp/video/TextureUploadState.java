package com.github.squi2rel.vp.video;

import static org.lwjgl.opengl.GL21.*;

/** 视频纹理上传的局部状态；离开作用域后不改变游戏与 Iris 的 GL 状态。 */
final class TextureUploadState implements AutoCloseable {
    private final int activeTexture = glGetInteger(GL_ACTIVE_TEXTURE);
    private final int texture = glGetInteger(GL_TEXTURE_BINDING_2D);
    private final int unpackBuffer = glGetInteger(GL_PIXEL_UNPACK_BUFFER_BINDING);
    private final int alignment = glGetInteger(GL_UNPACK_ALIGNMENT);
    private final int rowLength = glGetInteger(GL_UNPACK_ROW_LENGTH);
    private final int skipRows = glGetInteger(GL_UNPACK_SKIP_ROWS);
    private final int skipPixels = glGetInteger(GL_UNPACK_SKIP_PIXELS);

    private TextureUploadState() {
    }

    static TextureUploadState capture() {
        return new TextureUploadState();
    }

    void bind(int textureId) {
        glBindTexture(GL_TEXTURE_2D, textureId);
        // 空指针用于分配纹理时，不能被解释为调用方 PBO 中的偏移量。
        glBindBuffer(GL_PIXEL_UNPACK_BUFFER, 0);
        glPixelStorei(GL_UNPACK_ALIGNMENT, 4);
        glPixelStorei(GL_UNPACK_ROW_LENGTH, 0);
        glPixelStorei(GL_UNPACK_SKIP_ROWS, 0);
        glPixelStorei(GL_UNPACK_SKIP_PIXELS, 0);
        // 2D UNSIGNED_BYTE 上传不使用 IMAGE_HEIGHT、SKIP_IMAGES、SWAP_BYTES 或 LSB_FIRST，保持原值。
    }

    @Override
    public void close() {
        glPixelStorei(GL_UNPACK_ALIGNMENT, alignment);
        glPixelStorei(GL_UNPACK_ROW_LENGTH, rowLength);
        glPixelStorei(GL_UNPACK_SKIP_ROWS, skipRows);
        glPixelStorei(GL_UNPACK_SKIP_PIXELS, skipPixels);
        glBindBuffer(GL_PIXEL_UNPACK_BUFFER, unpackBuffer);
        glActiveTexture(activeTexture);
        // 恢复进入前的真实绑定，不能绑定 0，否则渲染器的绑定缓存会与驱动失配。
        glBindTexture(GL_TEXTURE_2D, texture);
    }
}
