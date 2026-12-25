package com.mathmod.client;

import com.mathmod.presentation.MathSemanticColors;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Matrix4f;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Many blocks as one thing in the memory of the graphics card, so that a wide piece of the world is drawn at once. */
final class WorldMesh implements AutoCloseable {
    private static final int START_BYTES = 1 << 16;
    private static final int SECTION = 15;

    /**
     * How a block is painted over.
     *
     * @param light how much of its own light is left
     * @param teal  how much it turns to the color of what a magic reaches
     */
    record Paint(float light, float teal) {
        private float of(int shift) {
            float color = (MathSemanticColors.TEAL >> shift & 0xFF) / 255.0F;
            return light * Mth.lerp(teal, 1.0F, color);
        }
    }

    private final Map<RenderType, VertexBuffer> parts = new LinkedHashMap<>();

    /** @param middle the block whose corner is the zero of the mesh */
    WorldMesh(ScenePlace place, BlockPos middle, List<BlockPos> blocks, Function<BlockPos, Paint> paints) {
        Map<RenderType, ByteBufferBuilder> bytes = new LinkedHashMap<>();
        Map<RenderType, BufferBuilder> builders = new LinkedHashMap<>();
        Function<RenderType, BufferBuilder> builder = type -> builders.computeIfAbsent(type, any -> new BufferBuilder(
                bytes.computeIfAbsent(type, all -> new ByteBufferBuilder(START_BYTES)), VertexFormat.Mode.QUADS, DefaultVertexFormat.BLOCK));
        BlockRenderDispatcher renderer = Minecraft.getInstance().getBlockRenderer();
        RandomSource random = RandomSource.create();
        PoseStack pose = new PoseStack();
        for (BlockPos pos : blocks) {
            BlockState state = place.getBlockState(pos);
            Paint paint = paints.apply(pos);
            int x = pos.getX() - middle.getX();
            int y = pos.getY() - middle.getY();
            int z = pos.getZ() - middle.getZ();
            if (!state.getFluidState().isEmpty()) {
                // A liquid counts from the corner of its section.
                renderer.renderLiquid(pos, place, new Painted(builder.apply(RenderType.translucent()), paint,
                        x - (pos.getX() & SECTION), y - (pos.getY() & SECTION), z - (pos.getZ() & SECTION)), state, state.getFluidState());
            }
            if (state.getRenderShape() != RenderShape.MODEL) {
                continue;
            }
            BakedModel model = renderer.getBlockModel(state);
            ModelData data = model.getModelData(place, pos, state, place.data(pos));
            long seed = state.getSeed(pos);
            random.setSeed(seed);
            for (RenderType type : model.getRenderTypes(state, random, data)) {
                pose.pushPose();
                pose.translate(x, y, z);
                random.setSeed(seed);
                renderer.renderBatched(state, pos, place, pose, new Painted(builder.apply(type), paint, 0.0F, 0.0F, 0.0F), true, random, data, type);
                pose.popPose();
            }
        }
        builders.forEach((type, built) -> {
            MeshData mesh = built.build();
            if (mesh != null) {
                VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
                buffer.bind();
                buffer.upload(mesh);
                parts.put(type, buffer);
            }
        });
        VertexBuffer.unbind();
        bytes.values().forEach(ByteBufferBuilder::close);
    }

    /** @param clear true for what can be seen through, which goes last */
    void draw(Matrix4f pose, boolean clear) {
        Matrix4f view = new Matrix4f(RenderSystem.getModelViewMatrix()).mul(pose);
        parts.forEach((type, buffer) -> {
            if (type == RenderType.translucent() != clear) {
                return;
            }
            if (clear) {
                // Its own state would draw into another target than the screen.
                Minecraft.getInstance().gameRenderer.lightTexture().turnOnLightLayer();
                RenderSystem.setShaderTexture(0, InventoryMenu.BLOCK_ATLAS);
                RenderSystem.setShader(GameRenderer::getRendertypeTranslucentShader);
                RenderSystem.enableBlend();
                RenderSystem.defaultBlendFunc();
                RenderSystem.enableDepthTest();
            } else {
                type.setupRenderState();
            }
            buffer.bind();
            buffer.drawWithShader(view, RenderSystem.getProjectionMatrix(), RenderSystem.getShader());
            VertexBuffer.unbind();
            if (clear) {
                RenderSystem.disableBlend();
                Minecraft.getInstance().gameRenderer.lightTexture().turnOffLightLayer();
            } else {
                type.clearRenderState();
            }
        });
    }

    @Override
    public void close() {
        parts.values().forEach(VertexBuffer::close);
        parts.clear();
    }

    /** Passes everything on, painted over and moved. */
    private record Painted(VertexConsumer to, Paint paint, float x, float y, float z) implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float atX, float atY, float atZ) {
            to.addVertex(atX + x, atY + y, atZ + z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            to.setColor((int) (red * paint.of(16)), (int) (green * paint.of(8)), (int) (blue * paint.of(0)), alpha);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            to.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            to.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            to.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float normalX, float normalY, float normalZ) {
            to.setNormal(normalX, normalY, normalZ);
            return this;
        }
    }
}
