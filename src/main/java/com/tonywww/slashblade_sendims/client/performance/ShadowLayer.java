package com.tonywww.slashblade_sendims.client.performance;

import org.lwjgl.system.MemoryStack;

import static org.lwjgl.opengl.GL33C.*;

/**
 * Render-thread owned. The Emberlens shadow FBO is the staging target: all original shadow
 * programs can still bind their own FBOs and write the actual pack-specific depth and color.
 * A backup preserves terrain and dynamic draws while extending the static layer.
 */
final class ShadowLayer implements AutoCloseable {
    private static final int BOTH = GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT;
    private static final String VERTEX = """
            #version 330 core
            void main() {
                vec2 p = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
                gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
            }
            """;
    private static final String FRAGMENT = """
            #version 330 core
            uniform sampler2D depthMap;
            uniform sampler2D colorMap;
            layout(location=0) out vec4 shadowColor;
            void main() {
                ivec2 pixel = ivec2(gl_FragCoord.xy);
                float depth = texelFetch(depthMap, pixel, 0).r;
                if (depth >= 1.0) discard;
                gl_FragDepth = depth;
                shadowColor = texelFetch(colorMap, pixel, 0);
            }
            """;

    private final Surface layer = new Surface();
    private final Surface backup = new Surface();
    private int program, vao, source, size, colorId, depthId;
    private boolean valid;

    boolean matches(int fbo, int width, int color, int depth) {
        return program != 0 && source == fbo && size == width && colorId == color && depthId == depth;
    }

    void allocate(int fbo, int width, int color, int depth) {
        close();
        if (width < 256 || width > 2048 || fbo <= 0 || color <= 0 || depth <= 0) {
            throw new IllegalArgumentException("Unsupported shadow attachments");
        }
        int read = glGetInteger(GL_READ_FRAMEBUFFER_BINDING);
        int draw = glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING);
        int old = glGetInteger(GL_TEXTURE_BINDING_2D);
        int previous = glGetInteger(GL_CURRENT_PROGRAM);
        try {
            source = fbo;
            size = width;
            colorId = color;
            depthId = depth;
            glBindFramebuffer(GL_FRAMEBUFFER, source);
            if (glGetInteger(GL_DRAW_BUFFER0) != GL_COLOR_ATTACHMENT0 || glGetInteger(GL_DRAW_BUFFER1) != GL_NONE
                    || glGetInteger(GL_READ_BUFFER) != GL_COLOR_ATTACHMENT0
                    || !attached(GL_DEPTH_ATTACHMENT, depthId) || !attached(GL_COLOR_ATTACHMENT0, colorId)) {
                throw new IllegalStateException("Unexpected shadow attachment layout");
            }
            int df = format(depth), cf = format(color);
            if (df != GL_DEPTH_COMPONENT16 && df != GL_DEPTH_COMPONENT24 && df != GL_DEPTH_COMPONENT32
                    && df != GL_DEPTH_COMPONENT32F && df != GL_DEPTH_COMPONENT) {
                throw new IllegalStateException("Unsupported shadow depth format " + df);
            }
            if (cf != GL_RGBA8 && cf != GL_RGB8 && cf != GL_RGBA && cf != GL_RGB && cf != GL_RGBA16F
                    && cf != GL_RGB16F && cf != GL_RGB10_A2 && cf != GL_R11F_G11F_B10F) {
                throw new IllegalStateException("Unsupported shadow color format " + cf);
            }
            layer.allocate(width, df, cf);
            backup.allocate(width, df, cf);
            vao = glGenVertexArrays();
            program = glCreateProgram();
            attach(GL_VERTEX_SHADER, VERTEX);
            attach(GL_FRAGMENT_SHADER, FRAGMENT);
            glLinkProgram(program);
            if (glGetProgrami(program, GL_LINK_STATUS) == GL_FALSE) throw new IllegalStateException(glGetProgramInfoLog(program));
            glUseProgram(program);
            glUniform1i(glGetUniformLocation(program, "depthMap"), 0);
            glUniform1i(glGetUniformLocation(program, "colorMap"), 1);
        } finally {
            glUseProgram(previous);
            glBindTexture(GL_TEXTURE_2D, old);
            restore(read, draw);
        }
    }

    private boolean attached(int point, int id) {
        return glGetFramebufferAttachmentParameteri(GL_FRAMEBUFFER, point, GL_FRAMEBUFFER_ATTACHMENT_OBJECT_TYPE) == GL_TEXTURE
                && glGetFramebufferAttachmentParameteri(GL_FRAMEBUFFER, point, GL_FRAMEBUFFER_ATTACHMENT_OBJECT_NAME) == id;
    }

    private int format(int texture) {
        glBindTexture(GL_TEXTURE_2D, texture);
        if (glGetTexLevelParameteri(GL_TEXTURE_2D, 0, GL_TEXTURE_WIDTH) != size
                || glGetTexLevelParameteri(GL_TEXTURE_2D, 0, GL_TEXTURE_HEIGHT) != size) {
            throw new IllegalStateException("Shadow attachment dimensions changed");
        }
        return glGetTexLevelParameteri(GL_TEXTURE_2D, 0, GL_TEXTURE_INTERNAL_FORMAT);
    }

    private void attach(int type, String text) {
        int shader = glCreateShader(type);
        try {
            glShaderSource(shader, text);
            glCompileShader(shader);
            if (glGetShaderi(shader, GL_COMPILE_STATUS) == GL_FALSE) throw new IllegalStateException(glGetShaderInfoLog(shader));
            glAttachShader(program, shader);
        } finally {
            glDeleteShader(shader);
        }
    }

    void invalidate() { valid = false; }

    private void blit(int from, int to) {
        glBindFramebuffer(GL_READ_FRAMEBUFFER, from);
        glBindFramebuffer(GL_DRAW_FRAMEBUFFER, to);
        glBlitFramebuffer(0, 0, size, size, 0, 0, size, size, BOTH, GL_NEAREST);
    }

    private static void restore(int read, int draw) {
        glBindFramebuffer(GL_READ_FRAMEBUFFER, read);
        glBindFramebuffer(GL_DRAW_FRAMEBUFFER, draw);
    }

    // Only rebuilds need copies. A hit costs one depth-tested pass and no CPU readback.
    void extend(Runnable drawCasters) {
        int read = glGetInteger(GL_READ_FRAMEBUFFER_BINDING);
        int draw = glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING);
        boolean saved = false;
        try {
            blit(source, backup.fbo);
            saved = true;
            if (valid) {
                blit(layer.fbo, source);
            } else {
                glBindFramebuffer(GL_DRAW_FRAMEBUFFER, source);
                boolean writeDepth = glGetBoolean(GL_DEPTH_WRITEMASK);
                try (MemoryStack stack = MemoryStack.stackPush()) {
                    var mask = stack.malloc(4);
                    glGetBooleani_v(GL_COLOR_WRITEMASK, 0, mask);
                    glColorMaski(0, true, true, true, true);
                    glDepthMask(true);
                    try {
                        glClearBufferfv(GL_DEPTH, 0, stack.floats(1f, 1f, 1f, 1f));
                        glClearBufferfv(GL_COLOR, 0, stack.floats(1f, 1f, 1f, 1f));
                    } finally {
                        glDepthMask(writeDepth);
                        colorMask(mask);
                    }
                }
            }
            glBindFramebuffer(GL_FRAMEBUFFER, source);
            drawCasters.run();
            blit(source, layer.fbo);
            valid = true;
        } finally {
            if (saved) blit(backup.fbo, source);
            restore(read, draw);
        }
    }

    private static void colorMask(java.nio.ByteBuffer mask) {
        glColorMaski(0, mask.get(0) != 0, mask.get(1) != 0, mask.get(2) != 0, mask.get(3) != 0);
    }

    void composite() {
        if (!valid) return;
        int draw = glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING);
        int current = glGetInteger(GL_CURRENT_PROGRAM);
        int array = glGetInteger(GL_VERTEX_ARRAY_BINDING);
        int depthFunc = glGetInteger(GL_DEPTH_FUNC);
        boolean maskDepth = glGetBoolean(GL_DEPTH_WRITEMASK);
        boolean depth = glIsEnabled(GL_DEPTH_TEST);
        boolean cull = glIsEnabled(GL_CULL_FACE);
        boolean blend = glIsEnabledi(GL_BLEND, 0);
        int unit = glGetInteger(GL_ACTIVE_TEXTURE);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            var mask = stack.malloc(4);
            glGetBooleani_v(GL_COLOR_WRITEMASK, 0, mask);
            var view = stack.mallocInt(4);
            glGetIntegerv(GL_VIEWPORT, view);
            glActiveTexture(GL_TEXTURE0);
            int tex0 = glGetInteger(GL_TEXTURE_BINDING_2D), sampler0 = glGetInteger(GL_SAMPLER_BINDING);
            glActiveTexture(GL_TEXTURE1);
            int tex1 = glGetInteger(GL_TEXTURE_BINDING_2D), sampler1 = glGetInteger(GL_SAMPLER_BINDING);
            try {
                glBindFramebuffer(GL_DRAW_FRAMEBUFFER, source);
                glViewport(0, 0, size, size);
                glUseProgram(program);
                glBindVertexArray(vao);
                glBindSampler(0, 0);
                glBindSampler(1, 0);
                glBindTexture(GL_TEXTURE_2D, layer.color);
                glActiveTexture(GL_TEXTURE0);
                glBindTexture(GL_TEXTURE_2D, layer.depth);
                glDisablei(GL_BLEND, 0);
                glDisable(GL_CULL_FACE);
                glEnable(GL_DEPTH_TEST);
                glDepthFunc(GL_LEQUAL);
                glDepthMask(true);
                glColorMaski(0, true, true, true, true);
                glDrawArrays(GL_TRIANGLES, 0, 3);
            } finally {
                glBindVertexArray(array);
                glUseProgram(current);
                glActiveTexture(GL_TEXTURE0);
                glBindTexture(GL_TEXTURE_2D, tex0);
                glBindSampler(0, sampler0);
                glActiveTexture(GL_TEXTURE1);
                glBindTexture(GL_TEXTURE_2D, tex1);
                glBindSampler(1, sampler1);
                glActiveTexture(unit);
                if (blend) glEnablei(GL_BLEND, 0);
                if (cull) glEnable(GL_CULL_FACE);
                if (!depth) glDisable(GL_DEPTH_TEST);
                glDepthFunc(depthFunc);
                glDepthMask(maskDepth);
                colorMask(mask);
                glViewport(view.get(0), view.get(1), view.get(2), view.get(3));
                glBindFramebuffer(GL_DRAW_FRAMEBUFFER, draw);
            }
        }
    }

    @Override public void close() {
        valid = false;
        if (program != 0) glDeleteProgram(program);
        if (vao != 0) glDeleteVertexArrays(vao);
        program = vao = 0;
        layer.delete();
        backup.delete();
    }

    private static final class Surface {
        int fbo, depth, color;
        void allocate(int size, int df, int cf) {
            fbo = glGenFramebuffers();
            glBindFramebuffer(GL_FRAMEBUFFER, fbo);
            depth = glGenTextures();
            texture(depth, size, df, GL_DEPTH_COMPONENT, GL_DEPTH_ATTACHMENT);
            color = glGenTextures();
            texture(color, size, cf, GL_RGBA, GL_COLOR_ATTACHMENT0);
            if (glCheckFramebufferStatus(GL_FRAMEBUFFER) != GL_FRAMEBUFFER_COMPLETE) {
                throw new IllegalStateException("Incomplete shadow layer");
            }
        }

        void texture(int id, int size, int internal, int format, int point) {
            glBindTexture(GL_TEXTURE_2D, id);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
            glTexImage2D(GL_TEXTURE_2D, 0, internal, size, size, 0, format, GL_FLOAT, 0L);
            glFramebufferTexture2D(GL_FRAMEBUFFER, point, GL_TEXTURE_2D, id, 0);
        }

        void delete() {
            if (fbo != 0) glDeleteFramebuffers(fbo);
            if (depth != 0) glDeleteTextures(depth);
            if (color != 0) glDeleteTextures(color);
            fbo = depth = color = 0;
        }
    }
}
