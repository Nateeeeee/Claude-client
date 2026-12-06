package com.rewoundclient.module.render;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.shader.Framebuffer;
import net.minecraft.entity.EntityLivingBase;
import org.apache.logging.log4j.LogManager;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

/**
 * A soft glow round entity silhouettes: they are drawn into a spare buffer, and a shader then
 * lights the pixels just outside them.
 */
final class Glow {

    private static final String SHADER = "#version 120\n"
            + "uniform sampler2D image; uniform vec2 pixel; uniform vec3 tint; uniform float radius; uniform float fill;\n"
            + "void main() {\n"
            + "  vec2 uv = gl_TexCoord[0].st;\n"
            + "  if (texture2D(image, uv).a > 0.05) { gl_FragColor = vec4(tint, fill); return; }\n"
            + "  float sum = 0.0; float total = 0.0;\n"
            + "  for (int x = -4; x <= 4; x++) { for (int y = -4; y <= 4; y++) {\n"
            + "    vec2 step = vec2(float(x), float(y));\n"
            + "    float weight = max(0.0, 1.0 - length(step) / 4.6);\n"
            + "    if (texture2D(image, uv + step * pixel * radius / 4.0).a > 0.05) sum += weight;\n"
            + "    total += weight;\n"
            + "  } }\n"
            + "  float alpha = clamp(sum / total * 2.8, 0.0, 1.0);\n"
            + "  if (alpha <= 0.0) discard;\n"
            + "  gl_FragColor = vec4(tint, alpha);\n"
            + "}\n";

    /** True while entities are being drawn for their silhouettes. */
    static boolean drawing;

    private Framebuffer buffer;
    private int program = -1;

    /** False without shader support, or with OptiFine's Fast Render on. */
    boolean supported() {
        if (!OpenGlHelper.shadersSupported || !OpenGlHelper.isFramebufferEnabled()) {
            return false;
        }
        if (program == -1) {
            program = compile();
        }
        return program != 0;
    }

    private static int compile() {
        int shader = GL20.glCreateShader(GL20.GL_FRAGMENT_SHADER);
        GL20.glShaderSource(shader, SHADER);
        GL20.glCompileShader(shader);
        int result = GL20.glCreateProgram();
        GL20.glAttachShader(result, shader);
        GL20.glLinkProgram(result);
        if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == 0
                || GL20.glGetProgrami(result, GL20.GL_LINK_STATUS) == 0) {
            LogManager.getLogger("Rewound").error("Glow shader failed: " + GL20.glGetShaderInfoLog(shader, 1024));
            return 0;
        }
        return result;
    }

    void draw(List<EntityLivingBase> entities, int rgb, float partialTicks, float radius, float fill) {
        Minecraft mc = Minecraft.getMinecraft();
        if (buffer == null || buffer.framebufferWidth != mc.displayWidth || buffer.framebufferHeight != mc.displayHeight) {
            if (buffer != null) {
                buffer.deleteFramebuffer();
            }
            buffer = new Framebuffer(mc.displayWidth, mc.displayHeight, true);
            buffer.setFramebufferColor(0.0F, 0.0F, 0.0F, 0.0F);
        }
        buffer.framebufferClear();
        buffer.bindFramebuffer(true);

        RenderManager manager = mc.getRenderManager();
        manager.setRenderShadow(false);
        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        drawing = true;
        try {
            for (EntityLivingBase entity : entities) {
                manager.renderEntityStatic(entity, partialTicks, false);
            }
        } finally {
            drawing = false;
            manager.setRenderShadow(true);
            mc.getFramebuffer().bindFramebuffer(true);
        }

        mc.entityRenderer.disableLightmap();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.matrixMode(GL11.GL_PROJECTION);
        GlStateManager.pushMatrix();
        GlStateManager.loadIdentity();
        GlStateManager.matrixMode(GL11.GL_MODELVIEW);
        GlStateManager.pushMatrix();
        GlStateManager.loadIdentity();
        GlStateManager.disableDepth();
        GlStateManager.depthMask(false);
        GlStateManager.disableAlpha();
        GlStateManager.disableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        buffer.bindFramebufferTexture();

        GL20.glUseProgram(program);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "image"), 0);
        GL20.glUniform2f(GL20.glGetUniformLocation(program, "pixel"),
                1.0F / buffer.framebufferTextureWidth, 1.0F / buffer.framebufferTextureHeight);
        GL20.glUniform3f(GL20.glGetUniformLocation(program, "tint"),
                (rgb >> 16 & 255) / 255.0F, (rgb >> 8 & 255) / 255.0F, (rgb & 255) / 255.0F);
        GL20.glUniform1f(GL20.glGetUniformLocation(program, "radius"), radius);
        GL20.glUniform1f(GL20.glGetUniformLocation(program, "fill"), fill);
        float u = (float) buffer.framebufferWidth / buffer.framebufferTextureWidth;
        float v = (float) buffer.framebufferHeight / buffer.framebufferTextureHeight;
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glTexCoord2f(0, 0);
        GL11.glVertex2f(-1, -1);
        GL11.glTexCoord2f(u, 0);
        GL11.glVertex2f(1, -1);
        GL11.glTexCoord2f(u, v);
        GL11.glVertex2f(1, 1);
        GL11.glTexCoord2f(0, v);
        GL11.glVertex2f(-1, 1);
        GL11.glEnd();
        GL20.glUseProgram(0);

        buffer.unbindFramebufferTexture();
        GlStateManager.enableCull();
        GlStateManager.enableAlpha();
        GlStateManager.disableBlend();
        GlStateManager.depthMask(true);
        GlStateManager.enableDepth();
        GlStateManager.matrixMode(GL11.GL_PROJECTION);
        GlStateManager.popMatrix();
        GlStateManager.matrixMode(GL11.GL_MODELVIEW);
        GlStateManager.popMatrix();
    }
}
